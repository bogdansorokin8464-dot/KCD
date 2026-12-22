package com.zimovka.client.screen;

import com.zimovka.ZimovkaMod;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Adds the tabs to the survival inventory. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, value = Dist.CLIENT)
public final class InventoryTabs {
    private static boolean pressedOnTab;

    private InventoryTabs() {
    }

    /** Only the vanilla inventory: other mods' inventories have their own layout. */
    private static boolean shown(Screen screen) {
        return screen.getClass() == InventoryScreen.class && ZimovkaClientConfig.DISASSEMBLY_TAB.get();
    }

    /** Drawn after the dark inventory, whose ragged edge reaches above it. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void background(ContainerScreenEvent.Render.Background event) {
        if (shown(event.getContainerScreen())) {
            InventoryScreen screen = (InventoryScreen) event.getContainerScreen();
            Tabs.draw(event.getGuiGraphics(), screen.getGuiLeft(), screen.getGuiTop(), Tabs.Tab.INVENTORY,
                    event.getMouseX(), event.getMouseY());
        }
    }

    /** A click on a tab is kept from the inventory, which would drop the carried item. */
    @SubscribeEvent
    public static void press(ScreenEvent.MouseButtonPressed.Pre event) {
        pressedOnTab = false;
        if (!shown(event.getScreen())) {
            return;
        }
        InventoryScreen screen = (InventoryScreen) event.getScreen();
        Tabs.Tab tab = Tabs.at(event.getMouseX(), event.getMouseY(), screen.getGuiLeft(), screen.getGuiTop());
        if (tab == null) {
            return;
        }
        pressedOnTab = true;
        event.setCanceled(true);
        if (tab == Tabs.Tab.DISASSEMBLY && event.getButton() == 0) {
            Tabs.click();
            ZimovkaNetwork.openDisassembly();
        }
    }

    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (pressedOnTab && shown(event.getScreen())) {
            pressedOnTab = false;
            event.setCanceled(true);
        }
    }
}
