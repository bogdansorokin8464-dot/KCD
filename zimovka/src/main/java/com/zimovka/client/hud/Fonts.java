package com.zimovka.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Locale;

/**
 * The condensed font of the interface. There is one font definition per GUI scale, so that a glyph
 * pixel lands on a screen pixel; see tools/make_fonts.py.
 */
public final class Fonts {
    public enum Face {
        /** Small labels and values. */
        HUD,
        /** Headings. */
        TITLE,
        /** The thoughts of the character. */
        VOICE
    }

    private static final int SCALES = 6;
    private static final Style[][] STYLES = new Style[Face.values().length][SCALES];

    static {
        for (Face face : Face.values()) {
            for (int scale = 1; scale <= SCALES; scale++) {
                ResourceLocation font = new ResourceLocation("zimovka", face.name().toLowerCase(Locale.ROOT) + "_" + scale);
                STYLES[face.ordinal()][scale - 1] = Style.EMPTY.withFont(font);
            }
        }
    }

    private Fonts() {
    }

    public static Style style(Face face) {
        int scale = Mth.clamp((int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()), 1, SCALES);
        return STYLES[face.ordinal()][scale - 1];
    }

    public static MutableComponent text(Face face, String text) {
        return Component.literal(text).setStyle(style(face));
    }

    public static MutableComponent hud(String text) {
        return text(Face.HUD, text);
    }

    /** A translation as a heading of the interface: upper case. */
    public static MutableComponent caps(Face face, Component component) {
        return text(face, component.getString().toUpperCase(Locale.ROOT));
    }

    public static MutableComponent caps(Face face, String key, Object... args) {
        return caps(face, Component.translatable(key, args));
    }
}
