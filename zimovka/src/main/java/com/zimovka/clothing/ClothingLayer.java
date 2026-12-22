package com.zimovka.clothing;

import java.util.Locale;

/** The layers worn under the armor, from the skin outwards. */
public enum ClothingLayer {
    UNDERWEAR, CLOTHING;

    public String translationKey() {
        return "clothing.zimovka.layer." + name().toLowerCase(Locale.ROOT);
    }
}
