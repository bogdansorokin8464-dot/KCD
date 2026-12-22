package com.zimovka.health;

import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Turns the world around a player into an {@link Environment}. */
public final class EnvironmentSensor {
    private EnvironmentSensor() {
    }

    public static Environment sense(ServerPlayer player, PlayerHealth health) {
        boolean inWater = player.isInWater();
        boolean inRain = !inWater && player.level().isRainingAt(BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()));
        // Looking for fire is the only costly part, so it runs every other second.
        if (--health.nearHeatAge <= 0) {
            health.nearHeat = isNearHeat(player);
            health.nearHeatAge = 2;
        }
        return new Environment(ColdSweatBridge.exposureTemp(player), inWater, inRain, health.nearHeat,
                player.getTicksFrozen() > 40, player.getFoodData().getFoodLevel(),
                ColdSweatBridge.coldProof(player), ColdSweatBridge.heatProof(player));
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
