package com.kcd.client;

import com.kcd.KcdMod;
import com.kcd.client.hud.KcdHud;
import com.kcd.client.screen.StatsScreen;
import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Client-side game bus listeners: key handling and HUD rendering.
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
        // The statistics screen shows the same vitals, so the HUD would only peek out beside it.
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.screen instanceof StatsScreen) {
            return;
        }
        KcdHud.render(event.getGuiGraphics(), minecraft.player);
    }

    /** Hides the vanilla bars that the mod's HUD replaces. */
    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        ResourceLocation layer = event.getName();
        if (layer.equals(VanillaGuiLayers.PLAYER_HEALTH)
                || layer.equals(VanillaGuiLayers.ARMOR_LEVEL)
                || layer.equals(VanillaGuiLayers.FOOD_LEVEL)
                || layer.equals(VanillaGuiLayers.EXPERIENCE_BAR)
                || layer.equals(VanillaGuiLayers.EXPERIENCE_LEVEL)) {
            event.setCanceled(true);
        }
    }
}
