package com.zimovka.client.screen;

import com.zimovka.client.hud.Fonts;
import com.zimovka.client.hud.Hud;
import com.zimovka.clothing.ClothingMenu;
import com.zimovka.clothing.Garment;
import com.zimovka.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The clothing tab: underwear, clothing and armor for each part of the body, the character wearing
 * them, and how warm each layer is.
 */
public class ClothingScreen extends TabScreen<ClothingMenu> {
    private static final int MARGIN = 6;
    /** The box of the numbers. */
    private static final int NUMBERS_LEFT = 118;
    private static final int NUMBERS_RIGHT = 167;
    /** Colors of the three layers, the same as of the marks above their columns. */
    private static final int[] LAYER_COLORS = {0xFFC8BCA6, 0xFFC48C54, 0xFF969CA6};
    private static final String[] LAYERS = {"underwear", "clothing", "armor"};
    private static final int[] ROWS = {12, 23, 34};
    private static final int TOTAL_ROW = 50;
    private static final int BLOCKED_ROW = 64;

    public ClothingScreen(ClothingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, Tabs.Tab.CLOTHING);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.getCarried().isEmpty() && (hoveredSlot == null || !hoveredSlot.hasItem())) {
            List<Component> lines = hint(mouseX, mouseY);
            if (lines != null) {
                Hud.tooltip(graphics, lines, mouseX, mouseY, width, height);
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Hud.image(graphics, Hud.CLOTHING, leftPos - MARGIN, topPos - MARGIN, imageWidth + 2 * MARGIN,
                imageHeight + 2 * MARGIN);
        drawTabs(graphics, mouseX, mouseY);
        InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, leftPos + 88, topPos + 75, 30,
                leftPos + 88 - mouseX, topPos + 75 - 50 - mouseY, minecraft.player);

        int total = 0;
        for (int layer = 0; layer < LAYERS.length; layer++) {
            int warmth = warmth(layer);
            total += warmth;
            int y = topPos + ROWS[layer];
            graphics.fill(leftPos + NUMBERS_LEFT, y + 1, leftPos + NUMBERS_LEFT + 3, y + 6, LAYER_COLORS[layer]);
            row(graphics, "clothing.zimovka.layer." + LAYERS[layer], warmth, leftPos + NUMBERS_LEFT + 5, y);
        }
        graphics.fill(leftPos + NUMBERS_LEFT, topPos + 45, leftPos + NUMBERS_RIGHT, topPos + 46, 0x50F0EDE6);
        row(graphics, "clothing.zimovka.total", total, leftPos + NUMBERS_LEFT, topPos + TOTAL_ROW);
        MutableComponent blocked = Fonts.hud(Component.translatable("clothing.zimovka.blocked",
                menu.warmth(ClothingMenu.BLOCKED)).getString());
        Hud.centered(graphics, blocked, leftPos + (NUMBERS_LEFT + NUMBERS_RIGHT) / 2F, topPos + BLOCKED_ROW,
                Hud.COLD, false);
    }

    /** The cold insulation of a layer: underwear, clothing, armor. */
    private int warmth(int layer) {
        return Math.round(menu.warmth(ClothingMenu.UNDERWEAR_WARMTH + layer) / 10F);
    }

    private void row(GuiGraphics graphics, String key, int value, int x, int y) {
        Hud.text(graphics, Fonts.caps(Fonts.Face.HUD, key), x, y, Hud.GRAY, false);
        MutableComponent number = Fonts.hud(Integer.toString(value));
        Hud.text(graphics, number, leftPos + NUMBERS_RIGHT - Hud.width(number), y, Hud.WHITE, false);
    }

    /** What the empty slots and the numbers mean. */
    @Nullable
    private List<Component> hint(int mouseX, int mouseY) {
        if (hoveredSlot != null && hoveredSlot.index < ClothingMenu.ARMOR) {
            Garment garment = Garment.values()[hoveredSlot.index];
            return List.of(Fonts.hud(ModItems.of(garment).getDescription().getString()),
                    text(garment.layer().translationKey()));
        }
        int width = NUMBERS_RIGHT - NUMBERS_LEFT;
        for (int layer = 0; layer < LAYERS.length; layer++) {
            if (isHovering(NUMBERS_LEFT, ROWS[layer] - 2, width, 11, mouseX, mouseY)) {
                return List.of(text("clothing.zimovka.hint." + LAYERS[layer]));
            }
        }
        if (isHovering(NUMBERS_LEFT, TOTAL_ROW - 2, width, 11, mouseX, mouseY)) {
            return List.of(text("clothing.zimovka.hint.total"));
        }
        if (isHovering(NUMBERS_LEFT, BLOCKED_ROW - 2, width, 11, mouseX, mouseY)) {
            return List.of(text("clothing.zimovka.hint.blocked", menu.warmth(ClothingMenu.BLOCKED)));
        }
        // The marks above the columns.
        for (int layer = 0; layer < LAYERS.length; layer++) {
            if (isHovering(ClothingMenu.slotX(layer), 2, 16, 5, mouseX, mouseY)) {
                return List.of(text("clothing.zimovka.layer." + LAYERS[layer]));
            }
        }
        return null;
    }

    private static Component text(String key, Object... args) {
        return Fonts.hud(Component.translatable(key, args).getString());
    }
}
