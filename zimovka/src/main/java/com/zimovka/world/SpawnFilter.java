package com.zimovka.world;

import com.zimovka.ZimovkaMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * This winter has wildlife, not monsters. A hostile creature that reads as a beast may still
 * come out of the dark; anything else hostile simply never arrives: no dead men walking,
 * no creepers, no witches. Animals and the harmless are not touched.
 */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class SpawnFilter {
    /** Hostile beasts, by registry id: more animal than monster, so they stay. */
    private static final Set<String> BEASTS = Set.of(
            "minecraft:hoglin", "minecraft:zoglin", "minecraft:ravager",
            "minecraft:spider", "minecraft:cave_spider", "minecraft:silverfish", "minecraft:endermite",
            "minecraft:guardian", "minecraft:elder_guardian", "minecraft:slime", "minecraft:magma_cube",
            "minecraft:phantom", "minecraft:shulker");

    private SpawnFilter() {
    }

    /** Whether a creature of this kind may exist in the world at all. */
    public static boolean isBlocked(EntityType<?> type) {
        return type.getCategory() == MobCategory.MONSTER
                && !BEASTS.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob
                && isBlocked(mob.getType())) {
            event.setCanceled(true);
        }
    }
}
