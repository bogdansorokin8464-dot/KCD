package com.zimovka.client.hud;

import com.zimovka.health.Disease;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Textures and drawing helpers shared by the HUD and the journal. */
public final class Hud {
    public static final ResourceLocation HOTBAR = texture("hotbar");
    public static final ResourceLocation SELECTION = texture("hotbar_selection");
    public static final ResourceLocation OFFHAND_LEFT = texture("offhand_left");
    public static final ResourceLocation OFFHAND_RIGHT = texture("offhand_right");
    public static final ResourceLocation BAR_FRAME = texture("bar_frame");
    public static final ResourceLocation BAR_FROST = texture("bar_frost");
    public static final ResourceLocation ICONS = texture("icons");
    public static final ResourceLocation DISEASE_ICONS = texture("disease_icons");
    public static final ResourceLocation PATCH = texture("patch");
    public static final ResourceLocation THERMOMETER = texture("thermometer");
    public static final ResourceLocation VIGNETTE = texture("vignette");
    public static final ResourceLocation FROST = texture("frost");

    /** Cells of the 9x9 icon sheet. */
    public static final int ICON_HEART = 0;
    public static final int ICON_HEART_FROZEN = 1;
    public static final int ICON_HEART_POISONED = 2;
    public static final int ICON_HEART_WITHERED = 3;
    public static final int ICON_FOOD = 4;
    public static final int ICON_FOOD_HUNGER = 5;
    public static final int ICON_ARMOR = 6;
    public static final int ICON_AIR = 7;
    public static final int ICON_IMMUNITY = 8;
    public static final int ICON_SNOWFLAKE = 10;
    public static final int ICON_SUN = 11;
    public static final int ICON_CAMPFIRE = 12;
    public static final int ICON_PILL = 13;
    public static final int ICON_MOUNT = 14;
    public static final int ICON_WARNING = 15;

    private Hud() {
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("zimovka", "textures/gui/hud/" + name + ".png");
    }

    /** Draws a whole texture of the given size. */
    public static void image(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {
        graphics.blit(texture, x, y, 0, 0, width, height, width, height);
    }

    public static void icon(GuiGraphics graphics, int index, int x, int y) {
        graphics.blit(ICONS, x, y, index * 9, 0, 9, 9, 144, 9);
    }

    public static void diseaseIcon(GuiGraphics graphics, Disease disease, int x, int y) {
        graphics.blit(DISEASE_ICONS, x, y, disease.ordinal() * 16, 0, 16, 16, 16 * Disease.values().length, 16);
    }

    /** A thin bar on a dark background. */
    public static void meter(GuiGraphics graphics, int x, int y, int width, int height, float fraction, int color) {
        graphics.fill(x, y, x + width, y + height, 0xFF120D0A);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF2B2119);
        int filled = Math.round((width - 2) * Math.max(0, Math.min(1, fraction)));
        if (filled > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, color);
        }
    }

    /** A translucent piece of leather with a stitched edge. */
    public static void plate(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x + 1, y, x + width - 1, y + height, 0xE6120D0A);
        graphics.fill(x, y + 1, x + width, y + height - 1, 0xE6120D0A);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xD0342318);
        graphics.fill(x + 3, y + 3, x + width - 3, y + height - 3, 0xC0221A14);
        for (int i = x + 4; i < x + width - 5; i += 5) {
            graphics.fill(i, y + 2, i + 2, y + 3, 0x90C6AC80);
            graphics.fill(i, y + height - 3, i + 2, y + height - 2, 0x90C6AC80);
        }
    }

    /** Severity colours of the three stages. */
    public static int stageColor(int stage) {
        return stage == 1 ? 0xFFE8C048 : stage == 2 ? 0xFFE88C30 : 0xFFD83A30;
    }

    /** A small arrow: red and up while getting worse, green and down while healing. */
    public static void trend(GuiGraphics graphics, int x, int y, float trend) {
        if (trend > 0.001F) {
            graphics.fill(x + 2, y, x + 3, y + 1, 0xFFE8604C);
            graphics.fill(x + 1, y + 1, x + 4, y + 2, 0xFFE8604C);
            graphics.fill(x, y + 2, x + 5, y + 3, 0xFFE8604C);
        } else if (trend < -0.001F) {
            graphics.fill(x, y, x + 5, y + 1, 0xFF8CD070);
            graphics.fill(x + 1, y + 1, x + 4, y + 2, 0xFF8CD070);
            graphics.fill(x + 2, y + 2, x + 3, y + 3, 0xFF8CD070);
        } else {
            graphics.fill(x, y + 1, x + 5, y + 2, 0xFFB0B0B0);
        }
    }

    public static void centered(GuiGraphics graphics, Font font, String text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, true);
    }
}
