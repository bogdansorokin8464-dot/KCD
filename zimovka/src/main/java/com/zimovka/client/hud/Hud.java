package com.zimovka.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Textures, colours and drawing helpers shared by the HUD, the inventory and the journal. */
public final class Hud {
    public static final ResourceLocation HOTBAR = texture("hotbar");
    public static final ResourceLocation SELECTION = texture("hotbar_selection");
    public static final ResourceLocation OFFHAND = texture("offhand");
    public static final ResourceLocation ICONS = texture("icons");
    public static final ResourceLocation RING = texture("ring");
    public static final ResourceLocation DISC = texture("disc");
    public static final ResourceLocation TILE = texture("tile");
    public static final ResourceLocation SMUDGE = texture("smudge");
    public static final ResourceLocation PANEL = texture("panel");
    public static final ResourceLocation INVENTORY = texture("inventory");
    public static final ResourceLocation DISASSEMBLY = texture("disassembly");
    public static final ResourceLocation CLOTHING = texture("clothing");
    public static final ResourceLocation VIGNETTE = texture("vignette");
    public static final ResourceLocation FROST = texture("frost");

    /** Off-white, the colour of text and icons. */
    public static final int WHITE = 0xFFF0EDE6;
    public static final int GRAY = 0xFF9C9A93;
    public static final int RED = 0xFFE0524F;
    public static final int YELLOW = 0xFFE6C15A;
    public static final int GOOD = 0xFF86CFB4;
    public static final int COLD = 0xFF9FD0F2;
    public static final int HOT = 0xFFF0A556;
    public static final int GOLD = 0xFFE9C46A;
    public static final int TOOLTIP_BACKGROUND = 0xF0101113;
    public static final int TOOLTIP_BORDER_TOP = 0xFF6A6B70;
    public static final int TOOLTIP_BORDER_BOTTOM = 0xFF34353A;

    private Hud() {
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("zimovka", "textures/gui/hud/" + name + ".png");
    }

