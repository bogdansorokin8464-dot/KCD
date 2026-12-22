package com.zimovka.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.zimovka.ZimovkaMod;
import com.zimovka.client.hud.AfflictionsOverlay;
import com.zimovka.client.hud.HotbarOverlay;
import com.zimovka.client.hud.ScreenEffectsOverlay;
import com.zimovka.client.hud.ThoughtOverlay;
import com.zimovka.client.hud.VitalsOverlay;
import com.zimovka.client.screen.ClothingScreen;
import com.zimovka.client.screen.DisassemblyScreen;
import com.zimovka.registry.ModMenus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping JOURNAL = new KeyMapping("key.zimovka.journal", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.zimovka");

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void screens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.DISASSEMBLY.get(), DisassemblyScreen::new);
            MenuScreens.register(ModMenus.CLOTHING.get(), ClothingScreen::new);
        });
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(JOURNAL);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.FROSTBITE.id(), "screen_effects", ScreenEffectsOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "hotbar", HotbarOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "vitals", VitalsOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.POTION_ICONS.id(), "afflictions", AfflictionsOverlay.INSTANCE);
        event.registerBelow(VanillaGuiOverlay.RECORD_OVERLAY.id(), "thoughts", ThoughtOverlay.INSTANCE);
    }
}
