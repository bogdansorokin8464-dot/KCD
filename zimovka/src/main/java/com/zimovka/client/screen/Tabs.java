package com.zimovka.client.screen;

import com.zimovka.clothing.Garment;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.network.ZimovkaNetwork;
import com.zimovka.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * The tabs above the inventory, drawn like those of the creative inventory, which lead to the clothes,
 * the disassembly and back.
 */
final class Tabs {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("textures/gui/container/creative_inventory/tabs.png");
    private static final int WIDTH = 26;
    private static final int STEP = 27;
    /** How far above the window the tabs begin. */
    private static final int RISE = 28;

    enum Tab {
        INVENTORY, CLOTHING, DISASSEMBLY;

        private ItemStack icon() {
            return new ItemStack(switch (this) {
                case INVENTORY -> Items.CHEST;
                case CLOTHING -> ModItems.of(Garment.SWEATER);
                case DISASSEMBLY -> Items.IRON_PICKAXE;
            });
        }

        Component title() {
            return Component.translatable("tab.zimovka." + name().toLowerCase(Locale.ROOT));
        }
    }

    private Tabs() {
    }

    /** The tabs to choose from; the disassembly can be turned off. */
    private static List<Tab> shown() {
        return ZimovkaClientConfig.DISASSEMBLY_TAB.get() ? List.of(Tab.values()) : List.of(Tab.INVENTORY, Tab.CLOTHING);
    }

    /** The tab under a point, above the inventory whose top left corner is at left, top. */
    @Nullable
    static Tab at(double x, double y, int left, int top) {
        if (y < top - RISE || y >= top || x < left) {
            return null;
        }
        int index = (int) (x - left) / STEP;
        return index < shown().size() && (x - left) % STEP < WIDTH ? shown().get(index) : null;
    }

    /** Draws over the window's top edge: the open tab grows out of the window. */
    static void draw(GuiGraphics graphics, int left, int top, Tab open) {
        List<Tab> tabs = shown();
        for (int i = 0; i < tabs.size(); i++) {
            Tab tab = tabs.get(i);
            boolean selected = tab == open;
            int x = left + STEP * i;
            graphics.blit(TEXTURE, x, top - RISE, i == 0 ? 0 : WIDTH, selected ? 32 : 0, WIDTH, selected ? 32 : RISE);
            ItemStack icon = tab.icon();
            graphics.renderItem(icon, x + 5, top - RISE + 9);
        }
    }

    /** The name of the tab under the pointer. */
    static void tooltip(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        Tab tab = at(mouseX, mouseY, left, top);
        if (tab != null) {
            graphics.renderTooltip(Minecraft.getInstance().font, tab.title(), mouseX, mouseY);
        }
    }

    /** Asks the server for the screen of a tab; the inventory itself needs no asking. */
    static void request(Tab tab) {
        if (tab == Tab.CLOTHING) {
            ZimovkaNetwork.openClothing();
        } else if (tab == Tab.DISASSEMBLY) {
            ZimovkaNetwork.openDisassembly();
        }
    }

    static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}
