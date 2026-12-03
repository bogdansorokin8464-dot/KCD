package com.kcd.client;

import com.kcd.KcdMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/**
 * Client-side mod bus listeners.
 *
 * <p>Listeners for events that implement {@code IModBusEvent} are registered on the mod bus
 * automatically, so no bus has to be specified.
 */
@EventBusSubscriber(modid = KcdMod.MODID, value = Dist.CLIENT)
public final class KcdClientModEvents {
    private KcdClientModEvents() {}

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KcdKeyMappings.OPEN_STATS);
    }
}
