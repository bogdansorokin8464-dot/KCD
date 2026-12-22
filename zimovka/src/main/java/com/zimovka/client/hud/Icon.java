package com.zimovka.client.hud;

import com.zimovka.health.Disease;

/** The white silhouettes of {@code textures/gui/hud/icons.png}; the order matches tools/gen_assets.py. */
public enum Icon {
    HEART, THERMOMETER, DROPLET, FOOD, SHIELD, ARMOR, LUNGS, HORSESHOE,
    SNOWFLAKE, SUN, FLAME, PILL, CHECK, CHEVRON_UP, CHEVRON_DOWN, SNEEZE,
    VIRUS, SICK_LUNGS, FROSTBITE, HEATSTROKE, SKULL, WOUND, HELMET, LEGGINGS,
    BOOTS, OFFHAND;

    public static final int COLUMNS = 8;
    public static final int CELL = 48;

    public int u() {
        return ordinal() % COLUMNS * CELL;
    }

    public int v() {
        return ordinal() / COLUMNS * CELL;
    }

    public static Icon of(Disease disease) {
        return switch (disease) {
            case COLD -> SNEEZE;
            case FLU -> VIRUS;
            case PNEUMONIA -> SICK_LUNGS;
            case FROSTBITE -> FROSTBITE;
            case HEATSTROKE -> HEATSTROKE;
            case POISONING -> SKULL;
            case INFECTION -> WOUND;
        };
    }
}
