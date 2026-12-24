package com.zimovka.network;

import com.zimovka.world.Blizzard;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Whether a snowstorm is blowing, so the fog can close in on the client. */
public record BlizzardSyncPacket(boolean active) {

    void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(active);
    }

    static BlizzardSyncPacket decode(FriendlyByteBuf buffer) {
        return new BlizzardSyncPacket(buffer.readBoolean());
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Blizzard.clientActive = active);
    }
}
