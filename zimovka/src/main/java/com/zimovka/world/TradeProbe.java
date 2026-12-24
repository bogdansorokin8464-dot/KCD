package com.zimovka.world;

import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Temporary probe: which accessors for the villager exist in these mappings. */
@Mod.EventBusSubscriber
public final class TradeProbe {
    private TradeProbe() {
    }

    @SubscribeEvent
    public static void probe(VillagerTradesEvent event) {
        String p1 = event.getEntity();
        String p2 = event.getProfession();
        String p3 = event.getVillagerData();
        String p4 = event.getType();
        String p5 = event.getVillagerType();
    }
}
