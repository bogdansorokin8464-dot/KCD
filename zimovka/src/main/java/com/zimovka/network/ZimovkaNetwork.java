package com.zimovka.network;

import com.zimovka.ZimovkaMod;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.health.PlayerHealth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ZimovkaNetwork {
    private static final String PROTOCOL = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ZimovkaMod.MOD_ID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private ZimovkaNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(HealthSyncPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(HealthSyncPacket::encode)
                .decoder(HealthSyncPacket::decode)
                .consumerMainThread(HealthSyncPacket::handle)
                .add();
    }

    public static void sync(ServerPlayer player, PlayerHealth health) {
        if (player instanceof FakePlayer || player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new HealthSyncPacket(health.save(),
                (float) ColdSweatBridge.bodyTemp(player), (float) ColdSweatBridge.exposureTemp(player),
                (float) ColdSweatBridge.worldTemp(player), (float) ColdSweatBridge.freezingPoint(player),
                (float) ColdSweatBridge.burningPoint(player), ColdSweatBridge.surroundings(player), health.nearHeat()));
    }
}
