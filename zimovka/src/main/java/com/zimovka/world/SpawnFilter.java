package com.zimovka.world;

import com.zimovka.ZimovkaMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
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
    /** Hostile beasts: more animal than monster, so they stay. Everything else hostile goes. */
    private static final Set<EntityType<?>> BEASTS = Set.of(
            EntityTypes.HOGLIN, EntityTypes.ZOGLIN, EntityTypes.RAVAGER,
            EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER, EntityTypes.SILVERFISH, EntityTypes.ENDERMITE,
            EntityTypes.GUARDIAN, EntityTypes.ELDER_GUARDIAN, EntityTypes.SLIME, EntityTypes.MAGMA_CUBE,
            EntityTypes.PHANTOM, EntityTypes.SHULKER);

    private SpawnFilter() {
    }

    /** Whether a creature of this kind may exist in the world at all. */
    public static boolean isBlocked(EntityType<?> type) {
        return type.getCategory() == MobCategory.MONSTER && !BEASTS.contains(type);
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob
                && isBlocked(mob.getType())) {
            event.setCanceled(true);
        }
    }
}