    /** Draws a whole texture stretched to the given size. */
    public static void image(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, 0, 0, width, height, width, height);
    }

    /** A whole texture, tinted; any position and size. */
    public static void image(GuiGraphics graphics, ResourceLocation texture, float x, float y, float width, float height,
                             int color) {
        if (color >>> 24 == 0) {
            return;
        }
        tint(graphics, color);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(width / 64, height / 64, 1);
        RenderSystem.enableBlend();
        graphics.blit(texture, 0, 0, 0, 0, 64, 64, 64, 64);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }

    /** An icon of the given size, its top left corner at x, y. */
    public static void icon(GuiGraphics graphics, Icon icon, float x, float y, float size, int color) {
        if (color >>> 24 == 0) {
            return;
        }
        tint(graphics, color);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(size / 16, size / 16, 1);
        RenderSystem.enableBlend();
        graphics.blit(ICONS, 0, 0, 16, 16, icon.u(), icon.v(), Icon.CELL, Icon.CELL, Icon.COLUMNS * Icon.CELL, 4 * Icon.CELL);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }

    private static void tint(GuiGraphics graphics, int color) {
        graphics.setColor(FastColor.ARGB32.red(color) / 255F, FastColor.ARGB32.green(color) / 255F,
                FastColor.ARGB32.blue(color) / 255F, FastColor.ARGB32.alpha(color) / 255F);
    }

    /**
     * The part of a ring or disc texture from twelve o'clock clockwise, {@code fraction} of the way round,
     * centred on x, y.
     */
    public static void arc(GuiGraphics graphics, ResourceLocation texture, float x, float y, float diameter,
                           float fraction, int color) {
        if (fraction <= 0 || color >>> 24 == 0) {
            return;
        }
        fraction = Math.min(1, fraction);
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, texture);
        Matrix4f matrix = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR_TEX);
        vertex(buffer, matrix, x, y, 0.5F, 0.5F, color);
        float radius = diameter * 0.502F;
        int steps = Math.max(2, Math.round(64 * fraction));
        for (int i = 0; i <= steps; i++) {
            float angle = Mth.TWO_PI * fraction * i / steps;
            float dx = Mth.sin(angle) * radius;
            float dy = -Mth.cos(angle) * radius;
            vertex(buffer, matrix, x + dx, y + dy, 0.5F + dx / diameter, 0.5F + dy / diameter, color);
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.enableCull();
    }

    private static void vertex(BufferBuilder buffer, Matrix4f matrix, float x, float y, float u, float v, int color) {
        buffer.vertex(matrix, x, y, 0)
                .color(FastColor.ARGB32.red(color), FastColor.ARGB32.green(color), FastColor.ARGB32.blue(color),
                        FastColor.ARGB32.alpha(color))
                .uv(u, v)
                .endVertex();
    }

    /** A disc of the given diameter centred on x, y. */
    public static void disc(GuiGraphics graphics, float x, float y, float diameter, int color) {
        image(graphics, DISC, x - diameter / 2, y - diameter / 2, diameter, diameter, color);
    }

    /** Darkness behind white drawings, so they stay readable against snow. */
    public static void smudge(GuiGraphics graphics, float x, float y, float width, float height, float alpha) {
        image(graphics, SMUDGE, x - width / 2, y - height / 2, width, height, alpha(0xFFFFFFFF, alpha));
    }

    /**
     * A round meter in the manner of survival games: a dark disc, a faint track and a bright arc with an
     * icon in the middle.
     */
    public static void meter(GuiGraphics graphics, float x, float y, float size, float fraction, int ring, Icon icon,
                             float iconSize, int iconColor) {
        smudge(graphics, x, y, size * 1.7F, size * 1.7F, 0.6F);
        disc(graphics, x, y, size, 0xA8101113);
        arc(graphics, RING, x, y, size, 1, 0x38F0EDE6);
        arc(graphics, RING, x, y, size, Mth.clamp(fraction, 0, 1), ring);
        Hud.icon(graphics, icon, x - iconSize / 2, y - iconSize / 2, iconSize, iconColor);
    }

    /** A thin bar with a faint track. */
    public static void bar(GuiGraphics graphics, int x, int y, int width, int height, float fraction, int color) {
        graphics.fill(x, y, x + width, y + height, 0x50F0EDE6);
        int filled = Math.round(width * Mth.clamp(fraction, 0, 1));
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + height, color);
        }
    }

    public static float width(Component text) {
        return Minecraft.getInstance().font.getSplitter().stringWidth(text);
    }

    /** Text at any position, in the font its style names. */
    public static void text(GuiGraphics graphics, Component text, float x, float y, int color, boolean shadow) {
        // The font renderer draws almost transparent colours opaque.
        if (color >>> 24 < 8) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.drawString(Minecraft.getInstance().font, text, 0, 0, color, shadow);
        graphics.pose().popPose();
    }

    public static void centered(GuiGraphics graphics, Component text, float x, float y, int color, boolean shadow) {
        text(graphics, text, x - width(text) / 2, y, color, shadow);
    }

    public static void right(GuiGraphics graphics, Component text, float x, float y, int color, boolean shadow) {
        text(graphics, text, x - width(text), y, color, shadow);
    }

    /** A tooltip without the vanilla shadow, which doubles the thin letters. */
    public static void tooltip(GuiGraphics graphics, List<Component> text, int mouseX, int mouseY, int screenWidth,
                               int screenHeight) {
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component line : text) {
            lines.addAll(font.split(line, 180));
        }
        int width = 0;
        for (FormattedCharSequence line : lines) {
            width = Math.max(width, font.width(line));
        }
        int height = lines.size() * 11;
        int x = mouseX + 12 + width + 4 > screenWidth ? Math.max(4, mouseX - 12 - width) : mouseX + 12;
        int y = Math.max(4, Math.min(mouseY - 12, screenHeight - height - 4));
        TooltipRenderUtil.renderTooltipBackground(graphics, x, y, width, height, 400, TOOLTIP_BACKGROUND,
                TOOLTIP_BACKGROUND, TOOLTIP_BORDER_TOP, TOOLTIP_BORDER_BOTTOM);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x, y + i * 11, WHITE, false);
        }
        graphics.pose().popPose();
    }

    /** The size of one screen pixel in GUI units. */
    public static float pixel() {
        return (float) (1 / Minecraft.getInstance().getWindow().getGuiScale());
    }

    /** The nearest screen pixel, where the glyphs of the fonts stay sharp. */
    public static float snap(float value) {
        float pixel = pixel();
        return Math.round(value / pixel) * pixel;
    }

    /**
     * Text over the world, with a shadow one screen pixel away: the vanilla shadow, a whole GUI pixel
     * away, looks like a second copy of the thin letters.
     */
    public static void shadowed(GuiGraphics graphics, Component text, float x, float y, int color) {
        float pixel = pixel();
        text(graphics, text, x + pixel, y + pixel, alpha(0xD0000000, (color >>> 24) / 255F), false);
        text(graphics, text, x, y, color, false);
    }

    /** The colour with its alpha scaled by {@code alpha}. */
    public static int alpha(int color, float alpha) {
        int value = Math.round((color >>> 24) * Mth.clamp(alpha, 0, 1));
        return value << 24 | color & 0xFFFFFF;
    }

    /** The colours of the three stages of a disease. */
    public static int stageColor(int stage) {
        return stage == 1 ? 0xFFE0A84E : stage == 2 ? 0xFFDE6A3A : 0xFFD8403E;
    }

    /** A small chevron: red and up while getting worse, teal and down while healing; nothing when steady. */
    public static void trend(GuiGraphics graphics, float x, float y, float size, float trend) {
        if (trend > 0.001F) {
            icon(graphics, Icon.CHEVRON_UP, x, y, size, RED);
        } else if (trend < -0.001F) {
            icon(graphics, Icon.CHEVRON_DOWN, x, y, size, GOOD);
        }
    }

    /** A rounded square for an affliction, coloured by its stage, with its white icon and stage. */
    public static void tile(GuiGraphics graphics, Icon icon, int stage, float x, float y, float size) {
        image(graphics, TILE, x, y, size, size, stageColor(stage));
        float inner = size * 0.68F;
        Hud.icon(graphics, icon, x + (size - inner) / 2, y + (size - inner) / 2, inner, WHITE);
    }

    /** Stage as a Roman numeral. */
    public static String roman(int stage) {
        return "I".repeat(Mth.clamp(stage, 1, 3));
    }

    public static String clock(int seconds) {
        return String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }
}
