package com.zimovka.network;

import com.zimovka.disassembly.DisassemblyMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The player clicked the disassembly tab of the inventory. */
record OpenDisassemblyPacket() {
    void encode(FriendlyByteBuf buffer) {
    }

    static OpenDisassemblyPacket decode(FriendlyByteBuf buffer) {
        return new OpenDisassemblyPacket();
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            DisassemblyMenu.open(player);
        }
    }
}
