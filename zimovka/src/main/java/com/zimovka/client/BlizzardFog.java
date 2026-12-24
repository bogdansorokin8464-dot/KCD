package com.zimovka.client;

import com.zimovka.ZimovkaMod;
import com.zimovka.world.Blizzard;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The white wall of a blizzard: fog thick enough to lose the world in. Client only. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BlizzardFog {
    private BlizzardFog() {
    }

    @SubscribeEvent
    public static void density(EntityViewRenderEvent.FogDensity event) {
        if (Blizzard.clientActive) {
            event.setFogDensity(0.28F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void colors(EntityViewRenderEvent.FogColors event) {
        if (Blizzard.clientActive) {
            event.setRed(0.82F);
            event.setGreen(0.85F);
            event.setBlue(0.9F);
        }
    }
}
