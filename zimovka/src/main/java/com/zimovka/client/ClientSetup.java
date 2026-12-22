package com.zimovka.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.zimovka.ZimovkaMod;
import com.zimovka.client.hud.ConditionPanelOverlay;
import com.zimovka.client.hud.HotbarOverlay;
import com.zimovka.client.hud.ScreenEffectsOverlay;
import com.zimovka.client.hud.StatusBarsOverlay;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping JOURNAL = new KeyMapping("key.zimovka.journal", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.zimovka");

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(JOURNAL);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.FROSTBITE.id(), "screen_effects", ScreenEffectsOverlay.INSTANCE);
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "hotbar", HotbarOverlay.INSTANCE);
        // Each bar takes the place of the vanilla element it replaces, so stacking with other mods still works.
        event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "health", StatusBarsOverlay.HEALTH);
        event.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "armor", StatusBarsOverlay.ARMOR);
        event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "food", StatusBarsOverlay.FOOD);
        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "air", StatusBarsOverlay.AIR);
        event.registerAbove(VanillaGuiOverlay.MOUNT_HEALTH.id(), "mount", StatusBarsOverlay.MOUNT);
        event.registerAbove(VanillaGuiOverlay.EXPERIENCE_BAR.id(), "experience", StatusBarsOverlay.EXPERIENCE);
        event.registerAbove(VanillaGuiOverlay.POTION_ICONS.id(), "condition", ConditionPanelOverlay.INSTANCE);
    }
}
