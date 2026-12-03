package com.kcd.client.hud;

import com.kcd.rpg.DerivedStats;
import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * The in-game HUD: health, stamina, nourishment and energy bars in the bottom-right corner.
 */
public final class KcdHud {
    private static final int MARGIN = 8;
    private static final int LABEL_WIDTH = 76;
    private static final int BAR_WIDTH = 92;
    private static final int BAR_HEIGHT = 5;
    private static final int ROW_HEIGHT = 12;
    private static final int STATUS_LINE_HEIGHT = 10;

    private static final int COLOR_HEALTH = 0xFFC62828;
    private static final int COLOR_STAMINA = 0xFFD4B02A;
    private static final int COLOR_NOURISHMENT = 0xFFE67E22;
    private static final int COLOR_ENERGY = 0xFF3D8BD9;
    private static final int COLOR_BAR_BACKGROUND = 0xFF3A3A3A;
    private static final int COLOR_BAR_BORDER = 0xB0000000;

    /** Displayed values, eased towards the synced values so the bars do not jump. */
    private static float shownHealth = -1.0F;
    private static float shownStamina = -1.0F;
    private static float shownNourishment = -1.0F;
    private static float shownEnergy = -1.0F;

    private KcdHud() {}

    public static void render(GuiGraphics graphics, LocalPlayer player) {
        KcdPlayerData data = KcdPlayerManager.get(player);
        Font font = Minecraft.getInstance().font;

        float maxHealth = Math.max(1.0F, player.getMaxHealth());
        float staminaCap = Math.max(1.0F, data.getStaminaCap());

        shownHealth = ease(shownHealth, player.getHealth());
        shownStamina = ease(shownStamina, data.getStamina());
        shownNourishment = ease(shownNourishment, data.getNourishment());
        shownEnergy = ease(shownEnergy, data.getEnergy());

        // Bottom-right: the bottom-left corner belongs to the chat.
        int x = graphics.guiWidth() - MARGIN - LABEL_WIDTH - BAR_WIDTH;
        int y = graphics.guiHeight() - MARGIN - ROW_HEIGHT * 4;

        drawStatuses(graphics, font, data, x, y);
        drawBar(graphics, font, x, y, "kcd.vital.health", shownHealth, maxHealth, COLOR_HEALTH);
        drawBar(graphics, font, x, y + ROW_HEIGHT, "kcd.vital.stamina", shownStamina, staminaCap, COLOR_STAMINA);
        drawBar(graphics, font, x, y + ROW_HEIGHT * 2, "kcd.vital.nourishment",
                Math.min(shownNourishment, KcdPlayerData.NOURISHMENT_OVEREATING),
                KcdPlayerData.NOURISHMENT_OVEREATING, COLOR_NOURISHMENT);
        drawBar(graphics, font, x, y + ROW_HEIGHT * 3, "kcd.vital.energy", shownEnergy, KcdPlayerData.ENERGY_MAX, COLOR_ENERGY);
    }

    private static void drawBar(GuiGraphics graphics, Font font, int x, int y, String labelKey,
                                float value, float max, int color) {
        graphics.drawString(font, Component.translatable(labelKey), x, y, 0xFFE0E0E0, true);

        int barX = x + LABEL_WIDTH;
        graphics.fill(barX - 1, y - 1, barX + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, COLOR_BAR_BORDER);
        graphics.fill(barX, y, barX + BAR_WIDTH, y + BAR_HEIGHT, COLOR_BAR_BACKGROUND);

        int filled = Mth.clamp(Math.round(BAR_WIDTH * (value / max)), 0, BAR_WIDTH);
        if (filled > 0) {
            graphics.fill(barX, y, barX + filled, y + BAR_HEIGHT, color);
        }
    }

    private static void drawStatuses(GuiGraphics graphics, Font font, KcdPlayerData data, int x, int y) {
        List<Component> statuses = new ArrayList<>();
        if (data.isWinded()) {
            statuses.add(Component.translatable("kcd.status.winded").withStyle(ChatFormatting.RED));
        }
        if (DerivedStats.isHungry(data)) {
            statuses.add(Component.translatable("kcd.status.hungry").withStyle(ChatFormatting.GOLD));
        }
        if (DerivedStats.isTired(data)) {
            statuses.add(Component.translatable("kcd.status.tired").withStyle(ChatFormatting.BLUE));
        }
        if (DerivedStats.isOvereating(data)) {
            statuses.add(Component.translatable("kcd.status.overeating").withStyle(ChatFormatting.YELLOW));
        }

        int statusY = y - 2 - statuses.size() * STATUS_LINE_HEIGHT;
        for (Component status : statuses) {
            graphics.drawString(font, status, x, statusY, 0xFFFFFFFF, true);
            statusY += STATUS_LINE_HEIGHT;
        }
    }

    private static float ease(float shown, float target) {
        if (shown < 0.0F || Math.abs(target - shown) > 5.0F) {
            return target;
        }
        return shown + (target - shown) * 0.2F;
    }
}
