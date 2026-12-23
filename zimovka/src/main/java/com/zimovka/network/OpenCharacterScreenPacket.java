package com.zimovka.network;

import com.zimovka.client.CharacterCreationOpener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

/** Server-to-client notification for opening the first-spawn character dossier. */
public record OpenCharacterScreenPacket() {
    public static void encode(OpenCharacterScreenPacket packet, FriendlyByteBuf buffer) { }
    public static OpenCharacterScreenPacket decode(FriendlyByteBuf buffer) { return new OpenCharacterScreenPacket(); }
    public static void handle(OpenCharacterScreenPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> CharacterCreationOpener::open));
        context.setPacketHandled(true);
    }
}
