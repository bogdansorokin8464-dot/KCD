package com.zimovka.world;

import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Temporary probe: assignment errors reveal the real trades map types in these mappings. */
@Mod.EventBusSubscriber
public final class TradeProbe {
    private TradeProbe() {
    }

    @SubscribeEvent
    public static void probe(VillagerTradesEvent event) {
        var trades = event.getTrades();
        String probeMap = trades;
        var byLevel = trades.get(VillagerProfession.FARMER);
        String probeByLevel = byLevel;
        String probeGet = byLevel.get(1);
        String probeValues = byLevel.values();
    }
}
