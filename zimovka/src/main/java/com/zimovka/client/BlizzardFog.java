package com.zimovka.client;

import com.zimovka.ZimovkaMod;
import com.zimovka.world.Blizzard;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The white wall of a blizzard: the fog closes in until the world is lost a few steps away. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BlizzardFog {
    private BlizzardFog() {
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.RenderFog event) {
        if (Blizzard.clientActive) {
            event.setCanceled(true);
            event.setNearPlaneDistance(0.0F);
            event.setFarPlaneDistance(14.0F);
        }
    }
}
