package com.zimovka.client;

import com.zimovka.ZimovkaMod;
import com.zimovka.client.hud.Hud;
import com.zimovka.client.screen.JournalScreen;
import com.zimovka.config.ZimovkaClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final List<VanillaGuiOverlay> REPLACED_BARS = List.of(VanillaGuiOverlay.PLAYER_HEALTH,
            VanillaGuiOverlay.ARMOR_LEVEL, VanillaGuiOverlay.FOOD_LEVEL, VanillaGuiOverlay.AIR_LEVEL,
            VanillaGuiOverlay.MOUNT_HEALTH, VanillaGuiOverlay.EXPERIENCE_BAR);

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void hideVanilla(RenderGuiOverlayEvent.Pre event) {
        NamedGuiOverlay overlay = event.getOverlay();
        Minecraft minecraft = Minecraft.getInstance();
        if (overlay == VanillaGuiOverlay.HOTBAR.type()) {
            // The spectator menu shares the hotbar element and stays vanilla.
            if (ZimovkaClientConfig.HOTBAR.get() && minecraft.gameMode != null
                    && minecraft.gameMode.getPlayerMode() != GameType.SPECTATOR) {
                event.setCanceled(true);
            }
        } else if (ZimovkaClientConfig.VITALS.get()) {
            for (VanillaGuiOverlay bar : REPLACED_BARS) {
                if (overlay == bar.type()) {
                    event.setCanceled(true);
                    return;
                }
            }
        }
    }

    /** Tooltips in the dark style of the inventory. */
    @SubscribeEvent
    public static void tooltips(RenderTooltipEvent.Color event) {
        if (ZimovkaClientConfig.DARK_INVENTORY.get()) {
            event.setBackground(Hud.TOOLTIP_BACKGROUND);
            event.setBorderStart(Hud.TOOLTIP_BORDER_TOP);
            event.setBorderEnd(Hud.TOOLTIP_BORDER_BOTTOM);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Thoughts.tick(minecraft);
        while (ClientSetup.JOURNAL.consumeClick()) {
            if (minecraft.screen == null && minecraft.player != null) {
                minecraft.setScreen(new JournalScreen());
            }
        }
    }

    @SubscribeEvent
    public static void leaveWorld(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientHealth.reset();
        Thoughts.reset();
    }

    @SubscribeEvent
    public static void respawn(ClientPlayerNetworkEvent.Clone event) {
        Thoughts.reset();
    }
}
