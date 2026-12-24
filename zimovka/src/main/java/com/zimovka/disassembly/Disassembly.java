package com.zimovka.disassembly;

import com.zimovka.config.ZimovkaConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.SolidBucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** What an item falls apart into with a given tool, and how long that takes. */
public final class Disassembly {
    /** The share of the value that comes back without any tool, and with the wrong one. */
    private static final float HANDS = 0.25F;
    private static final float WRONG_TOOL = 0.35F;
    private static final float MIN_SECONDS = 2;

    public enum Status {
        EMPTY, READY,
        /** Raw material, or nothing to tell its parts by. */
        NOTHING,
        /** A container that still holds something. */
        FILLED,
        /** Ruled out by a data pack. */
        FORBIDDEN
    }

    /** One kind of part: an item and how many of it come out on average. */
    public record Yield(ItemStack item, float expected) {
        /** How many come out every time. */
        public int sure() {
            return (int) Math.floor(expected + 0.001F);
        }

        /** The chance of one more. */
        public float chance() {
            float rest = expected - sure();
            return rest < 0.001F ? 0 : rest;
        }
    }

    /**
     * @param tool  the tool that suits the item
     * @param share the share of its value that comes back
     * @param ticks how long it takes
     * @param wear  the durability the tool loses
     */
    public record Plan(Status status, ToolKind tool, float share, int ticks, int wear, List<Yield> yields) {
        public static final Plan EMPTY = of(Status.EMPTY);

        static Plan of(Status status) {
            return new Plan(status, ToolKind.PICKAXE, 0, 0, 0, List.of());
        }

        /** The parts of one disassembly, in stacks of their largest size. */
        public List<ItemStack> roll(RandomSource random) {
            List<ItemStack> stacks = new ArrayList<>();
            for (Yield yield : yields) {
                int count = yield.sure() + (random.nextFloat() < yield.chance() ? 1 : 0);
                while (count > 0) {
                    ItemStack stack = yield.item().copyWithCount(Math.min(count, yield.item().getMaxStackSize()));
                    count -= stack.getCount();
                    stacks.add(stack);
                }
            }
            return stacks;
        }
    }

    /** Parts at their full value, and the tool they call for if that is given. */
    private record Parts(List<Yield> yields, @Nullable ToolKind tool) {
    }

    private Disassembly() {
    }

    /** Takes the whole input stack apart with the tool (which may be empty). */
    public static Plan plan(Level level, ItemStack input, ItemStack tool) {
        if (input.isEmpty()) {
            return Plan.EMPTY;
        }
        if (isFilled(input)) {
            return Plan.of(Status.FILLED);
        }
        SalvageRules.Rule rule = SalvageRules.INSTANCE.find(input);
        if (rule != null && rule.disabled()) {
            return Plan.of(Status.FORBIDDEN);
        }
        Parts parts = rule != null ? fromRule(rule, input.getCount()) : fromItem(level, input);
        if (parts == null || parts.yields().isEmpty()) {
            return Plan.of(Status.NOTHING);
        }

        float units = 0;
        for (Yield yield : parts.yields()) {
            units += yield.expected();
        }
        ToolKind kind = parts.tool() != null ? parts.tool() : ToolKind.forParts(parts.yields());
        float share = share(tool, kind) * condition(input);
        List<Yield> yields = new ArrayList<>();
        for (Yield yield : parts.yields()) {
            yields.add(new Yield(yield.item(), yield.expected() * share));
        }
        yields.removeIf(yield -> yield.expected() < 0.001F);

        float seconds = Mth.clamp((2 + 0.6F * units) * pace(tool, kind), MIN_SECONDS,
                ZimovkaConfig.DISASSEMBLY_SECONDS.get());
        int wear = ToolKind.isTool(tool) ? (int) Math.min(32, 1 + units / 6) : 0;
        return new Plan(Status.READY, kind, share, Math.round(seconds * 20), wear, List.copyOf(yields));
    }

    private static Parts fromRule(SalvageRules.Rule rule, int count) {
        List<Yield> yields = new ArrayList<>();
        for (Yield result : rule.results()) {
            add(yields, result.item(), result.expected() * count);
        }
        return new Parts(yields, rule.tool());
    }

    /** Without a rule: paint is raw material, a pot tells its parts itself, the rest come from recipes. */
    @Nullable
    private static Parts fromItem(Level level, ItemStack input) {
        // Mixed dyes cannot be unmixed.
        if (input.is(Tags.Items.DYES)) {
            return null;
        }
        Parts pot = fromPot(input);
        return pot != null ? pot : fromRecipes(level, input);
    }

