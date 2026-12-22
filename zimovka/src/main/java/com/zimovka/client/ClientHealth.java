package com.zimovka.client;

import com.zimovka.health.HealthCapability;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.Surroundings;
import com.zimovka.network.HealthSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** What the server last told about the local player. */
public final class ClientHealth {
    private static final PlayerHealth NOTHING = new PlayerHealth();

    private static float bodyTemp;
    private static float exposureTemp;
    private static Surroundings surroundings = Surroundings.COMFORT;
    private static boolean nearHeat;

    private ClientHealth() {
    }

    public static void accept(HealthSyncPacket packet) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PlayerHealth health = HealthCapability.of(player);
        if (health != null) {
            health.load(packet.health());
        }
        bodyTemp = packet.bodyTemp();
        exposureTemp = packet.exposureTemp();
        surroundings = packet.surroundings();
        nearHeat = packet.nearHeat();
    }

    public static void reset() {
        bodyTemp = 0;
        exposureTemp = 0;
        surroundings = Surroundings.COMFORT;
        nearHeat = false;
    }

    /** The local player's health; never null. */
    public static PlayerHealth health() {
        LocalPlayer player = Minecraft.getInstance().player;
        PlayerHealth health = player == null ? null : HealthCapability.of(player);
        return health == null ? NOTHING : health;
    }

    public static float bodyTemp() {
        return bodyTemp;
    }

    /** Body temperature without the fever. */
    public static float exposureTemp() {
        return exposureTemp;
    }

    public static Surroundings surroundings() {
        return surroundings;
    }

    public static boolean nearHeat() {
        return nearHeat;
    }
}
