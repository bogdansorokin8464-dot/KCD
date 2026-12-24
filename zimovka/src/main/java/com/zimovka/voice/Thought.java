package com.zimovka.voice;

import com.zimovka.health.Disease;

import java.util.Locale;

/**
 * What the character can say. Every thought has a few lines in the language files,
 * {@code voice.zimovka.<name>.<number from 1>}.
 */
public enum Thought {
    DROWNING(Tone.PAIN, 3),
    CRITICAL(Tone.PAIN, 4),
    HURT(Tone.PAIN, 4),
    FREEZING(Tone.COLD, 5),
    COLD(Tone.COLD, 4),
    CHILLY(Tone.COLD, 3),
    OVERHEATED(Tone.HEAT, 4),
    HOT(Tone.HEAT, 3),
    WET(Tone.COLD, 4),
    HUNGRY(Tone.WEAK, 3),
    STARVING(Tone.WEAK, 3),
    ILL_COLD(Tone.SICK, 3),
    ILL_FLU(Tone.HEAT, 3),
    ILL_PNEUMONIA(Tone.PAIN, 3),
    ILL_FROSTBITE(Tone.COLD, 3),
    ILL_HEATSTROKE(Tone.HEAT, 3),
    ILL_POISONING(Tone.SICK, 3),
    ILL_INFECTION(Tone.PAIN, 3),
    WORSE(Tone.SICK, 4),
    RECOVERED(Tone.RELIEF, 4),
    BLIZZARD(Tone.COLD, 3),
    SNOW_EYES(Tone.PAIN, 3),
    BLEEDING(Tone.PAIN, 3),
    BROKEN(Tone.PAIN, 3),
    AFTERMATH(Tone.SICK, 3),
    MEDICINE(Tone.CALM, 3),
    WARMED(Tone.RELIEF, 3),
    COOLED(Tone.RELIEF, 3),
    BY_FIRE(Tone.RELIEF, 3),
    RESTED(Tone.RELIEF, 3);

    private final Tone tone;
    private final int lines;

    Thought(Tone tone, int lines) {
        this.tone = tone;
        this.lines = lines;
    }

    public Tone tone() {
        return tone;
    }

    public int lines() {
        return lines;
    }

    /** The translation key of a line, {@code index} from 0. */
    public String key(int index) {
        return "voice.zimovka." + name().toLowerCase(Locale.ROOT) + "." + (index + 1);
    }

    /** Urgent thoughts interrupt whatever is being said. */
    public boolean urgent() {
        return this == DROWNING || this == CRITICAL || this == FREEZING || this == OVERHEATED || this == BLIZZARD
                || this == BLEEDING || name().startsWith("ILL_");
    }

    /** What is said when a disease is caught. */
    public static Thought onset(Disease disease) {
        return switch (disease) {
            case COLD -> ILL_COLD;
            case FLU -> ILL_FLU;
            case PNEUMONIA -> ILL_PNEUMONIA;
            case FROSTBITE -> ILL_FROSTBITE;
            case HEATSTROKE -> ILL_HEATSTROKE;
            case POISONING -> ILL_POISONING;
            case INFECTION -> ILL_INFECTION;
        };
    }
}
