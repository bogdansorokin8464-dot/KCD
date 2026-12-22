package com.zimovka.client;

import com.zimovka.ZimovkaMod;
import com.zimovka.client.screen.JournalScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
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
