package com.zimovka.client.screen;

import com.zimovka.client.hud.Hud;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.ClothingMenu;
import com.zimovka.clothing.Wardrobe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * The clothing tab: underwear, clothing and armor for each part of the body, the character wearing
 * them, and how warm each layer is.
 */
public class ClothingScreen extends TabScreen<ClothingMenu> {
    /** The box with the player. */
    private static final int DOLL_X = 62;
    private static final int DOLL_WIDTH = 46;
    /** The column of the numbers. */
    private static final int NUMBERS_LEFT = 112;
    private static final int NUMBERS_RIGHT = 170;
    /** Colors of the three layers, the same as of the marks above their columns. */
    private static final int[] LAYER_COLORS = {0x8B6D4A, 0xA0522D, 0x505050};
    private static final String[] LAYERS = {"underwear", "clothing", "armor"};
    private static final int[] ROWS = {10, 21, 32};
    private static final int TOTAL_ROW = 48;
    private static final int BLOCKED_ROW = 61;

    public ClothingScreen(ClothingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, Tabs.Tab.CLOTHING);
        // One row of slots more than the vanilla inventory: the hands.
        imageHeight = 184;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty() && (hoveredSlot == null || !hoveredSlot.hasItem())) {
            List<Component> lines = hint(mouseX, mouseY);
            if (lines != null) {
                Hud.tooltip(graphics, lines, mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawWindow(graphics);
        for (int layer = 0; layer < LAYERS.length; layer++) {
            int x = leftPos + ClothingMenu.slotX(layer);
            graphics.fill(x + 2, topPos + 4, x + 14, topPos + 6, 0xFF000000 | LAYER_COLORS[layer]);
        }
        Hud.doll(graphics, leftPos + DOLL_X, topPos + 7, DOLL_WIDTH, 72);
        int middle = leftPos + DOLL_X + DOLL_WIDTH / 2;
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, middle, topPos + 75, 30,
                middle - mouseX, topPos + 75 - 50 - mouseY, minecraft.player);

        int total = 0;
        for (int layer = 0; layer < LAYERS.length; layer++) {
            int warmth = warmth(layer);
            total += warmth;
            row(graphics, "clothing.zimovka.layer." + LAYERS[layer], warmth, ROWS[layer], LAYER_COLORS[layer]);
        }
        Hud.separator(graphics, leftPos + NUMBERS_LEFT, topPos + 43, NUMBERS_RIGHT - NUMBERS_LEFT);
        row(graphics, "clothing.zimovka.total", total, TOTAL_ROW, Hud.TEXT);
        Hud.text(graphics, Component.translatable("clothing.zimovka.cold"), leftPos + NUMBERS_LEFT,
                topPos + BLOCKED_ROW, Hud.TEXT);
        Hud.right(graphics, Component.translatable("clothing.zimovka.blocked", menu.warmth(ClothingMenu.BLOCKED))
                .getString(), leftPos + NUMBERS_RIGHT, topPos + BLOCKED_ROW + 9, Hud.COLD);
    }

    /** The cold insulation of a layer: underwear, clothing, armor. */
    private int warmth(int layer) {
        return Math.round(menu.warmth(ClothingMenu.UNDERWEAR_WARMTH + layer) / 10F);
    }

    private void row(GuiGraphics graphics, String key, int value, int y, int color) {
        Hud.text(graphics, Component.translatable(key), leftPos + NUMBERS_LEFT, topPos + y, color);
        Hud.right(graphics, Integer.toString(value), leftPos + NUMBERS_RIGHT, topPos + y, Hud.TEXT);
    }

    /** What the empty slots and the numbers mean. */
    @Nullable
    private List<Component> hint(int mouseX, int mouseY) {
        if (hoveredSlot != null && hoveredSlot.index < ClothingMenu.ARMOR) {
            ClothingLayer layer = ClothingLayer.values()[hoveredSlot.index / Wardrobe.PARTS_PER_LAYER];
            String part = Wardrobe.partOf(hoveredSlot.index).name().toLowerCase(Locale.ROOT);
            return List.of(Component.translatable(layer.translationKey()),
                    Component.translatable("clothing.zimovka.slot." + part).withStyle(style -> style.withColor(Hud.GRAY)));
        }
        int width = NUMBERS_RIGHT - NUMBERS_LEFT;
        for (int layer = 0; layer < LAYERS.length; layer++) {
            if (isHovering(NUMBERS_LEFT, ROWS[layer] - 1, width, 10, mouseX, mouseY)) {
                return List.of(Component.translatable("clothing.zimovka.hint." + LAYERS[layer]));
            }
        }
        if (isHovering(NUMBERS_LEFT, TOTAL_ROW - 1, width, 10, mouseX, mouseY)) {
            return List.of(Component.translatable("clothing.zimovka.hint.total"));
        }
        if (isHovering(NUMBERS_LEFT, BLOCKED_ROW - 1, width, 18, mouseX, mouseY)) {
            return List.of(Component.translatable("clothing.zimovka.hint.blocked", menu.warmth(ClothingMenu.BLOCKED)));
        }
        // The marks above the columns.
        for (int layer = 0; layer < LAYERS.length; layer++) {
            if (isHovering(ClothingMenu.slotX(layer), 2, 16, 5, mouseX, mouseY)) {
                return List.of(Component.translatable("clothing.zimovka.layer." + LAYERS[layer]));
            }
        }
        return null;
    }
}
