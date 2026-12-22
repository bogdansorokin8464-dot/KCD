package com.zimovka.registry;

import com.zimovka.ZimovkaMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Datapacks can extend these to cover food, mobs and fires of other mods. */
public final class ModTags {
    /** Raw food that may upset the stomach. */
    public static final TagKey<Item> RAW_FOOD = item("raw_food");
    /** Spoiled or poisonous food. */
    public static final TagKey<Item> SPOILED_FOOD = item("spoiled_food");
    /** Creatures whose wounds may get infected. */
    public static final TagKey<EntityType<?>> INFECTIOUS = TagKey.create(Registries.ENTITY_TYPE, id("infectious"));
    /** Blocks that warm and dry a player standing near them. */
    public static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, id("heat_sources"));

    private ModTags() {
    }

    private static TagKey<Item> item(String name) {
        return TagKey.create(Registries.ITEM, id(name));
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(ZimovkaMod.MOD_ID, name);
    }
}
