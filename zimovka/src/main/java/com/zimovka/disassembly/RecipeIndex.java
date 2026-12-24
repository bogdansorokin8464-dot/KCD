package com.zimovka.disassembly;

import com.mojang.logging.LogUtils;
import com.zimovka.config.ZimovkaConfig;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** The recipes of the world, sorted by what they make and what they cut up. Built on first use. */
final class RecipeIndex {
    private static final Logger LOG = LogUtils.getLogger();
    private static final int CRAFTING = 0;
    private static final int SMITHING = 1;
    private static final int STONECUTTING = 2;
    private static final int CONFIGURED = 3;

    /**
     * @param rank   crafting first, then smithing, stonecutting and the recipe types of the config
     * @param inputs the items each ingredient accepts
     * @param misc   a crafting recipe of the miscellaneous tab, where conversions like dyes live
     */
    record Entry(ResourceLocation id, int rank, ItemStack result, List<ItemStack[]> inputs, boolean misc) {
        /** The recipe without the item itself among the choices, or null if it cannot do without it. */
        @Nullable
        Entry without(Item item) {
            if (inputs.stream().noneMatch(options -> accepts(options, item))) {
                return this;
            }
            List<ItemStack[]> rest = new ArrayList<>();
            for (ItemStack[] options : inputs) {
                ItemStack[] others = Arrays.stream(options).filter(stack -> !stack.is(item)).toArray(ItemStack[]::new);
                if (others.length == 0) {
                    return null;
                }
                rest.add(others);
            }
            return new Entry(id, rank, result, rest, misc);
        }

        /** Whether every ingredient can be taken from these items. */
        boolean madeOf(Set<Item> items) {
            return inputs.stream()
                    .allMatch(options -> Arrays.stream(options).anyMatch(stack -> items.contains(stack.getItem())));
        }

        private double partsPerResult() {
            return inputs.size() / (double) result.getCount();
        }
    }

    private static volatile RecipeIndex cached;

    private final RecipeManager manager;
    private final Map<Item, List<Entry>> byResult = new HashMap<>();
    private final Map<Item, List<Entry>> bySingleInput = new HashMap<>();

    static RecipeIndex of(Level level) {
        RecipeIndex index = cached;
        if (index == null || index.manager != level.getRecipeManager()) {
            index = new RecipeIndex(level.getRecipeManager(), level.registryAccess());
            cached = index;
        }
        return index;
    }

    static void invalidate() {
        cached = null;
    }

    private RecipeIndex(RecipeManager manager, RegistryAccess registries) {
        this.manager = manager;
        List<? extends String> extra = ZimovkaConfig.DISASSEMBLY_RECIPE_TYPES.get();
        List<ItemStack> everything = ForgeRegistries.ITEMS.getValues().stream()
                .map(ItemStack::new).filter(stack -> !stack.isEmpty()).toList();
        for (Recipe<?> recipe : manager.getRecipes()) {
            try {
                add(recipe, registries, extra, everything);
            } catch (RuntimeException exception) {
                LOG.warn("Recipe {} cannot be taken apart", recipe.getId(), exception);
            }
        }
    }

    private void add(Recipe<?> recipe, RegistryAccess registries, List<? extends String> extra,
                     List<ItemStack> everything) {
        RecipeType<?> type = recipe.getType();
        int rank;
        if (type == RecipeType.CRAFTING) {
            rank = CRAFTING;
        } else if (type == RecipeType.SMITHING) {
            rank = SMITHING;
        } else if (type == RecipeType.STONECUTTING) {
            rank = STONECUTTING;
        } else if (extra.contains(String.valueOf(ForgeRegistries.RECIPE_TYPES.getKey(type)))) {
            rank = CONFIGURED;
        } else {
            return;
        }
        // Special recipes (repairing, dyeing, fireworks) make different things each time; trims only decorate.
        if (recipe.isSpecial() || recipe instanceof SmithingTrimRecipe) {
            return;
        }
        ItemStack result = recipe.getResultItem(registries);
        List<ItemStack[]> inputs = result.isEmpty() ? null : inputs(recipe, everything);
        if (inputs == null || inputs.isEmpty()) {
            return;
        }
        boolean misc = recipe instanceof CraftingRecipe crafting && crafting.category() == CraftingBookCategory.MISC;
        Entry entry = new Entry(recipe.getId(), rank, result.copy(), inputs, misc);
        byResult.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(entry);
        if (rank == CRAFTING && inputs.size() == 1 && result.getCount() > 1) {
            for (ItemStack option : inputs.get(0)) {
                bySingleInput.computeIfAbsent(option.getItem(), item -> new ArrayList<>()).add(entry);
            }
        }
    }