    /** A decorated pot remembers the bricks and sherds it was made of. */
    @Nullable
    private static Parts fromPot(ItemStack input) {
        CompoundTag data = input.is(Items.DECORATED_POT) ? BlockItem.getBlockEntityData(input) : null;
        if (data == null) {
            return null;
        }
        ListTag sherds = data.getList(DecoratedPotBlockEntity.TAG_SHERDS, Tag.TAG_STRING);
        List<Yield> yields = new ArrayList<>();
        for (int i = 0; i < Math.min(sherds.size(), 4); i++) {
            ResourceLocation name = ResourceLocation.tryParse(sherds.getString(i));
            Item item = name == null ? null : ForgeRegistries.ITEMS.getValue(name);
            if (item != null && item != Items.AIR) {
                add(yields, new ItemStack(item), input.getCount());
            }
        }
        return yields.isEmpty() ? null : new Parts(yields, null);
    }

    @Nullable
    private static Parts fromRecipes(Level level, ItemStack input) {
        RecipeIndex index = RecipeIndex.of(level);
        int count = input.getCount();
        List<Yield> yields = new ArrayList<>();
        RecipeIndex.Entry assembly = index.assembly(input).orElse(null);
        if (assembly != null) {
            float batches = count / (float) assembly.result().getCount();
            boolean repainted = RecipeIndex.kindred(assembly, input);
            for (ItemStack[] options : assembly.inputs()) {
                ItemStack part = pick(options);
                // Crafting gave the bucket or bottle back, only the content went into the item. Paint put
                // on a finished thing does not come off again.
                if (!part.hasCraftingRemainingItem() && !(repainted && part.is(Tags.Items.DYES))) {
                    add(yields, part, batches);
                }
            }
            return new Parts(yields, null);
        }
        RecipeIndex.Entry processing = index.processing(input).orElse(null);
        if (processing != null) {
            add(yields, processing.result(), processing.result().getCount() * count);
            // Cutting up a log calls for the tool of the log, not of the planks.
            return new Parts(yields, ToolKind.forPart(input));
        }
        return null;
    }

    /**
     * The item of an ingredient that accepts several: the vanilla one if there is one, the white one of
     * a set of colours, since that is what dyed things are made from, and never a carved one, since
     * carving makes a block out of the plain one.
     */
    private static ItemStack pick(ItemStack[] options) {
        ItemStack vanilla = null;
        for (ItemStack option : options) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(option.getItem());
            if (id == null || !id.getNamespace().equals("minecraft") || id.getPath().startsWith("chiseled_")) {
                continue;
            }
            if (id.getPath().startsWith("white_")) {
                return option;
            }
            if (vanilla == null) {
                vanilla = option;
            }
        }
        return vanilla != null ? vanilla : options[0];
    }

    private static void add(List<Yield> yields, ItemStack item, float amount) {
        for (int i = 0; i < yields.size(); i++) {
            Yield yield = yields.get(i);
            if (ItemStack.isSameItemSameTags(yield.item(), item)) {
                yields.set(i, new Yield(yield.item(), yield.expected() + amount));
                return;
            }
        }
        yields.add(new Yield(item.copyWithCount(1), amount));
    }

    private static float share(ItemStack tool, ToolKind kind) {
        if (tool.isEmpty()) {
            return HANDS;
        }
        if (!kind.suits(tool)) {
            return WRONG_TOOL;
        }
        return switch (ToolKind.level(tool)) {
            case 0 -> 0.5F;
            case 1 -> 0.65F;
            case 2 -> 0.8F;
            default -> 1;
        };
    }

    /** How long the work takes compared with a stone tool: better tools are quicker. */
    private static float pace(ItemStack tool, ToolKind kind) {
        if (tool.isEmpty()) {
            return 1.5F;
        }
        if (!kind.suits(tool)) {
            return 1.35F;
        }
        return switch (ToolKind.level(tool)) {
            case 0 -> 1.2F;
            case 1 -> 1;
            case 2 -> 0.85F;
            case 3 -> 0.7F;
            default -> 0.55F;
        };
    }

    /** A worn item gives back less. */
    public static float condition(ItemStack stack) {
        if (!stack.isDamageableItem()) {
            return 1;
        }
        return Mth.clamp((stack.getMaxDamage() - stack.getDamageValue()) / (float) stack.getMaxDamage(), 0, 1);
    }

    /** Containers that still hold something would lose it, so they are refused. */
    private static boolean isFilled(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof MilkBucketItem || item instanceof SolidBucketItem
                || item instanceof BucketItem bucket && bucket.getFluid() != Fluids.EMPTY) {
            return true;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            CompoundTag block = tag.getCompound("BlockEntityTag");
            if (!block.getList("Items", Tag.TAG_COMPOUND).isEmpty() || !block.getList("Bees", Tag.TAG_COMPOUND).isEmpty()
                    || !tag.getList("Items", Tag.TAG_COMPOUND).isEmpty()) {
                return true;
            }
        }
        boolean items = stack.getCapability(ForgeCapabilities.ITEM_HANDLER).map(Disassembly::holdsItems).orElse(false);
        boolean fluid = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).map(Disassembly::holdsFluid)
                .orElse(false);
        return items || fluid;
    }

    private static boolean holdsItems(IItemHandler handler) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (!handler.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static boolean holdsFluid(IFluidHandlerItem handler) {
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            if (!handler.getFluidInTank(tank).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
