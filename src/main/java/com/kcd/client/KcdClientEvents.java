package com.kcd.client;

import com.kcd.KcdMod;
import com.kcd.client.hud.KcdHotbar;
import com.kcd.client.hud.KcdHud;
import com.kcd.client.hud.KcdInventoryPanel;
import com.kcd.client.screen.StatsScreen;
import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Client-side game bus listeners: key handling, the mod's HUD and the inventory panel.
 */
@EventBusSubscriber(modid = KcdMod.MODID, value = Dist.CLIENT)
public final class KcdClientEvents {
    private KcdClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        while (KcdKeyMappings.OPEN_STATS.consumeClick()) {
            minecraft.setScreen(new StatsScreen());
        }

        // React immediately instead of waiting for the server to stop the sprint.
        KcdPlayerData data = KcdPlayerManager.get(minecraft.player);
        if (data.isWinded() && minecraft.player.isSprinting()) {
            minecraft.player.setSprinting(false);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || player.isSpectator()) {
            return;
        }
        // Both screens show the vitals themselves, so the HUD would only get in the way.
        Screen screen = minecraft.screen;
        if (screen instanceof StatsScreen || screen instanceof InventoryScreen) {
            return;
        }
        KcdHud.render(event.getGuiGraphics(), player);
        KcdHotbar.render(event.getGuiGraphics(), player);
    }

    /** Hides the vanilla bars that the mod's HUD replaces, and the vanilla hotbar. */
    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        ResourceLocation layer = event.getName();
        if (layer.equals(VanillaGuiLayers.HOTBAR)) {
            // In spectator mode the layer shows the spectator hotbar, which the mod keeps.
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && !player.isSpectator()) {
                event.setCanceled(true);
            }
        } else if (layer.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || layer.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || layer.equals(VanillaGuiLayers.FOOD_LEVEL)
                || layer.equals(VanillaGuiLayers.EXPERIENCE_BAR)
                || layer.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) {
            event.setCanceled(true);
        }
    }

    /** Shows the vitals beside the player's inventory. */
    @SubscribeEvent
    public static void onRenderScreen(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            KcdInventoryPanel.render(event.getGuiGraphics(), player, screen);
        }
    }
}
