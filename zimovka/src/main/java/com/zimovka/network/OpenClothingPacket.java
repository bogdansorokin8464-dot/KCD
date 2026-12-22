package com.zimovka.network;

import com.zimovka.clothing.ClothingMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The player clicked the clothing tab of the inventory. */
record OpenClothingPacket() {
    void encode(FriendlyByteBuf buffer) {
    }

    static OpenClothingPacket decode(FriendlyByteBuf buffer) {
        return new OpenClothingPacket();
    }

    void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            ClothingMenu.open(player);
        }
    }
}
