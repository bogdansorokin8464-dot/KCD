package com.zimovka.health;

import java.util.List;
import java.util.Locale;

/** A remedy: how long it works and how much severity it removes each second. */
public enum Medicine {
    BANDAGE(0),
    ANTISEPTIC(90),
    HERBAL_TEA(180),
    FEVER_PILLS(180),
    ANTIBIOTICS(240),
    ACTIVATED_CHARCOAL(60),
    FROSTBITE_SALVE(180);

    private final int duration;

    Medicine(int duration) {
        this.duration = duration;
    }

    /** Seconds the remedy keeps working after it is used. */
    public int duration() {
        return duration;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The remedies that work against a disease, the usual one first. */
    public static List<Medicine> remedies(Disease disease) {
        return switch (disease) {
            case COLD -> List.of(HERBAL_TEA);
            case FLU -> List.of(HERBAL_TEA, FEVER_PILLS);
            case PNEUMONIA -> List.of(ANTIBIOTICS);
            case FROSTBITE -> List.of(FROSTBITE_SALVE);
            case HEATSTROKE -> List.of(FEVER_PILLS);
            case POISONING -> List.of(ACTIVATED_CHARCOAL);
            case INFECTION -> List.of(ANTISEPTIC, ANTIBIOTICS);
        };
    }

    /** Severity removed from {@code disease} per second while the remedy works. */
    public float power(Disease disease, float severity) {
        return switch (this) {
            case HERBAL_TEA -> disease == Disease.COLD ? 0.15F : disease == Disease.FLU ? 0.08F : 0;
            case FEVER_PILLS -> disease == Disease.HEATSTROKE ? 0.2F : disease == Disease.FLU ? 0.06F : disease == Disease.COLD ? 0.03F : 0;
            case ANTIBIOTICS -> disease == Disease.PNEUMONIA || disease == Disease.INFECTION ? 0.3F : 0;
            case ACTIVATED_CHARCOAL -> disease == Disease.POISONING ? 1.0F : 0;
            case FROSTBITE_SALVE -> disease == Disease.FROSTBITE ? 0.35F : 0;
            // Antiseptic only helps while the wound has not festered too deep.
            case ANTISEPTIC -> disease == Disease.INFECTION ? (Disease.stage(severity) < 3 ? 0.6F : 0.05F) : 0;
            case BANDAGE -> 0;
        };
    }

    /** Whether using the remedy now would do anything; used to stop players from wasting it. */
    public boolean isUseful(PlayerHealth health) {
        return switch (this) {
            case BANDAGE, ANTISEPTIC, HERBAL_TEA -> true;
            case FEVER_PILLS -> health.has(Disease.FLU) || health.has(Disease.HEATSTROKE) || health.has(Disease.COLD)
                    || SymptomProfile.of(health).fever() > 0;
            case ANTIBIOTICS -> health.has(Disease.PNEUMONIA) || health.has(Disease.INFECTION);
            case ACTIVATED_CHARCOAL -> health.has(Disease.POISONING);
            case FROSTBITE_SALVE -> health.has(Disease.FROSTBITE);
        };
    }
}
