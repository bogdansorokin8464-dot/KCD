package com.kcd;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server-side configuration ({@code serverconfig/kcd-server.toml}).
 *
 * <p>Every accessor falls back to the default value while the config file is not loaded (for
 * example during early startup), so callers never have to null-check.
 */
public final class KcdConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.DoubleValue XP_MULTIPLIER;
    private static final ModConfigSpec.BooleanValue DISABLE_NATURAL_REGENERATION;
    private static final ModConfigSpec.DoubleValue PASSIVE_HEALTH_REGEN_PER_MINUTE;

    private static final ModConfigSpec.DoubleValue BASE_STAMINA;
    private static final ModConfigSpec.DoubleValue STAMINA_PER_VITALITY;
    private static final ModConfigSpec.DoubleValue SPRINT_DRAIN_PER_SECOND;
    private static final ModConfigSpec.DoubleValue SWIM_DRAIN_PER_SECOND;
    private static final ModConfigSpec.DoubleValue JUMP_COST;
    private static final ModConfigSpec.DoubleValue STAMINA_REGEN_DELAY_SECONDS;
    private static final ModConfigSpec.DoubleValue BASE_STAMINA_REGEN_PER_SECOND;
    private static final ModConfigSpec.DoubleValue STAMINA_REGEN_PER_VITALITY;

    private static final ModConfigSpec.DoubleValue NOURISHMENT_DECAY_PER_SECOND;
    private static final ModConfigSpec.DoubleValue NOURISHMENT_SPRINT_DECAY_PER_SECOND;
    private static final ModConfigSpec.DoubleValue NOURISHMENT_PER_FOOD_POINT;
    private static final ModConfigSpec.DoubleValue HEAL_PER_FOOD_POINT;
    private static final ModConfigSpec.DoubleValue STARVATION_INTERVAL_SECONDS;
    private static final ModConfigSpec.DoubleValue STARVATION_DAMAGE;

    private static final ModConfigSpec.DoubleValue ENERGY_DECAY_PER_SECOND;
    private static final ModConfigSpec.DoubleValue SLEEP_ENERGY_RESTORE;

    static {
        BUILDER.push("rpg");
        XP_MULTIPLIER = BUILDER
                .comment("Multiplier applied to all experience gained by players.")
                .defineInRange("xpMultiplier", 1.0, 0.0, 100.0);
        DISABLE_NATURAL_REGENERATION = BUILDER
                .comment("Sets the naturalRegeneration game rule to false in every level when the server starts.",
                        "Kingdom Come: Deliverance has no passive health regeneration: health is restored by food, bandages, potions and sleep.")
                .define("disableNaturalRegeneration", true);
        PASSIVE_HEALTH_REGEN_PER_MINUTE = BUILDER
                .comment("Health points regenerated per minute while out of combat, well fed and rested.",
                        "Set to 0 to disable passive regeneration completely (the most faithful setting).")
                .defineInRange("passiveHealthRegenPerMinute", 0.0, 0.0, 200.0);

        BUILDER.push("stamina");
        BASE_STAMINA = BUILDER
                .comment("Maximum stamina before Vitality is taken into account.")
                .defineInRange("baseStamina", 60.0, 1.0, 1000.0);
        STAMINA_PER_VITALITY = BUILDER
                .comment("Extra maximum stamina granted by each Vitality level.")
                .defineInRange("staminaPerVitality", 5.0, 0.0, 100.0);
        SPRINT_DRAIN_PER_SECOND = BUILDER
                .comment("Stamina drained per second while sprinting.")
                .defineInRange("sprintDrainPerSecond", 3.0, 0.0, 100.0);
        SWIM_DRAIN_PER_SECOND = BUILDER
                .comment("Stamina drained per second while swimming.")
                .defineInRange("swimDrainPerSecond", 2.0, 0.0, 100.0);
        JUMP_COST = BUILDER
                .comment("Stamina consumed by a single jump. Keep it low: auto-jump makes players jump constantly.")
                .defineInRange("jumpCost", 1.0, 0.0, 100.0);
        STAMINA_REGEN_DELAY_SECONDS = BUILDER
                .comment("Seconds without spending stamina before regeneration starts.")
                .defineInRange("regenDelaySeconds", 1.5, 0.0, 60.0);
        BASE_STAMINA_REGEN_PER_SECOND = BUILDER
                .comment("Stamina regenerated per second at Vitality 1.")
                .defineInRange("baseRegenPerSecond", 8.0, 0.0, 1000.0);
        STAMINA_REGEN_PER_VITALITY = BUILDER
                .comment("Extra stamina regeneration per second for each Vitality level above 1.")
                .defineInRange("regenPerVitality", 0.4, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("nourishment");
        NOURISHMENT_DECAY_PER_SECOND = BUILDER
                .comment("Nourishment lost per second while awake (100 is fully fed).")
                .defineInRange("decayPerSecond", 0.05, 0.0, 10.0);
        NOURISHMENT_SPRINT_DECAY_PER_SECOND = BUILDER
                .comment("Additional nourishment lost per second while sprinting.")
                .defineInRange("sprintDecayPerSecond", 0.03, 0.0, 10.0);
        NOURISHMENT_PER_FOOD_POINT = BUILDER
                .comment("Nourishment restored per point of vanilla food nutrition.")
                .defineInRange("nourishmentPerFoodPoint", 4.0, 0.0, 100.0);
        HEAL_PER_FOOD_POINT = BUILDER
                .comment("Health restored per point of vanilla food nutrition when eating.")
                .defineInRange("healPerFoodPoint", 0.5, 0.0, 20.0);
        STARVATION_INTERVAL_SECONDS = BUILDER
                .comment("Seconds between starvation damage ticks at zero nourishment.")
                .defineInRange("starvationIntervalSeconds", 30.0, 1.0, 3600.0);
        STARVATION_DAMAGE = BUILDER
                .comment("Damage dealt by each starvation tick. Starvation never drops health below 1.")
                .defineInRange("starvationDamage", 1.0, 0.0, 20.0);
        BUILDER.pop();

        BUILDER.push("energy");
        ENERGY_DECAY_PER_SECOND = BUILDER
                .comment("Energy lost per second while awake (100 is fully rested).")
                .defineInRange("decayPerSecond", 0.04, 0.0, 10.0);
        SLEEP_ENERGY_RESTORE = BUILDER
                .comment("Energy restored by sleeping in a bed.")
                .defineInRange("sleepEnergyRestore", 100.0, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private KcdConfig() {}

    public static double xpMultiplier() {
        return get(XP_MULTIPLIER, 1.0);
    }

    public static boolean disableNaturalRegeneration() {
        return get(DISABLE_NATURAL_REGENERATION, true);
    }

    public static double passiveHealthRegenPerMinute() {
        return get(PASSIVE_HEALTH_REGEN_PER_MINUTE, 0.0);
    }

    public static double baseStamina() {
        return get(BASE_STAMINA, 60.0);
    }

    public static double staminaPerVitality() {
        return get(STAMINA_PER_VITALITY, 5.0);
    }

    public static double sprintDrainPerSecond() {
        return get(SPRINT_DRAIN_PER_SECOND, 3.0);
    }

    public static double swimDrainPerSecond() {
        return get(SWIM_DRAIN_PER_SECOND, 2.0);
    }

    public static double jumpCost() {
        return get(JUMP_COST, 1.0);
    }

    public static int staminaRegenDelayTicks() {
        return (int) Math.round(get(STAMINA_REGEN_DELAY_SECONDS, 1.5) * 20.0);
    }

    public static double baseStaminaRegenPerSecond() {
        return get(BASE_STAMINA_REGEN_PER_SECOND, 8.0);
    }

    public static double staminaRegenPerVitality() {
        return get(STAMINA_REGEN_PER_VITALITY, 0.4);
    }

    public static double nourishmentDecayPerSecond() {
        return get(NOURISHMENT_DECAY_PER_SECOND, 0.05);
    }

    public static double nourishmentSprintDecayPerSecond() {
        return get(NOURISHMENT_SPRINT_DECAY_PER_SECOND, 0.03);
    }

    public static double nourishmentPerFoodPoint() {
        return get(NOURISHMENT_PER_FOOD_POINT, 4.0);
    }

    public static double healPerFoodPoint() {
        return get(HEAL_PER_FOOD_POINT, 0.5);
    }

    public static int starvationIntervalTicks() {
        return (int) Math.round(get(STARVATION_INTERVAL_SECONDS, 30.0) * 20.0);
    }

    public static double starvationDamage() {
        return get(STARVATION_DAMAGE, 1.0);
    }

    public static double energyDecayPerSecond() {
        return get(ENERGY_DECAY_PER_SECOND, 0.04);
    }

    public static double sleepEnergyRestore() {
        return get(SLEEP_ENERGY_RESTORE, 100.0);
    }

    private static double get(ModConfigSpec.DoubleValue value, double fallback) {
        return SPEC.isLoaded() ? value.get() : fallback;
    }

    private static boolean get(ModConfigSpec.BooleanValue value, boolean fallback) {
        return SPEC.isLoaded() ? value.get() : fallback;
    }
}
