package com.zimovka.client;

import com.zimovka.client.hud.ThoughtOverlay;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.Disease;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.voice.Condition;
import com.zimovka.voice.Narrator;
import com.zimovka.voice.Thought;
import com.zimovka.world.Blizzard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.RandomSource;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/** Watches the player and lets the character speak up. */
final class Thoughts {
    /** Ticks before the same thought may come back. */
    private static final int REPEAT = 45 * 20;
    private static final int URGENT_REPEAT = 20 * 20;

    private static final RandomSource RANDOM = RandomSource.create();
    private static final Map<Thought, Integer> SAID = new EnumMap<>(Thought.class);

    @Nullable
    private static Condition last;
    private static int age;
    private static int untilMusing;

    private Thoughts() {
    }

    static void reset() {
        last = null;
        SAID.clear();
        ThoughtOverlay.clear();
    }

    static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            return;
        }
        ThoughtOverlay.tick();
        if (!ZimovkaClientConfig.THOUGHTS.get() || !ClientHealth.synced() || !player.isAlive()
                || player.isCreative() || player.isSpectator()) {
            last = null;
            return;
        }
        age++;
        Condition now = read(player);
        if (last == null) {
            last = now;
            untilMusing = interval() / 2;
            return;
        }
        Thought change = Narrator.onChange(last, now);
        last = now;
        if (change != null) {
            if (say(change)) {
                untilMusing = Math.max(untilMusing, interval() / 2);
            }
        } else if (--untilMusing <= 0) {
            Thought musing = Narrator.dwellingOn(now, RANDOM);
            if (musing != null) {
                say(musing);
            }
            untilMusing = interval();
        }
    }

    private static boolean say(Thought thought) {
        Integer said = SAID.get(thought);
        if (said != null && age - said < (thought.urgent() ? URGENT_REPEAT : REPEAT)) {
            return false;
        }
        if (!ThoughtOverlay.offer(thought)) {
            return false;
        }
        SAID.put(thought, age);
        return true;
    }

    private static int interval() {
        return Math.round(ZimovkaClientConfig.THOUGHT_INTERVAL.get() * 20 * (0.7F + 0.6F * RANDOM.nextFloat()));
    }

    private static Condition read(LocalPlayer player) {
        PlayerHealth health = ClientHealth.health();
        Map<Disease, Integer> illness = new EnumMap<>(Disease.class);
        health.cases().forEach((disease, active) -> illness.put(disease, active.stage()));
        boolean medicated = false;
        for (Medicine medicine : Medicine.values()) {
            medicated |= health.isActive(medicine);
        }
        boolean drowning = player.isUnderWater() && player.getAirSupply() <= player.getMaxAirSupply() / 4;
        boolean snowEyes = !player.level().isRainingAt(player.blockPosition()) && player.level().isDay()
                && ClientHealth.bodyTemp() < 0 && player.getViewVector(1.0F).y < -0.05;
        return new Condition(ClientHealth.bodyTemp(), player.getHealth() / Math.max(1, player.getMaxHealth()),
                player.getFoodData().getFoodLevel(), health.wetness(), drowning, ClientHealth.nearHeat(),
                health.restedSeconds() > 0, medicated, illness,
                Blizzard.clientActive, health.bleedingSeconds() > 0, health.fractureSeconds() > 0,
                health.aftermathSeconds() > 0);
    }
}
