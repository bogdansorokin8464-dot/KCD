package com.zimovka.health;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** Words and colours for the Cold Sweat body temperature. */
public enum BodyState {
    FREEZING(0xFF66AAF0),
    COLD(0xFF9CCBF5),
    CHILLY(0xFFC8E0F5),
    NORMAL(0xFFA8E090),
    WARM(0xFFF2CC6A),
    HOT(0xFFF09A3C),
    OVERHEATED(0xFFF0524A);

    private final int color;

    BodyState(int color) {
        this.color = color;
    }

    public static BodyState of(float bodyTemp) {
        if (bodyTemp <= -75) {
            return FREEZING;
        }
        if (bodyTemp <= -40) {
            return COLD;
        }
        if (bodyTemp <= -15) {
            return CHILLY;
        }
        if (bodyTemp < 20) {
            return NORMAL;
        }
        if (bodyTemp < 45) {
            return WARM;
        }
        return bodyTemp < 75 ? HOT : OVERHEATED;
    }

    /** How far from normal: -3 freezing, 0 normal, 3 overheated. */
    public int level() {
        return ordinal() - NORMAL.ordinal();
    }

    public int color() {
        return color;
    }

    public MutableComponent text() {
        return Component.translatable("hud.zimovka.body." + name().toLowerCase(Locale.ROOT));
    }
}
