package com.kcd.client.hud;

import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The vitals panel that sits beside the player's inventory window, so the condition of the
 * character can be read without leaving the inventory.
 */
public final class KcdInventoryPanel {
    private static final int WIDTH = 150;
    private static final int PADDING = 8;
    private static final int TITLE_HEIGHT = 12;
    private static final int ROW_HEIGHT = 16;
    private static final int BAR_HEIGHT = 4;
    private static final int STATUS_HEIGHT = 10;
    private static final int SIDE_GAP = 6;
    private static final int EDGE = 4;

    private KcdInventoryPanel() {}

    public static void render(GuiGraphics graphics, LocalPlayer player, AbstractContainerScreen<?> screen) {
        KcdPlayerData data = KcdPlayerManager.get(player);
        Font font = Minecraft.getInstance().font;
        List<Component> statuses = KcdHud.statuses(data);

        int height = PADDING * 2 + TITLE_HEIGHT + 4 * ROW_HEIGHT + statuses.size() * STATUS_HEIGHT;
        int guiLeft = screen.getGuiLeft();
        int guiTop = screen.getGuiTop();

        // Beside the window, on whichever side has room; above it when neither has.
        int x = guiLeft - SIDE_GAP - WIDTH;
        if (x < EDGE) {
            x = guiLeft + screen.getXSize() + SIDE_GAP;
        }
        int y = guiTop;
        if (x + WIDTH > graphics.guiWidth() - EDGE) {
            x = Math.max(EDGE, (graphics.guiWidth() - WIDTH) / 2);
            y = guiTop - SIDE_GAP - height;
            if (y < EDGE) {
                y = EDGE;
            }
        }

        KcdUi.drawPlate(graphics, x, y, WIDTH, height);
        graphics.drawString(font, Component.translatable("kcd.screen.stats.condition"),
                x + PADDING, y + PADDING, KcdUi.GOLD);

        int rowY = y + PADDING + TITLE_HEIGHT;
        float maxHealth = Math.max(1.0F, player.getMaxHealth());
        rowY = drawRow(graphics, font, x, rowY, KcdUi.ICON_HEALTH, "kcd.vital.health",
                Math.round(player.getHealth()) + "/" + Math.round(maxHealth),
                player.getHealth() / maxHealth, KcdUi.HEALTH);

        float staminaCap = Math.max(1.0F, data.getStaminaCap());
        rowY = drawRow(graphics, font, x, rowY, KcdUi.ICON_STAMINA, "kcd.vital.stamina",
                Math.round(data.getStamina()) + "/" + Math.round(staminaCap),
                data.getStamina() / staminaCap, KcdUi.STAMINA);

        rowY = drawRow(graphics, font, x, rowY, KcdUi.ICON_NOURISHMENT, "kcd.vital.nourishment",
                Integer.toString(Math.round(data.getNourishment())),
                Math.min(data.getNourishment(), KcdPlayerData.NOURISHMENT_OVEREATING) / KcdPlayerData.NOURISHMENT_OVEREATING,
                KcdUi.NOURISHMENT);

        rowY = drawRow(graphics, font, x, rowY, KcdUi.ICON_ENERGY, "kcd.vital.energy",
                Integer.toString(Math.round(data.getEnergy())),
                data.getEnergy() / KcdPlayerData.ENERGY_MAX, KcdUi.ENERGY);

        for (Component status : statuses) {
            graphics.drawString(font, status, x + PADDING, rowY, KcdUi.TEXT_BRIGHT);
            rowY += STATUS_HEIGHT;
        }
    }

    private static int drawRow(GuiGraphics graphics, Font font, int x, int y, String[] icon, String labelKey,
                               String value, float fraction, KcdUi.BarColors colors) {
        KcdUi.drawIcon(graphics, x + PADDING, y + 1, icon, colors.base(), colors.light());
        graphics.drawString(font, Component.translatable(labelKey), x + PADDING + 13, y, KcdUi.TEXT);
        graphics.drawString(font, value, x + WIDTH - PADDING - font.width(value), y, KcdUi.TEXT_BRIGHT);
        KcdUi.drawBar(graphics, x + PADDING, y + 10, WIDTH - 2 * PADDING, BAR_HEIGHT, fraction, colors);
        return y + ROW_HEIGHT;
    }
}