    /** What every ingredient of a recipe accepts, or null when one of them accepts nothing. */
    @Nullable
    private static List<ItemStack[]> inputs(Recipe<?> recipe, List<ItemStack> everything) {
        List<ItemStack[]> inputs = new ArrayList<>();
        if (recipe instanceof SmithingTransformRecipe smithing) {
            // Smithing recipes do not list their ingredients, they can only be asked about an item.
            List<Predicate<ItemStack>> slots = List.of(smithing::isTemplateIngredient, smithing::isBaseIngredient,
                    smithing::isAdditionIngredient);
            for (Predicate<ItemStack> slot : slots) {
                ItemStack[] options = everything.stream().filter(slot).toArray(ItemStack[]::new);
                if (options.length > 0) {
                    inputs.add(options);
                }
            }
            return inputs;
        }
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) {
                continue;
            }
            ItemStack[] options = ingredient.getItems();
            // An empty tag shows up as a barrier.
            if (options.length == 0 || options[0].is(Items.BARRIER)) {
                return null;
            }
            inputs.add(options);
        }
        return inputs;
    }

    /**
     * The recipe that put the item together. Crafting that splits something up is left out, so that
     * ingots do not turn into blocks, and so are recipes that need the item itself. Among the rest the
     * plainest one wins: no dyeing or upgrading of a kindred item, then as few parts per result as
     * possible, so that nothing gives back more than the cheapest way of making it.
     */
    Optional<Entry> assembly(ItemStack input) {
        Item item = input.getItem();
        List<Entry> all = byResult.getOrDefault(item, List.of());
        // Among equally cheap ways of the stonecutter, the material of the crafting table comes first.
        Set<Item> crafted = all.stream().filter(entry -> entry.rank() == CRAFTING)
                .flatMap(entry -> entry.inputs().stream())
                .flatMap(Arrays::stream)
                .map(ItemStack::getItem)
                .collect(Collectors.toSet());
        return all.stream()
                .filter(entry -> matches(entry.result(), input))
                .map(entry -> entry.without(item))
                .filter(Objects::nonNull)
                .filter(entry -> entry.inputs().size() > 1 || entry.rank() == STONECUTTING
                        || entry.result().getCount() == 1 && !entry.misc())
                .min(Comparator.<Entry, Boolean>comparing(entry -> kindred(entry, input))
                        .thenComparingDouble(Entry::partsPerResult)
                        .thenComparingInt(Entry::rank)
                        .thenComparing(entry -> !entry.madeOf(crafted))
                        .thenComparing(entry -> !entry.id().getNamespace().equals("minecraft"))
                        .thenComparing(Entry::id));
    }

    /** Whether the recipe starts from something of the same sort, like a dyed or upgraded item. */
    static boolean kindred(Entry entry, ItemStack item) {
        Set<TagKey<Item>> kin = item.getTags()
                .filter(tag -> {
                    String namespace = tag.location().getNamespace();
                    return namespace.equals("minecraft") || namespace.equals("forge");
                })
                .collect(Collectors.toSet());
        return entry.inputs().stream().anyMatch(options -> options[0].getTags().anyMatch(kin::contains));
    }

    /** For things nobody assembles, like logs or bones: the crafting recipe that cuts one of them up. */
    Optional<Entry> processing(ItemStack input) {
        return bySingleInput.getOrDefault(input.getItem(), List.of()).stream()
                .filter(entry -> entry.result().getItem() != input.getItem())
                .min(Comparator.<Entry, Boolean>comparing(entry -> !entry.id().getNamespace().equals("minecraft"))
                        .thenComparing(Entry::id));
    }

    private static boolean accepts(ItemStack[] options, Item item) {
        for (ItemStack option : options) {
            if (option.getItem() == item) {
                return true;
            }
        }
        return false;
    }

    /** Recipes that set data on their result only match an item that carries that data. */
    private static boolean matches(ItemStack result, ItemStack input) {
        CompoundTag tag = result.getTag();
        if (tag == null) {
            return true;
        }
        CompoundTag expected = tag.copy();
        expected.remove(ItemStack.TAG_DAMAGE);
        return expected.isEmpty() || NbtUtils.compareNbt(expected, input.getTag(), true);
    }
}
