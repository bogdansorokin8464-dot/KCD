package com.zimovka.health;

/**
 * The combined effect of all diseases on a player.
 *
 * @param fever          added to the Cold Sweat body temperature
 * @param speed          multiplier of the movement speed
 * @param attackDamage   added to the attack damage (zero or negative)
 * @param attackSpeed    multiplier of the attack speed
 * @param maxHealth      added to the maximum health (zero or negative)
 * @param mining         multiplier of the block breaking speed
 * @param coldDampening  added to Cold Sweat cold dampening; negative means the body chills faster
 * @param heatDampening  added to Cold Sweat heat dampening; negative means the body heats faster
 * @param healing        multiplier of all healing
 * @param exhaustion     food exhaustion added each second
 * @param damageInterval seconds between hits of the disease itself, 0 for none
 * @param coughInterval  average seconds between coughs, 0 for none
 * @param sneezes        a cold sneezes, the lungs cough
 * @param nausea         chance each second of a bout of nausea
 */
public record SymptomProfile(float fever, float speed, float attackDamage, float attackSpeed, float maxHealth,
                             float mining, float coldDampening, float heatDampening, float healing, float exhaustion,
                             int damageInterval, int coughInterval, boolean sneezes, float nausea) {

    public static final SymptomProfile HEALTHY = new SymptomProfile(0, 1, 0, 1, 0, 1, 0, 0, 1, 0, 0, 0, false, 0);

    public static SymptomProfile of(PlayerHealth health) {
        if (health.cases().isEmpty() && health.aftermathSeconds() <= 0) {
            return HEALTHY;
        }
        float fever = 0;
        float speed = 1;
        float attackDamage = 0;
        float attackSpeed = 1;
        float maxHealth = 0;
        float mining = 1;
        float coldDampening = 0;
        float heatDampening = 0;
        float healing = 1;
        float exhaustion = 0;
        int damageInterval = 0;
        int cough = 0;
        boolean sneezes = false;
        float nausea = 0;

        for (var entry : health.cases().entrySet()) {
            if (entry.getValue().incubation() > 0) {
                // Nothing shows yet, except an occasional cough that can still pass it on.
                if (entry.getKey() == Disease.COLD || entry.getKey() == Disease.FLU) {
                    cough = shortest(cough, 90);
                }
                continue;
            }
            int n = entry.getValue().stage();
            switch (entry.getKey()) {
                case COLD -> {
                    cough = shortest(cough, pick(n, 60, 30, 18));
                    sneezes = true;
                    attackSpeed *= pick(n, 1F, 0.95F, 0.9F);
                    speed *= pick(n, 1F, 0.97F, 0.92F);
                    coldDampening -= pick(n, 0F, 0.1F, 0.2F);
                }
                case FLU -> {
                    fever = Math.max(fever, 10 * n);
                    cough = shortest(cough, pick(n, 45, 30, 20));
                    speed *= 1 - 0.05F * n;
                    attackDamage -= n - 1;
                    mining *= 1 - 0.1F * n;
                    coldDampening -= 0.1F;
                    exhaustion += 0.01F * n;
                }
                case PNEUMONIA -> {
                    fever = Math.max(fever, 5 + 5 * n);
                    cough = shortest(cough, pick(n, 30, 20, 12));
                    speed *= pick(n, 0.9F, 0.85F, 0.75F);
                    maxHealth = Math.min(maxHealth, pick(n, -2, -4, -8));
                    healing = Math.min(healing, pick(n, 0.75F, 0.5F, 0.25F));
                    coldDampening -= 0.1F * n;
                    damageInterval = shortest(damageInterval, pick(n, 0, 0, 8));
                }
                case FROSTBITE -> {
                    mining *= pick(n, 0.8F, 0.6F, 0.4F);
                    speed *= pick(n, 0.95F, 0.9F, 0.8F);
                    attackSpeed *= pick(n, 0.9F, 0.8F, 0.7F);
                    damageInterval = shortest(damageInterval, pick(n, 0, 0, 10));
                }
                case HEATSTROKE -> {
                    fever = Math.max(fever, 5 + 5 * n);
                    speed *= pick(n, 0.95F, 0.9F, 0.85F);
                    exhaustion += 0.02F * n;
                    heatDampening -= 0.1F * n;
                    nausea = Math.max(nausea, pick(n, 0F, 1 / 40F, 1 / 25F));
                }
                case POISONING -> {
                    exhaustion += pick(n, 0.04F, 0.08F, 0.15F);
                    attackDamage -= n - 1;
                    speed *= pick(n, 1F, 0.95F, 0.9F);
                    nausea = Math.max(nausea, pick(n, 1 / 90F, 1 / 40F, 1 / 25F));
                }
                case INFECTION -> {
                    fever = Math.max(fever, pick(n, 0, 10, 20));
                    attackDamage -= n - 1;
                    exhaustion += 0.01F * n;
                    healing = Math.min(healing, pick(n, 1F, 0.75F, 0.5F));
                    damageInterval = shortest(damageInterval, pick(n, 0, 0, 8));
                }
            }
        }
        if (health.isActive(Medicine.FEVER_PILLS)) {
            fever = 0;
        }
        if (health.isActive(Medicine.COUGH_DROPS)) {
            cough = 0;
        }
        if (health.isActive(Medicine.PAINKILLERS)) {
            // The illness is still there; it only stops getting in the way quite so much.
            speed = 1 - (1 - speed) * 0.4F;
            mining = 1 - (1 - mining) * 0.4F;
            attackSpeed = 1 - (1 - attackSpeed) * 0.4F;
        }
        if (health.aftermathSeconds() > 0) {
            cough = cough == 0 ? 45 : shortest(cough, 45);
        }
        return new SymptomProfile(fever, Math.max(speed, 0.5F), attackDamage, attackSpeed, maxHealth,
                Math.max(mining, 0.3F), coldDampening, heatDampening, healing, exhaustion,
                damageInterval, cough, sneezes, nausea);
    }

    private static int pick(int stage, int first, int second, int third) {
        return stage == 1 ? first : stage == 2 ? second : third;
    }

    private static float pick(int stage, float first, float second, float third) {
        return stage == 1 ? first : stage == 2 ? second : third;
    }

    /** The shorter of two intervals, where zero means "never". */
    private static int shortest(int current, int candidate) {
        if (candidate == 0) {
            return current;
        }
        return current == 0 ? candidate : Math.min(current, candidate);
    }
}
