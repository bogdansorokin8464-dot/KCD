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
    private static float worldTemp;
    private static float freezingPoint;
    private static float burningPoint;
    private static boolean synced;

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
        worldTemp = packet.worldTemp();
        freezingPoint = packet.freezingPoint();
        burningPoint = packet.burningPoint();
        synced = true;
    }

    public static void reset() {
        bodyTemp = 0;
        exposureTemp = 0;
        surroundings = Surroundings.COMFORT;
        nearHeat = false;
        worldTemp = 0;
        freezingPoint = 0;
        burningPoint = 0;
        synced = false;
    }

    /** Whether the server has told about this player since joining. */
    public static boolean synced() {
        return synced;
    }

    /** Temperature of the air around, in Cold Sweat's Minecraft units. */
    public static float worldTemp() {
        return worldTemp;
    }

    public static float freezingPoint() {
        return freezingPoint;
    }

    public static float burningPoint() {
        return burningPoint;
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
