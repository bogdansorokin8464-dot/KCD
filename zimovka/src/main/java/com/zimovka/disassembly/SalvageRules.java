package com.zimovka.disassembly;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Hand-written parts for items without a fitting recipe, from {@code data/<namespace>/zimovka_salvage/}.
 * A data pack can add its own or forbid an item with {@code "disabled": true}. A rule beats recipes.
 */
public final class SalvageRules extends SimpleJsonResourceReloadListener {
    public static final SalvageRules INSTANCE = new SalvageRules();
    private static final Logger LOG = LogUtils.getLogger();

    record Rule(ResourceLocation id, Ingredient input, @Nullable ToolKind tool, boolean disabled,
                List<Disassembly.Yield> results) {
    }

    private volatile List<Rule> rules = List.of();

    private SalvageRules() {
        super(new Gson(), "zimovka_salvage");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Rule> loaded = new ArrayList<>();
        files.forEach((id, file) -> {
            try {
                loaded.add(read(id, GsonHelper.convertToJsonObject(file, "rule")));
            } catch (RuntimeException exception) {
                LOG.warn("Salvage rule {} is skipped: {}", id, exception.getMessage());
            }
        });
        // Rules of other data packs come before the built-in ones.
        loaded.sort(Comparator.<Rule, Boolean>comparing(rule -> rule.id().getNamespace().equals("zimovka"))
                .thenComparing(Rule::id));
        rules = List.copyOf(loaded);
    }

    private static Rule read(ResourceLocation id, JsonObject json) {
        Ingredient input = Ingredient.fromJson(json.get("input"));
        boolean disabled = GsonHelper.getAsBoolean(json, "disabled", false);
        ToolKind tool = json.has("tool")
                ? ToolKind.valueOf(GsonHelper.getAsString(json, "tool").toUpperCase(Locale.ROOT)) : null;
        List<Disassembly.Yield> results = new ArrayList<>();
        if (!disabled) {
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "results")) {
                JsonObject result = GsonHelper.convertToJsonObject(element, "result");
                ResourceLocation name = new ResourceLocation(GsonHelper.getAsString(result, "item"));
                Item item = ForgeRegistries.ITEMS.getValue(name);
                if (item == null || !ForgeRegistries.ITEMS.containsKey(name)) {
                    throw new IllegalArgumentException("no item " + name);
                }
                results.add(new Disassembly.Yield(new ItemStack(item), GsonHelper.getAsFloat(result, "count", 1)));
            }
        }
        return new Rule(id, input, tool, disabled, List.copyOf(results));
    }

    @Nullable
    Rule find(ItemStack stack) {
        for (Rule rule : rules) {
            if (rule.input().test(stack)) {
                return rule;
            }
        }
        return null;
    }
}
