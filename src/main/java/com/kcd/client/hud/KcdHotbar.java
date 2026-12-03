package com.kcd.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The mod's own hotbar: nine slots and the offhand slot on dark plates with gold frames.
 * The vanilla hotbar layer is cancelled while this one is drawn.
 */
public final class KcdHotbar {
    private static final int SLOTS = 9;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_STEP = 20;
    private static final int WIDTH = SLOTS * SLOT_STEP + 2;
    private static final int HEIGHT = 22;
    private static final int OFFHAND_SIZE = 22;
    private static final int OFFHAND_GAP = 3;

    private KcdHotbar() {}

    public static void render(GuiGraphics graphics, LocalPlayer player) {
        Font font = Minecraft.getInstance().font;
        Inventory inventory = player.getInventory();
        int centerX = graphics.guiWidth() / 2;
        int top = graphics.guiHeight() - HEIGHT;
        int left = centerX - WIDTH / 2;

        // The offhand slot sits on the side opposite to the main hand.
        int offhandX = player.getMainArm() == HumanoidArm.RIGHT
                ? left - OFFHAND_GAP - OFFHAND_SIZE
                : left + WIDTH + OFFHAND_GAP;
        KcdUi.drawPlate(graphics, offhandX, top, OFFHAND_SIZE, HEIGHT);
        drawSlot(graphics, offhandX + 2, top + 2, false);
        drawItem(graphics, font, player, player.getOffhandItem(), offhandX + 3, top + 3, 0);

        KcdUi.drawPlate(graphics, left, top, WIDTH, HEIGHT);
        for (int i = 0; i < SLOTS; i++) {
            int itemX = left + 3 + i * SLOT_STEP;
            int itemY = top + 3;
            drawSlot(graphics, itemX - 1, itemY - 1, i == inventory.selected);
            drawItem(graphics, font, player, inventory.getItem(i), itemX, itemY, i + 1);
        }
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y, boolean selected) {
        if (selected) {
            graphics.fill(x - 1, y - 1, x + SLOT_SIZE + 1, y + SLOT_SIZE + 1, KcdUi.GOLD_LIGHT);
            graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, KcdUi.GOLD_DARK);
            graphics.fill(x + 1, y + 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, KcdUi.SLOT_SELECTED);
        } else {
            graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, KcdUi.SLOT_BORDER);
            graphics.fill(x + 1, y + 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, KcdUi.SLOT);
        }
    }

    private static void drawItem(GuiGraphics graphics, Font font, LocalPlayer player, ItemStack stack,
                                 int x, int y, int seed) {
        if (stack.isEmpty()) {
            return;
        }
        graphics.renderItem(player, stack, x, y, seed);
        graphics.renderItemDecorations(font, stack, x, y);
    }
}
