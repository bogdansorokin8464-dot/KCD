package com.zimovka.client.hud;

import com.zimovka.health.Disease;

/** The pixel icons of {@code textures/gui/icons.png}; the positions match tools/gen_assets.py. */
public enum Icon {
    SNEEZE(Size.LARGE, 0), VIRUS(Size.LARGE, 1), SICK_LUNGS(Size.LARGE, 2), FROSTBITE(Size.LARGE, 3),
    HEATSTROKE(Size.LARGE, 4), SKULL(Size.LARGE, 5), WOUND(Size.LARGE, 6), FLAME(Size.LARGE, 7),
    SNOWFLAKE(Size.LARGE, 8), DROPLET(Size.LARGE, 9), SUN(Size.LARGE, 10),

    THERMOMETER(Size.SMALL, 0), SMALL_DROPLET(Size.SMALL, 1), SHIELD(Size.SMALL, 2), SMALL_SNOWFLAKE(Size.SMALL, 3),
    SMALL_SUN(Size.SMALL, 4), SMALL_FLAME(Size.SMALL, 5), PILL(Size.SMALL, 6), CHECK(Size.SMALL, 7),
    CROSS(Size.SMALL, 8), BANDAGE(Size.SMALL, 9), SMALL_FROSTBITE(Size.SMALL, 10),

    UP(Size.ARROW, 0), DOWN(Size.ARROW, 1);

    public static final int SHEET_WIDTH = 128;
    public static final int SHEET_HEIGHT = 64;

    /** The rows of the sheet: width, height, icons in a row, and where the rows begin. */
    private enum Size {
        LARGE(16, 16, 8, 0), SMALL(9, 9, 14, 32), ARROW(7, 5, 18, 48);

        private final int width;
        private final int height;
        private final int columns;
        private final int top;

        Size(int width, int height, int columns, int top) {
            this.width = width;
            this.height = height;
            this.columns = columns;
            this.top = top;
        }
    }

    private final Size size;
    private final int index;

    Icon(Size size, int index) {
        this.size = size;
        this.index = index;
    }

    public int u() {
        return index % size.columns * size.width;
    }

    public int v() {
        return size.top + index / size.columns * size.height;
    }

    public int width() {
        return size.width;
    }

    public int height() {
        return size.height;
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
