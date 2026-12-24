package com.zimovka.health;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Attaches a {@link PlayerHealth} to every player. On the client it mirrors the server's. */
public final class HealthCapability {
    public static final Capability<PlayerHealth> HEALTH = CapabilityManager.get(new CapabilityToken<>() {
    });

    private HealthCapability() {
    }

    /** The health of a player, or null when the player is being removed. */
    @Nullable
    public static PlayerHealth of(Player player) {
        return player.getCapability(HEALTH).orElse(null);
    }

    static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final PlayerHealth health = new PlayerHealth();
        private LazyOptional<PlayerHealth> optional = LazyOptional.of(() -> health);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
            return HEALTH.orEmpty(capability, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return health.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            health.load(tag);
        }

        /**
         * Runs whenever the player leaves the world. A portal puts the same player back, so a new handle
         * is made for then; the old one stays invalid for whoever kept it.
         */
        void invalidate() {
            optional.invalidate();
            optional = LazyOptional.of(() -> health);
        }
    }
}
