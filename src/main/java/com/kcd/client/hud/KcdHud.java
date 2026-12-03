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

import java.util.ArrayList;
import java.util.List;

/**
 * The in-game vitals: health, stamina, nourishment and energy in a dark plate with a gold frame,
 * in the bottom-right corner above the hotbar. Statuses appear as tags over the plate.
 */
public final class KcdHud {
    private static final int MARGIN = 8;
    private static final int PADDING = 5;
    private static final int ICON_SIZE = 9;
    private static final int ICON_GAP = 4;
    private static final int BAR_WIDTH = 84;
    private static final int BAR_HEIGHT = 7;
    private static final int ROW_GAP = 4;
    private static final int HOTBAR_HEIGHT = 22;
    private static final int HOTBAR_GAP = 4;
    private static final int STATUS_HEIGHT = 12;
    private static final int STATUS_GAP = 3;

    private static final int PLATE_WIDTH = PADDING * 2 + ICON_SIZE + ICON_GAP + BAR_WIDTH;
    private static final int PLATE_HEIGHT = PADDING * 2 + 4 * BAR_HEIGHT + 3 * ROW_GAP;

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

        // Above the hotbar line, so the plate never overlaps the hotbar on a narrow window.
        int x = graphics.guiWidth() - MARGIN - PLATE_WIDTH;
        int y = graphics.guiHeight() - HOTBAR_HEIGHT - HOTBAR_GAP - PLATE_HEIGHT;

        drawStatuses(graphics, font, data, graphics.guiWidth() - MARGIN, y - STATUS_GAP);

        KcdUi.drawPlate(graphics, x, y, PLATE_WIDTH, PLATE_HEIGHT);

        int iconX = x + PADDING;
        int barX = iconX + ICON_SIZE + ICON_GAP;
        int rowY = y + PADDING;
        drawVital(graphics, iconX, barX, rowY, KcdUi.ICON_HEALTH, shownHealth / maxHealth, KcdUi.HEALTH);
        rowY += BAR_HEIGHT + ROW_GAP;
        drawVital(graphics, iconX, barX, rowY, KcdUi.ICON_STAMINA, shownStamina / staminaCap, KcdUi.STAMINA);
        rowY += BAR_HEIGHT + ROW_GAP;
        drawVital(graphics, iconX, barX, rowY, KcdUi.ICON_NOURISHMENT,
                Math.min(shownNourishment, KcdPlayerData.NOURISHMENT_OVEREATING) / KcdPlayerData.NOURISHMENT_OVEREATING,
                KcdUi.NOURISHMENT);
        rowY += BAR_HEIGHT + ROW_GAP;
        drawVital(graphics, iconX, barX, rowY, KcdUi.ICON_ENERGY, shownEnergy / KcdPlayerData.ENERGY_MAX, KcdUi.ENERGY);
    }

    /** The active statuses, in the order they are stacked. */
    public static List<Component> statuses(KcdPlayerData data) {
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
        return statuses;
    }

    private static void drawVital(GuiGraphics graphics, int iconX, int barX, int y, String[] icon,
                                  float fraction, KcdUi.BarColors colors) {
        KcdUi.drawIcon(graphics, iconX, y - 1, icon, colors.base(), colors.light());
        KcdUi.drawBar(graphics, barX, y, BAR_WIDTH, BAR_HEIGHT, fraction, colors);
    }

    /** Draws the status tags stacked upwards from the given bottom-right corner. */
    private static void drawStatuses(GuiGraphics graphics, Font font, KcdPlayerData data, int right, int bottom) {
        List<Component> statuses = statuses(data);
        for (int i = statuses.size() - 1; i >= 0; i--) {
            Component status = statuses.get(i);
            int width = font.width(status) + 8;
            int y = bottom - STATUS_HEIGHT;
            KcdUi.drawPlate(graphics, right - width, y, width, STATUS_HEIGHT);
            graphics.drawString(font, status, right - width + 4, y + 2, KcdUi.TEXT_BRIGHT);
            bottom = y - 2;
        }
    }

    private static float ease(float shown, float target) {
        if (shown < 0.0F || Math.abs(target - shown) > 5.0F) {
            return target;
        }
        return shown + (target - shown) * 0.2F;
    }
}
