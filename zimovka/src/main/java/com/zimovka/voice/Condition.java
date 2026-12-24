package com.zimovka.voice;

import com.zimovka.health.Disease;

import java.util.EnumMap;
import java.util.Map;

/**
 * How the character feels at one moment.
 *
 * @param body      Cold Sweat body temperature, with the fever
 * @param health    from 0 to 1 of the maximum
 * @param food      hunger bar, 0 to 20
 * @param wetness   from 0 (dry) to 1 (soaked)
 * @param drowning  running out of air
 * @param nearHeat  a fire within reach
 * @param rested    a good night's sleep still counts
 * @param medicated some medicine is working
 * @param illness   stage of every active disease
 */
public record Condition(float body, float health, int food, float wetness, boolean drowning, boolean nearHeat,
                        boolean rested, boolean medicated, Map<Disease, Integer> illness,
                        boolean blizzard, boolean bleeding, boolean broken, boolean aftermath) {

    public static final Condition WELL = new Condition(0, 1, 20, 0, false, false, false, false, Map.of(),
            false, false, false, false);

    public int stage(Disease disease) {
        return illness.getOrDefault(disease, 0);
    }

    public Condition withBody(float value) {
        return new Condition(value, health, food, wetness, drowning, nearHeat, rested, medicated, illness,
                blizzard, bleeding, broken, aftermath);
    }

    public Condition withHealth(float value) {
        return new Condition(body, value, food, wetness, drowning, nearHeat, rested, medicated, illness,
                blizzard, bleeding, broken, aftermath);
    }

    public Condition withFood(int value) {
        return new Condition(body, health, value, wetness, drowning, nearHeat, rested, medicated, illness,
                blizzard, bleeding, broken, aftermath);
    }

    public Condition withWetness(float value) {
        return new Condition(body, health, food, value, drowning, nearHeat, rested, medicated, illness,
                blizzard, bleeding, broken, aftermath);
    }

    /** The same condition with a disease at a stage; stage 0 takes it away. */
    public Condition withStage(Disease disease, int stage) {
        Map<Disease, Integer> changed = new EnumMap<>(Disease.class);
        changed.putAll(illness);
        if (stage > 0) {
            changed.put(disease, stage);
        } else {
            changed.remove(disease);
        }
        return new Condition(body, health, food, wetness, drowning, nearHeat, rested, medicated, changed,
                blizzard, bleeding, broken, aftermath);
    }
}
