package com.zimovka.health;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;
import java.util.Optional;

/**
 * Every illness of the mod. Severity goes from 0 (cured) to 100 and is split into three stages.
 * The order matches the icon sheet {@code textures/gui/hud/disease_icons.png}.
 */
public enum Disease {
    COLD(20),
    FLU(25),
    PNEUMONIA(30),
    FROSTBITE(30),
    HEATSTROKE(35),
    POISONING(40),
    INFECTION(20);

    public static final float MAX_SEVERITY = 100;

    private final float onset;

    Disease(float onset) {
        this.onset = onset;
    }

    /** Severity a player starts with when the disease is caught. */
    public float onset() {
        return onset;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "disease.zimovka." + id();
    }

    public MutableComponent displayName() {
        return Component.translatable(translationKey());
    }

    /** Stage 1 to 3. */
    public static int stage(float severity) {
        if (severity < 34) {
            return 1;
        }
        return severity < 67 ? 2 : 3;
    }

    public static Optional<Disease> byId(String id) {
        for (Disease disease : values()) {
            if (disease.id().equals(id)) {
                return Optional.of(disease);
            }
        }
        return Optional.empty();
    }
}
