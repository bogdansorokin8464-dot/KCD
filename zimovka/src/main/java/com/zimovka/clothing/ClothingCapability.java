package com.zimovka.clothing;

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

/** Attaches a {@link Wardrobe} to every player. On the client it mirrors the server's. */
public final class ClothingCapability {
    public static final Capability<Wardrobe> CLOTHING = CapabilityManager.get(new CapabilityToken<>() {
    });

    private ClothingCapability() {
    }

    /** The clothes of a player, or null when the player is being removed. */
    @Nullable
    public static Wardrobe of(Player player) {
        return player.getCapability(CLOTHING).orElse(null);
    }

    static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final Wardrobe wardrobe = new Wardrobe();
        private LazyOptional<Wardrobe> optional = LazyOptional.of(() -> wardrobe);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
            return CLOTHING.orEmpty(capability, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return wardrobe.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            wardrobe.load(tag);
        }

        /**
         * Runs whenever the player leaves the world. A portal puts the same player back, so a new handle
         * is made for then; the old one stays invalid for whoever kept it.
         */
        void invalidate() {
            optional.invalidate();
            optional = LazyOptional.of(() -> wardrobe);
        }
    }
}
