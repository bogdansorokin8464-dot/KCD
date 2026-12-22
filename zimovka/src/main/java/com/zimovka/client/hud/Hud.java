package com.zimovka.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zimovka.ZimovkaMod;
import com.zimovka.health.BodyState;
import com.zimovka.health.Surroundings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The HUD and screens are put together from the pieces of the vanilla interface; these draw them. */
public final class Hud {
    public static final ResourceLocation ICONS = new ResourceLocation(ZimovkaMod.MOD_ID, "textures/gui/icons.png");
    public static final ResourceLocation VIGNETTE = new ResourceLocation(ZimovkaMod.MOD_ID, "textures/gui/hud/vignette.png");
    public static final ResourceLocation FROST = new ResourceLocation(ZimovkaMod.MOD_ID, "textures/gui/hud/frost.png");
    private static final ResourceLocation PANEL = new ResourceLocation("textures/gui/demo_background.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    private static final ResourceLocation VANILLA_ICONS = new ResourceLocation("textures/gui/icons.png");
    private static final ResourceLocation INVENTORY = AbstractContainerScreen.INVENTORY_LOCATION;

    /** Colors of text on the light panels, dark enough to read without shadows. */
    public static final int TEXT = 0x404040;
    public static final int FAINT = 0x6A6A6A;
    public static final int COLD = 0x1D4FB0;
    public static final int HOT = 0xA34A00;
    public static final int BAD = 0xAA0000;
    public static final int WARN = 0x8A6100;
    public static final int GOOD = 0x1E6E1E;
    /** Colors on the dark boxes of effects and in the bars. */
    public static final int WHITE = 0xFFFFFF;
    public static final int GRAY = 0xAAAAAA;
    public static final int YELLOW = 0xFFFF55;
    public static final int RED = 0xFF5555;
    public static final int GREEN = 0x55FF55;
    public static final int WATER = 0x4A8CFF;

    private Hud() {
    }

    /** The light gray window of vanilla screens. */
    public static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.blitNineSliced(PANEL, x, y, width, height, 4, 248, 166, 0, 0);
    }

    /** The frame of an inventory slot around an item drawn at x, y. */
    public static void slot(GuiGraphics graphics, int x, int y) {
        graphics.blit(INVENTORY, x - 1, y - 1, 7, 83, 18, 18);
    }

    /** A square like a slot, of any size. */
    public static void well(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.blitNineSliced(INVENTORY, x, y, width, height, 1, 18, 18, 7, 83);
    }

    /** The black box in which the inventory shows the player. */
    public static void doll(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.blitNineSliced(INVENTORY, x, y, width, height, 1, 51, 72, 25, 7);
    }

    /** The dark box of a status effect in the inventory. */
    public static void effectBox(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.blitNineSliced(INVENTORY, x, y, width, height, 4, 120, 32, 0, 166);
    }

    /** The 24x24 frame of a status effect on the screen; the ambient one has a blue edge. */
    public static void effectFrame(GuiGraphics graphics, int x, int y, boolean ambient) {
        graphics.blit(INVENTORY, x, y, ambient ? 165 : 141, 166, 24, 24);
    }

    /** The white frame around the chosen slot of the hotbar. */
    public static void selection(GuiGraphics graphics, int x, int y) {
        graphics.blit(WIDGETS, x, y, 0, 22, 24, 24);
    }

    /** A groove across a panel. */
    public static void separator(GuiGraphics graphics, int x, int y, int width) {
        graphics.fill(x, y, x + width, y + 1, 0xFF555555);
        graphics.fill(x, y + 1, x + width, y + 2, 0xFFFFFFFF);
    }

    /** The bar under worn items: black, two pixels high, the filled part in the color. */
    public static void bar(GuiGraphics graphics, int x, int y, int width, float fraction, int color) {
        graphics.fill(x, y, x + width, y + 2, 0xFF000000);
        int filled = Math.round(width * Mth.clamp(fraction, 0, 1));
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + 1, 0xFF000000 | color);
        }
    }

    /** The experience bar, of any width: its two ends put together. */
    public static void experienceBar(GuiGraphics graphics, int x, int y, int width, float fraction) {
        barEnds(graphics, x, y, width, 64);
        int filled = Math.round(width * Mth.clamp(fraction, 0, 1));
        if (filled > 0) {
            graphics.enableScissor(x, y, x + filled, y + 5);
            barEnds(graphics, x, y, width, 69);
            graphics.disableScissor();
        }
    }

    private static void barEnds(GuiGraphics graphics, int x, int y, int width, int v) {
        int left = width / 2;
        graphics.blit(VANILLA_ICONS, x, y, 0, v, left, 5);
        graphics.blit(VANILLA_ICONS, x + left, y, 182 - (width - left), v, width - left, 5);
    }

    public static void icon(GuiGraphics graphics, Icon icon, int x, int y) {
        RenderSystem.enableBlend();
        graphics.blit(ICONS, x, y, icon.u(), icon.v(), icon.width(), icon.height(), Icon.SHEET_WIDTH, Icon.SHEET_HEIGHT);
    }

    /** A small arrow: red and up while getting worse, green and down while healing; nothing when steady. */
    public static void trend(GuiGraphics graphics, int x, int y, float trend) {
        if (trend > 0.001F) {
            icon(graphics, Icon.UP, x, y);
        } else if (trend < -0.001F) {
            icon(graphics, Icon.DOWN, x, y);
        }
    }

    /** Text of a screen: no shadow, as on vanilla panels. */
    public static void text(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(Minecraft.getInstance().font, text, x, y, color, false);
    }

    public static void text(GuiGraphics graphics, String text, int x, int y, int color) {
        graphics.drawString(Minecraft.getInstance().font, text, x, y, color, false);
    }

    /** Text ending at x. */
    public static void right(GuiGraphics graphics, String text, int x, int y, int color) {
        text(graphics, text, x - width(text), y, color);
    }

    public static int width(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    /** The text, or its beginning and an ellipsis, within the width. */
    public static String fitted(String text, int width) {
        Font font = Minecraft.getInstance().font;
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, width - font.width("…")).stripTrailing() + "…";
    }

    /** A vanilla tooltip, with long lines wrapped. */
    public static void tooltip(GuiGraphics graphics, List<Component> text, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component line : text) {
            lines.addAll(font.split(line, 180));
        }
        graphics.renderTooltip(font, lines, mouseX, mouseY);
    }

    /** The colors of the three stages of a disease. */
    public static int stageColor(int stage) {
        return stage == 1 ? YELLOW : stage == 2 ? 0xFFAA00 : RED;
    }

    /** The color of the body temperature in words, on a light panel. */
    public static int bodyColor(BodyState state) {
        return switch (state) {
            case FREEZING, COLD, CHILLY -> COLD;
            case NORMAL -> TEXT;
            case WARM -> WARN;
            case HOT -> HOT;
            case OVERHEATED -> BAD;
        };
    }

    public static int surroundingsColor(Surroundings surroundings) {
        return switch (surroundings) {
            case FREEZING, CHILLY -> COLD;
            case COMFORT -> TEXT;
            case HOT, SCORCHING -> HOT;
        };
    }

    /** Stage as a Roman numeral. */
    public static String roman(int stage) {
        return "I".repeat(Mth.clamp(stage, 1, 3));
    }

    public static String clock(int seconds) {
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
