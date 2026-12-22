package com.zimovka.client.screen;

import com.zimovka.client.hud.Fonts;
import com.zimovka.client.hud.Hud;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** The tabs above the inventory, which lead to the clothes, the disassembly and back. */
final class Tabs {
    private static final int HEIGHT = 15;
    private static final int PADDING = 7;

    enum Tab {
        INVENTORY, CLOTHING, DISASSEMBLY
    }

    private Tabs() {
    }

    /** The tabs to choose from; the disassembly can be turned off. */
    private static List<Tab> shown() {
        return ZimovkaClientConfig.DISASSEMBLY_TAB.get() ? List.of(Tab.values()) : List.of(Tab.INVENTORY, Tab.CLOTHING);
    }

    private static MutableComponent label(Tab tab) {
        return Fonts.caps(Fonts.Face.HUD, "tab.zimovka." + tab.name().toLowerCase(Locale.ROOT));
    }

    private static int width(Tab tab) {
        return (int) Math.ceil(Hud.width(label(tab))) + 2 * PADDING;
    }

    /** The tab under a point, above the inventory whose top left corner is at left, top. */
    @Nullable
    static Tab at(double x, double y, int left, int top) {
        if (y < top - HEIGHT || y >= top) {
            return null;
        }
        int edge = left + 4;
        for (Tab tab : shown()) {
            int width = width(tab);
            if (x >= edge && x < edge + width) {
                return tab;
            }
            edge += width + 2;
        }
        return null;
    }

    static void draw(GuiGraphics graphics, int left, int top, Tab open, double mouseX, double mouseY) {
        Tab hovered = at(mouseX, mouseY, left, top);
        int x = left + 4;
        for (Tab tab : shown()) {
            int width = width(tab);
            boolean selected = tab == open;
            // The open tab stands taller and runs into the panel below.
            int y = top - HEIGHT + (selected ? 0 : 2);
            graphics.fill(x, y, x + width, selected ? top + 1 : top, selected ? 0xFF111214 : 0xD0101113);
            graphics.fill(x, y, x + width, y + 1, selected ? Hud.RED : 0x50F0EDE6);
            Hud.centered(graphics, label(tab), x + width / 2F, y + 4,
                    selected || tab == hovered ? Hud.WHITE : Hud.GRAY, false);
            x += width + 2;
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
