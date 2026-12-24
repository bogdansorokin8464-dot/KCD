package com.zimovka.network;

import com.zimovka.client.ClientClothing;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** What a player wears under the armor, for the clients that see them. */
public record ClothingSyncPacket(int entityId, CompoundTag clothes) {
    void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeNbt(clothes);
    }

    static ClothingSyncPacket decode(FriendlyByteBuf buffer) {
        return new ClothingSyncPacket(buffer.readVarInt(), buffer.readNbt());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientClothing.accept(this));
    }
}
