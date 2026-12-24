package com.zimovka.health;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The rules of getting ill and recovering. It knows nothing about entities or the world, so it can be
 * tested by feeding it an {@link Environment}. One call to {@link #tick} is one second of game time.
 */
public final class HealthLogic {
    /** Seconds after recovery during which the same disease cannot come back. */
    public static final int RESISTANCE_AFTER_RECOVERY = 300;
    public static final int BANDAGE_PROTECTION = 600;
    public static final int ANTISEPTIC_PROTECTION = 120;
    public static final int COMPRESS_PROTECTION = 300;
    /** Seconds of flu immunity a vaccine gives. */
    public static final int VACCINE_PROTECTION = 3600;
    public static final int REST_SECONDS = 600;

    /** Settings of the server that change the rules. */
    public record Rules(float speed) {
        public static final Rules DEFAULT = new Rules(1);
    }

    /** Told about the things worth showing to the player. */
    public interface Listener {
        Listener NONE = new Listener() {
        };

        default void contracted(Disease disease) {
        }

        default void stageChanged(Disease disease, int from, int to) {
        }

        default void recovered(Disease disease) {
        }
    }

    private HealthLogic() {
    }

    public static void tick(PlayerHealth health, Environment env, Rules rules, RandomSource random, Listener listener) {
        updateWetness(health, env);
        updateExposure(health, env, rules);
        resolveExposure(health, random, listener);
        progressDiseases(health, env, rules, listener);
        complications(health, env, rules, random, listener);
        countDown(health);
        driftImmunity(health, env);
    }

    /** How easily the player falls ill: 1.5 with no immunity, 0.5 with full immunity. */
    public static float susceptibility(PlayerHealth health) {
        return 1.5F - health.immunity() / 100F;
    }

    // The conditions of recovery, shared with the journal. Temperatures are without the fever of the diseases.

    /** Chilled or soaked enough for illness to get worse. */
    public static boolean isCold(double temp, float wetness) {
        return temp <= -30 || wetness > 0.5F;
    }

    /** Warm and dry enough to recover. */
    public static boolean isWarm(double temp, float wetness) {
        return temp >= -20 && temp <= 40 && wetness < 0.25F;
    }

    public static boolean isFed(int food) {
        return food >= 14;
    }

    /** A night's sleep or a fire while not cold speeds recovery up. */
    public static boolean isResting(PlayerHealth health, double temp, boolean nearHeat) {
        return health.restedSeconds() > 0 || nearHeat && !isCold(temp, health.wetness());
    }

    private static void updateWetness(PlayerHealth health, Environment env) {
        float wet = health.wetness();
        if (env.inWater()) {
            wet += 0.25F;
        } else if (env.inRain()) {
            wet = wet < 0.8F ? Math.min(0.8F, wet + 0.05F) : wet;
        } else {
            wet -= env.nearHeat() ? 0.07F : env.bodyTemp() > 20 ? 0.03F : 0.015F;
        }
        health.setWetness(wet);
    }

    private static void updateExposure(PlayerHealth health, Environment env, Rules rules) {
        double temp = env.bodyTemp();
        float wet = health.wetness();

        // Catching a chill.
        double gain = 0;
        if (temp <= -25) {
            gain = 0.25 + (-temp - 25) / 75 * 1.2;
        } else if (wet > 0.5F && temp <= 0) {
            gain = 0.15;
        }
        gain *= (1 + wet) * (env.nearHeat() ? 0.25 : 1) * (1 - 0.5F * health.acclimation());
        if (env.coldProof()) {
            gain = 0;
        }
        if (gain > 0) {
            health.setChill(health.chill() + (float) gain * rules.speed());
        } else {
            boolean warm = temp >= -10 && wet < 0.25F;
            health.setChill(health.chill() - (warm ? (env.nearHeat() ? 1.5F : 1) : 0.2F));
        }

        // Freezing of hands and feet.
        double freezing = 0;
        if (temp <= -75) {
            freezing += (0.5 + (-temp - 75) / 75 * 2) * (1 + wet * 0.5) * (1 - 0.4F * health.acclimation());
        }
        if (env.powderSnow()) {
            freezing += 2;
        }
        if (env.coldProof()) {
            freezing = 0;
        }
        if (freezing > 0) {
            health.setFrost(health.frost() + (float) freezing * rules.speed());
        } else if (temp > -50 || env.coldProof()) {
            health.setFrost(health.frost() - (env.nearHeat() ? 3 : 1));
        }

        // Overheating.
        if (temp >= 60 && !env.heatProof() && !env.inWater()) {
            health.setHeat(health.heat() + (float) (0.3 + (temp - 60) / 90 * 1.5) * rules.speed());
        } else if (temp < 30 || env.inWater() || env.heatProof()) {
            health.setHeat(health.heat() - (env.inWater() ? 4 : 1));
        }
    }

    private static void resolveExposure(PlayerHealth health, RandomSource random, Listener listener) {
        if (health.chill() >= 100) {
            health.setChill(40);
            if (random.nextFloat() < 0.75F * susceptibility(health)) {
                catchChill(health, random, listener);
            }
        }
        if (health.frost() >= 100) {
            health.setFrost(50);
            catchOrWorsen(health, Disease.FROSTBITE, 25, listener);
        }
        if (health.heat() >= 100) {
            health.setHeat(50);
            catchOrWorsen(health, Disease.HEATSTROKE, 25, listener);
        }
    }

    private static void catchChill(PlayerHealth health, RandomSource random, Listener listener) {
        boolean cold = health.has(Disease.COLD);
        boolean flu = health.has(Disease.FLU);
        boolean advanced = health.stage(Disease.COLD) >= 2 || health.stage(Disease.FLU) >= 2;
        if (advanced && !health.has(Disease.PNEUMONIA) && random.nextFloat() < 0.5F) {
            catchDisease(health, Disease.PNEUMONIA, listener);
        } else if (cold || flu) {
            catchOrWorsen(health, cold ? Disease.COLD : Disease.FLU, 15, listener);
        } else {
            catchDisease(health, random.nextFloat() < 0.25F ? Disease.FLU : Disease.COLD, listener);
        }
    }

    /** Starts the disease unless the player already has it or has just recovered from it. */
    public static boolean catchDisease(PlayerHealth health, Disease disease, Listener listener) {
        if (health.has(disease) || health.resistanceSeconds(disease) > 0) {
            return false;
        }
        health.setSeverity(disease, disease.onset());
        listener.contracted(disease);
        return true;
    }

    private static void catchOrWorsen(PlayerHealth health, Disease disease, float amount, Listener listener) {
        if (health.has(disease)) {
            worsen(health, disease, amount, listener);
        } else {
            catchDisease(health, disease, listener);
        }
    }

    private static void worsen(PlayerHealth health, Disease disease, float amount, Listener listener) {
        int before = health.stage(disease);
        health.setSeverity(disease, health.get(disease).severity() + amount);
        if (health.stage(disease) != before) {
            listener.stageChanged(disease, before, health.stage(disease));
        }
    }

    /** A bite or a scratch of an infectious creature. */
    public static boolean tryInfect(PlayerHealth health, float chance, RandomSource random, Listener listener) {
        if (health.protectionSeconds() > 0 || random.nextFloat() >= chance * susceptibility(health)) {
            return false;
        }
        if (health.has(Disease.INFECTION)) {
            worsen(health, Disease.INFECTION, 10, listener);
            return true;
        }
        return catchDisease(health, Disease.INFECTION, listener);
    }

    /** Eating something raw or spoiled. */
    public static boolean tryPoison(PlayerHealth health, float chance, RandomSource random, Listener listener) {
        if (random.nextFloat() >= chance * susceptibility(health)) {
            return false;
        }
        if (health.has(Disease.POISONING)) {
            worsen(health, Disease.POISONING, 20, listener);
            return true;
        }
        return catchDisease(health, Disease.POISONING, listener);
    }

    /**
     * A cough of a sick player nearby. A cold or the flu first hides: the case is there and
     * already catching, but the symptoms and the message wait until the incubation is over.
     */
    public static boolean tryCatch(PlayerHealth health, Disease disease, float chance, RandomSource random, Listener listener) {
        if (random.nextFloat() >= chance * susceptibility(health) || health.has(disease)
                || health.resistanceSeconds(disease) > 0) {
            return false;
        }
        health.setSeverity(disease, disease.onset());
        if (disease == Disease.COLD || disease == Disease.FLU) {
            health.get(disease).setIncubation(60 + random.nextInt(121));
        } else {
            listener.contracted(disease);
        }
        return true;
    }

    private static void progressDiseases(PlayerHealth health, Environment env, Rules rules, Listener listener) {
        for (Disease disease : Disease.values()) {
            PlayerHealth.Case active = health.get(disease);
            if (active == null) {
                continue;
            }
            if (active.incubation() > 0) {
                active.setIncubation(active.incubation() - 1);
                health.setTrend(disease, 0);
                if (active.incubation() == 0) {
                    listener.contracted(disease);
                }
                continue;
            }
            float severity = active.severity();
            float change = naturalChange(health, env, disease, severity);
            boolean resting = isResting(health, env.bodyTemp(), env.nearHeat());
            if (change > 0) {
                change *= susceptibility(health) * rules.speed();
            } else {
                change *= (0.5F + health.immunity() / 100F) * (resting ? 1.5F : 1);
            }
            for (Medicine remedy : Medicine.values()) {
                if (health.isActive(remedy)) {
                    change -= remedy.power(disease, severity);
                }
            }

            int before = active.stage();
            health.setSeverity(disease, severity + change);
            if (health.has(disease)) {
                health.setTrend(disease, change);
                if (health.stage(disease) != before) {
                    listener.stageChanged(disease, before, health.stage(disease));
                }
            } else {
                health.setResistance(disease, RESISTANCE_AFTER_RECOVERY);
                health.setImmunity(health.immunity() + 5);
                health.recordSurvived(disease);
                int aftermath = active.worstStage() >= 3 ? 600 : active.worstStage() == 2 ? 300 : 90;
                health.setAftermath(Math.max(health.aftermathSeconds(), aftermath));
                listener.recovered(disease);
            }
        }
    }

    /** Change per second without medicine: positive gets worse, negative heals. */
    private static float naturalChange(PlayerHealth health, Environment env, Disease disease, float severity) {
        double temp = env.bodyTemp();
        boolean cold = isCold(env.bodyTemp(), health.wetness());
        boolean warm = isWarm(env.bodyTemp(), health.wetness());
        boolean fed = isFed(env.food());
        boolean hungry = env.food() <= 6;
        return switch (disease) {
            case COLD -> cold ? 0.12F : warm && fed ? -0.05F : hungry ? 0.05F : 0.02F;
            case FLU -> cold ? 0.12F : warm && fed ? -0.03F : 0.03F;
            // Pneumonia does not go away by itself once it has settled.
            case PNEUMONIA -> cold ? 0.1F : warm && fed ? (severity < 34 ? -0.02F : 0) : 0.03F;
            case FROSTBITE -> temp <= -75 ? 0.25F : temp > -30 ? (severity < 34 ? -0.08F : -0.01F) : 0;
            case HEATSTROKE -> temp >= 60 ? 0.3F : temp < 20 || env.inWater() ? -0.25F : -0.05F;
            case POISONING -> -0.1F;
            case INFECTION -> warm && fed && severity < 34 ? -0.03F : hungry ? 0.08F : 0.05F;
        };
    }

    /** A neglected cold or flu can go down into the lungs. */
    private static void complications(PlayerHealth health, Environment env, Rules rules, RandomSource random, Listener listener) {
        boolean severe = health.stage(Disease.COLD) == 3 || health.stage(Disease.FLU) == 3;
        if (severe && isCold(env.bodyTemp(), health.wetness()) && random.nextFloat() < 0.004F * susceptibility(health) * rules.speed()) {
            catchDisease(health, Disease.PNEUMONIA, listener);
        }
    }

    private static void countDown(PlayerHealth health) {
        for (Medicine remedy : Medicine.values()) {
            health.setMedicine(remedy, health.medicineSeconds(remedy) - 1);
        }
        for (Disease disease : Disease.values()) {
            health.setResistance(disease, health.resistanceSeconds(disease) - 1);
        }
        health.setProtection(health.protectionSeconds() - 1);
        health.setRested(health.restedSeconds() - 1);
        health.setBleeding(health.bleedingSeconds() - 1);
        health.setAftermath(health.aftermathSeconds() - 1);
        health.setFracture(health.fractureSeconds() - 1);
    }

    private static void driftImmunity(PlayerHealth health, Environment env) {
        float target = 65;
        if (isFed(env.food())) {
            target += 15;
        } else if (env.food() <= 6) {
            target -= 30;
        }
        if (isCold(env.bodyTemp(), health.wetness())) {
            target -= 15;
        } else if (env.nearHeat()) {
            target += 5;
        }
        if (health.restedSeconds() > 0) {
            target += 10;
        }
        target -= 8 * health.cases().size();
        health.setImmunity(health.immunity() + Mth.clamp(target - health.immunity(), -0.1F, 0.1F));
    }

    /** Applies a remedy the moment it is used. */
    public static void takeMedicine(PlayerHealth health, Medicine remedy, Listener listener) {
        health.setMedicine(remedy, remedy.duration());
        switch (remedy) {
            case BANDAGE -> {
                health.setProtection(Math.max(health.protectionSeconds(), BANDAGE_PROTECTION));
                health.setBleeding(0);
                health.setFracture(health.fractureSeconds() - 30);
                if (health.stage(Disease.INFECTION) == 1) {
                    health.setSeverity(Disease.INFECTION, health.get(Disease.INFECTION).severity() - 10);
                    if (!health.has(Disease.INFECTION)) {
                        listener.recovered(Disease.INFECTION);
                    }
                }
            }
            case PLANTAIN_COMPRESS -> {
                health.setProtection(Math.max(health.protectionSeconds(), COMPRESS_PROTECTION));
                health.setBleeding(0);
                if (health.stage(Disease.INFECTION) == 1) {
                    health.setSeverity(Disease.INFECTION, health.get(Disease.INFECTION).severity() - 5);
                    if (!health.has(Disease.INFECTION)) {
                        listener.recovered(Disease.INFECTION);
                    }
                }
            }
            case ANTISEPTIC -> health.setProtection(Math.max(health.protectionSeconds(), ANTISEPTIC_PROTECTION));
            case HERBAL_TEA -> health.setImmunity(health.immunity() + 5);
            case HONEY_TEA -> {
                health.setImmunity(health.immunity() + 5);
                health.setChill(health.chill() * 0.6F);
            }
            case VITAMINS -> health.setImmunity(health.immunity() + 15);
            case FLU_VACCINE -> health.setResistance(Disease.FLU, VACCINE_PROTECTION);
            case ANTIBIOTICS -> health.setImmunity(health.immunity() - 10);
            default -> {
            }
        }
    }
}
