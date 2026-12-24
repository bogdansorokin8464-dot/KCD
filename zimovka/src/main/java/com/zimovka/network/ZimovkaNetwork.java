package com.zimovka.network;

import com.zimovka.ZimovkaMod;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.disassembly.Disassembly;
import com.zimovka.health.PlayerHealth;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ZimovkaNetwork {
    private static final String PROTOCOL = "5";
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
        CHANNEL.messageBuilder(OpenDisassemblyPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenDisassemblyPacket::encode)
                .decoder(OpenDisassemblyPacket::decode)
                .consumerMainThread(OpenDisassemblyPacket::handle)
                .add();
        CHANNEL.messageBuilder(DisassemblyPlanPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(DisassemblyPlanPacket::encode)
                .decoder(DisassemblyPlanPacket::decode)
                .consumerMainThread(DisassemblyPlanPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenClothingPacket.class, 3, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenClothingPacket::encode)
                .decoder(OpenClothingPacket::decode)
                .consumerMainThread(OpenClothingPacket::handle)
                .add();
        CHANNEL.messageBuilder(ClothingSyncPacket.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ClothingSyncPacket::encode)
                .decoder(ClothingSyncPacket::decode)
                .consumerMainThread(ClothingSyncPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenCharacterScreenPacket.class, 5, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenCharacterScreenPacket::encode).decoder(OpenCharacterScreenPacket::decode)
                .consumerMainThread(OpenCharacterScreenPacket::handle).add();
        CHANNEL.messageBuilder(ChooseCharacterPerksPacket.class, 6, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ChooseCharacterPerksPacket::encode).decoder(ChooseCharacterPerksPacket::decode)
                .consumerMainThread(ChooseCharacterPerksPacket::handle).add();
    }

    /** Asks the server, from the client, to switch the inventory to the disassembly tab. */
    public static void openCharacterCreation(ServerPlayer player) {
        if (!(player instanceof FakePlayer) && player.connection != null)
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenCharacterScreenPacket());
    }

    public static void choosePerks(java.util.Collection<com.zimovka.character.CharacterPerk> perks) {
        CHANNEL.sendToServer(new ChooseCharacterPerksPacket(perks.stream().map(Enum::name).toList()));
    }

    public static void openDisassembly() {
        CHANNEL.sendToServer(new OpenDisassemblyPacket());
    }

    /** Asks the server, from the client, to switch the inventory to the clothing tab. */
    public static void openClothing() {
        CHANNEL.sendToServer(new OpenClothingPacket());
    }

    /** Tells the wearer and everyone who sees them what is worn under the armor. */
    public static void syncClothing(ServerPlayer player, Wardrobe wardrobe) {
        if (player instanceof FakePlayer || player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new ClothingSyncPacket(player.getId(), wardrobe.save()));
    }

    /** Tells one player who has just come near what another wears. */
    public static void showClothing(ServerPlayer watcher, ServerPlayer wearer, Wardrobe wardrobe) {
        if (watcher instanceof FakePlayer || watcher.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher),
                new ClothingSyncPacket(wearer.getId(), wardrobe.save()));
    }

    public static void sendPlan(ServerPlayer player, int containerId, Disassembly.Plan plan) {
        if (player instanceof FakePlayer || player.connection == null) {
            return;
        }
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DisassemblyPlanPacket(containerId, plan));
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
