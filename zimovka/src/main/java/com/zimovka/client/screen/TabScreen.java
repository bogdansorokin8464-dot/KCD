package com.zimovka.client.screen;

import com.zimovka.client.hud.Hud;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A tab of the inventory that has a screen of its own, with the tabs above it. */
abstract class TabScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private final Tabs.Tab tab;
    /** A press on a tab or a button, whose release must not reach the slots. */
    private boolean pressed;

    TabScreen(T menu, Inventory inventory, Component title, Tabs.Tab tab) {
        super(menu, inventory, title);
        this.tab = tab;
    }

    /** The window of the tab, with its slots and the tabs above it. */
    void drawWindow(GuiGraphics graphics) {
        Hud.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            Hud.slot(graphics, leftPos + slot.x, topPos + slot.y);
        }
        Tabs.draw(graphics, leftPos, topPos, tab);
    }

    /** The titles are drawn with the window; the inventory needs no label. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    }

    /** The name of the tab under the pointer. */
    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics, mouseX, mouseY);
        Tabs.tooltip(graphics, leftPos, topPos, mouseX, mouseY);
    }

    /** A click on a control of the screen itself; true when there is one at that point. */
    boolean clickControl(double mouseX, double mouseY, int button) {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        pressed = false;
        Tabs.Tab clicked = Tabs.at(mouseX, mouseY, leftPos, topPos);
        if (clicked != null) {
            pressed = true;
            if (clicked != tab && button == 0) {
                Tabs.click();
                if (clicked == Tabs.Tab.INVENTORY) {
                    showInventory();
                } else {
                    Tabs.request(clicked);
                }
            }
            return true;
        }
        if (clickControl(mouseX, mouseY, button)) {
            pressed = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressed) {
            pressed = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button) && Tabs.at(mouseX, mouseY, left, top) == null;
    }

    /**
     * Back to the inventory without closing to the world first, which would move the pointer to the
     * middle of the screen. The server gets the usual close and returns what lies in the slots.
     */
    private void showInventory() {
        LocalPlayer player = minecraft.player;
        player.connection.send(new ServerboundContainerClosePacket(menu.containerId));
        player.containerMenu = player.inventoryMenu;
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        minecraft.setScreen(new InventoryScreen(player));
    }
}
