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
    FROSTBITE_SALVE(180),
    COOLING_GEL(120),
    COUGH_DROPS(120),
    VITAMINS(600),
    PAINKILLERS(180),
    HONEY_TEA(180),
    PLANTAIN_COMPRESS(60),
    FLU_VACCINE(60);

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
            case COLD -> List.of(HERBAL_TEA, HONEY_TEA);
            case FLU -> List.of(HERBAL_TEA, FEVER_PILLS, COUGH_DROPS);
            case PNEUMONIA -> List.of(ANTIBIOTICS, COUGH_DROPS);
            case FROSTBITE -> List.of(FROSTBITE_SALVE);
            case HEATSTROKE -> List.of(COOLING_GEL, FEVER_PILLS);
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
            case COOLING_GEL -> disease == Disease.HEATSTROKE ? 0.45F : 0;
            case COUGH_DROPS -> disease == Disease.FLU ? 0.05F : disease == Disease.PNEUMONIA ? 0.04F : 0;
            case HONEY_TEA -> disease == Disease.COLD ? 0.2F : disease == Disease.FLU ? 0.05F : 0;
            case BANDAGE, VITAMINS, PAINKILLERS, PLANTAIN_COMPRESS, FLU_VACCINE -> 0;
        };
    }

    /** Whether using the remedy now would do anything; used to stop players from wasting it. */
    public boolean isUseful(PlayerHealth health) {
        return switch (this) {
            case BANDAGE, ANTISEPTIC, HERBAL_TEA, VITAMINS, PLANTAIN_COMPRESS -> true;
            case FEVER_PILLS -> health.has(Disease.FLU) || health.has(Disease.HEATSTROKE) || health.has(Disease.COLD)
                    || SymptomProfile.of(health).fever() > 0;
            case ANTIBIOTICS -> health.has(Disease.PNEUMONIA) || health.has(Disease.INFECTION);
            case ACTIVATED_CHARCOAL -> health.has(Disease.POISONING);
            case FROSTBITE_SALVE -> health.has(Disease.FROSTBITE);
            case COOLING_GEL -> health.has(Disease.HEATSTROKE);
            case COUGH_DROPS -> health.has(Disease.FLU) || health.has(Disease.PNEUMONIA) || health.has(Disease.COLD);
            case PAINKILLERS -> !health.cases().isEmpty();
            case HONEY_TEA -> health.has(Disease.COLD) || health.has(Disease.FLU) || health.chill() > 30;
            case FLU_VACCINE -> !health.has(Disease.FLU) && health.resistanceSeconds(Disease.FLU) < 1800;
        };
    }
}
