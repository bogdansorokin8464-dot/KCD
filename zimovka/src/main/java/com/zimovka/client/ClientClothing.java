package com.zimovka.client;

import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.network.ClothingSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.player.Player;

/** Puts the clothes the server tells about onto the players on this side. */
public final class ClientClothing {
    private ClientClothing() {
    }

    public static void accept(ClothingSyncPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(packet.entityId()) instanceof Player player) {
            Wardrobe wardrobe = ClothingCapability.of(player);
            if (wardrobe != null) {
                wardrobe.load(packet.clothes());
            }
        }
    }
}
