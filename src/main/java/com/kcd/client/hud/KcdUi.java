package com.kcd.client.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * Shared drawing helpers for the mod's dark-and-gold interface: plates, bars and pixel icons.
 */
public final class KcdUi {
    public static final int PLATE = 0xE0121212;
    public static final int GOLD = 0xFFB08D57;
    public static final int GOLD_LIGHT = 0xFFE6C27A;
    public static final int GOLD_DARK = 0xFF6B5630;
    public static final int OUTLINE = 0xFF000000;
    public static final int TRACK = 0xFF1A1A1A;
    public static final int SLOT = 0xFF1C1C1C;
    public static final int SLOT_BORDER = 0xFF343434;
    public static final int SLOT_SELECTED = 0xFF3A2F1E;
    public static final int TEXT = 0xFFE0E0E0;
    public static final int TEXT_BRIGHT = 0xFFFFFFFF;

    /** Three tones of one bar colour: the body, the lit top edge and the shaded bottom edge. */
    public record BarColors(int base, int light, int dark) {}

    public static final BarColors HEALTH = new BarColors(0xFFC62828, 0xFFE04A4A, 0xFF8E1B1B);
    public static final BarColors STAMINA = new BarColors(0xFFD4B02A, 0xFFF0D460, 0xFF9A7B12);
    public static final BarColors NOURISHMENT = new BarColors(0xFFE67E22, 0xFFF5A04A, 0xFFA85A10);
    public static final BarColors ENERGY = new BarColors(0xFF3D8BD9, 0xFF6FB1F0, 0xFF2463A6);

    /** 9x9 pixel icons. '#' is the body, '+' the highlight, '.' is empty. */
    public static final String[] ICON_HEALTH = {
            ".........",
            "..##.##..",
            ".+######.",
            ".+######.",
            ".#######.",
            "..#####..",
            "...###...",
            "....#....",
            "........."
    };
    public static final String[] ICON_STAMINA = {
            ".....#...",
            "....##...",
            "...###...",
            "..####...",
            "....###..",
            "...###...",
            "..###....",
            ".##......",
            ".#......."
    };
    public static final String[] ICON_NOURISHMENT = {
            ".........",
            "....###..",
            "...#####.",
            "..######.",
            "..######.",
            "..#####..",
            "...###...",
            "..#.#....",
            ".#...#..."
    };
    public static final String[] ICON_ENERGY = {
            "....###..",
            "..####...",
            ".###.....",
            ".###.....",
            ".###.....",
            ".####....",
            "..#####..",
            "....###..",
            "........."
    };

    private KcdUi() {}

    /** A dark plate with a one-pixel gold frame. */
    public static void drawPlate(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PLATE);
        graphics.fill(x, y, x + width, y + 1, GOLD);
        graphics.fill(x, y + height - 1, x + width, y + height, GOLD);
        graphics.fill(x, y, x + 1, y + height, GOLD);
        graphics.fill(x + width - 1, y, x + width, y + height, GOLD);
    }

    /** A framed bar with a lit top edge, a shaded bottom edge and quarter marks. */
    public static void drawBar(GuiGraphics graphics, int x, int y, int width, int height, float fraction,
                               BarColors colors) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, OUTLINE);
        graphics.fill(x, y, x + width, y + height, TRACK);

        int filled = Mth.clamp(Math.round(width * Mth.clamp(fraction, 0.0F, 1.0F)), 0, width);
        if (filled <= 0) {
            return;
        }
        int band = height >= 6 ? 2 : 1;
        graphics.fill(x, y, x + filled, y + height, colors.base());
        graphics.fill(x, y, x + filled, y + band, colors.light());
        graphics.fill(x, y + height - band, x + filled, y + height, colors.dark());
        for (int i = 1; i < 4; i++) {
            int mark = x + (width * i) / 4;
            if (mark < x + filled) {
                graphics.fill(mark, y, mark + 1, y + height, 0x46000000);
            }
        }
    }

    public static void drawIcon(GuiGraphics graphics, int x, int y, String[] pattern, int color, int accent) {
        for (int row = 0; row < pattern.length; row++) {
            String line = pattern[row];
            for (int col = 0; col < line.length(); col++) {
                char pixel = line.charAt(col);
                if (pixel == '#') {
                    graphics.fill(x + col, y + row, x + col + 1, y + row + 1, color);
                } else if (pixel == '+') {
                    graphics.fill(x + col, y + row, x + col + 1, y + row + 1, accent);
                }
            }
        }
    }
}
