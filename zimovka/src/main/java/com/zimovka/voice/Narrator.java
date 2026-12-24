package com.zimovka.voice;

import com.zimovka.health.BodyState;
import com.zimovka.health.Disease;
import net.minecraft.util.RandomSource;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Decides what the character thinks about their condition. Knows nothing about the screen. */
public final class Narrator {
    /** Diseases from the most worrying to the least. */
    private static final Disease[] BY_WORRY = {Disease.PNEUMONIA, Disease.INFECTION, Disease.FROSTBITE,
            Disease.HEATSTROKE, Disease.FLU, Disease.POISONING, Disease.COLD};

    private Narrator() {
    }

    /** A thought about what has just changed, the most urgent one, or null if nothing worth a word did. */
    @Nullable
    public static Thought onChange(Condition before, Condition now) {
        if (now.drowning() && !before.drowning()) {
            return Thought.DROWNING;
        }
        if (now.health() <= 0.25F && before.health() > 0.25F) {
            return Thought.CRITICAL;
        }
        int was = BodyState.of(before.body()).level();
        int is = BodyState.of(now.body()).level();
        if (is <= -3 && was > -3) {
            return Thought.FREEZING;
        }
        if (is >= 3 && was < 3) {
            return Thought.OVERHEATED;
        }
        for (Disease disease : BY_WORRY) {
            if (now.stage(disease) > 0 && before.stage(disease) == 0) {
                return Thought.onset(disease);
            }
        }
        for (Disease disease : BY_WORRY) {
            if (before.stage(disease) > 0 && now.stage(disease) > before.stage(disease)) {
                return Thought.WORSE;
            }
        }
        if (before.health() - now.health() >= 0.2F && now.health() <= 0.6F) {
            return Thought.HURT;
        }
        if (is == -2 && was > -2) {
            return Thought.COLD;
        }
        if (is == 2 && was < 2) {
            return Thought.HOT;
        }
        for (Disease disease : BY_WORRY) {
            if (before.stage(disease) > 0 && now.stage(disease) == 0) {
                return Thought.RECOVERED;
            }
        }
        if (now.blizzard() && !before.blizzard()) {
            return Thought.BLIZZARD;
        }
        if (now.bleeding() && !before.bleeding()) {
            return Thought.BLEEDING;
        }
        if (now.broken() && !before.broken()) {
            return Thought.BROKEN;
        }
        if (now.food() <= 6 && before.food() > 6) {
            return Thought.STARVING;
        }
        if (now.food() <= 12 && before.food() > 12) {
            return Thought.HUNGRY;
        }
        if (now.wetness() >= 0.5F && before.wetness() < 0.5F) {
            return Thought.WET;
        }
        if (is == -1 && was >= 0) {
            return Thought.CHILLY;
        }
        if (now.medicated() && !before.medicated()) {
            return Thought.MEDICINE;
        }
        if (is >= 0 && was < 0) {
            return Thought.WARMED;
        }
        if (is < 2 && was >= 2) {
            return Thought.COOLED;
        }
        if (now.nearHeat() && !before.nearHeat() && (is < 0 || now.wetness() >= 0.25F)) {
            return Thought.BY_FIRE;
        }
        return now.rested() && !before.rested() ? Thought.RESTED : null;
    }

    /** What weighs on the character right now, to be said from time to time; null when all is well. */
    @Nullable
    public static Thought dwellingOn(Condition now, RandomSource random) {
        List<Thought> worries = worries(now);
        if (worries.isEmpty()) {
            return null;
        }
        // Mostly the worst trouble, sometimes another one.
        return random.nextFloat() < 0.65F ? worries.get(0) : worries.get(random.nextInt(worries.size()));
    }

    /** Everything that bothers the character, the most urgent first. */
    static List<Thought> worries(Condition now) {
        List<Thought> worries = new ArrayList<>();
        int body = BodyState.of(now.body()).level();
        add(worries, now.drowning(), Thought.DROWNING);
        add(worries, now.blizzard(), Thought.BLIZZARD);
        add(worries, now.bleeding(), Thought.BLEEDING);
        add(worries, now.broken(), Thought.BROKEN);
        add(worries, now.aftermath() && !illnessActive(now), Thought.AFTERMATH);
        add(worries, now.health() <= 0.25F, Thought.CRITICAL);
        add(worries, body <= -3, Thought.FREEZING);
        add(worries, body >= 3, Thought.OVERHEATED);
        for (Disease disease : BY_WORRY) {
            add(worries, now.stage(disease) >= 2, Thought.onset(disease));
        }
        add(worries, body == -2, Thought.COLD);
        add(worries, body == 2, Thought.HOT);
        add(worries, now.food() <= 6, Thought.STARVING);
        add(worries, now.health() > 0.25F && now.health() <= 0.5F, Thought.HURT);
        add(worries, now.wetness() >= 0.5F, Thought.WET);
        for (Disease disease : BY_WORRY) {
            add(worries, now.stage(disease) == 1, Thought.onset(disease));
        }
        add(worries, body == -1, Thought.CHILLY);
        add(worries, now.food() > 6 && now.food() <= 12, Thought.HUNGRY);
        add(worries, now.nearHeat() && (body < 0 || now.wetness() >= 0.25F), Thought.BY_FIRE);
        return worries;
    }

    private static boolean illnessActive(Condition now) {
        for (Disease disease : Disease.values()) {
            if (now.stage(disease) > 0) {
                return true;
            }
        }
        return false;
    }

    private static void add(List<Thought> worries, boolean bothers, Thought thought) {
        if (bothers) {
            worries.add(thought);
        }
    }
}
