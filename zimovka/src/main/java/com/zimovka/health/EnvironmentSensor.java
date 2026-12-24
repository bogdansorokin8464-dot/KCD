package com.zimovka.health;

import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.registry.ModItems;
import com.zimovka.registry.ModTags;
import com.zimovka.world.Blizzard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Turns the world around a player into an {@link Environment}. */
public final class EnvironmentSensor {
    private EnvironmentSensor() {
    }

    public static Environment sense(ServerPlayer player, PlayerHealth health) {
        boolean inWater = player.isInWater();
        BlockPos eye = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        boolean inRain = !inWater && player.level().isRainingAt(eye) && !wearingCloak(player);
        // Looking for fire is the only costly part, so it runs every other second.
        if (--health.nearHeatAge <= 0) {
            health.nearHeat = isNearHeat(player);
            health.nearHeatAge = 2;
        }
        double temp = ColdSweatBridge.exposureTemp(player);
        if (temp < 0) {
            // Under a roof the wind does not reach; in the open it does, and a blizzard brings it down hard.
            if (!player.level().canSeeSky(eye)) {
                temp += 6;
            } else {
                if (player.getY() > 150) {
                    temp -= 4;
                }
                if (Blizzard.isActive(player.level())) {
                    temp -= 18;
                }
            }
        }
        return new Environment(temp, inWater, inRain, health.nearHeat,
                player.getTicksFrozen() > 40, player.getFoodData().getFoodLevel(),
                ColdSweatBridge.coldProof(player), ColdSweatBridge.heatProof(player));
    }

    /** The waterproof cloak sheds the rain; it does nothing while swimming. */
    private static boolean wearingCloak(ServerPlayer player) {
        Wardrobe wardrobe = ClothingCapability.of(player);
        return wardrobe != null
                && (wardrobe.get(ClothingLayer.CLOTHING, EquipmentSlot.CHEST).is(ModItems.of(Garment.WATERPROOF_CLOAK))
                || wardrobe.get(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST).is(ModItems.of(Garment.WATERPROOF_CLOAK)));
    }

    public static boolean isNearHeat(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 2, 3))) {
            BlockState state = player.level().getBlockState(pos);
            if (state.is(ModTags.HEAT_SOURCES)
                    && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT))) {
                return true;
            }
        }
        return false;
    }
}
