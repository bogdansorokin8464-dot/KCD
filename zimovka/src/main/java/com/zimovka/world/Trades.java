package com.zimovka.world;

import com.zimovka.ZimovkaMod;
import com.zimovka.health.Medicine;
import com.zimovka.registry.ModItems;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Villages sell the remedies of this mod, so illness far from home is not a sentence. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class Trades {
    private Trades() {
    }

    private static MerchantOffer offer(int emeralds, Medicine medicine, int uses, int experience) {
        return new MerchantOffer(new ItemStack(Items.EMERALD, emeralds),
                ModItems.of(medicine).getDefaultInstance(), uses, experience, 0.05F);
    }

    @SubscribeEvent
    public static void villagers(VillagerTradesEvent event) {
        if (!(event.getVillager() instanceof Villager villager)) {
            return;
        }
        VillagerProfession profession = villager.getVillagerData().getProfession();
        var trades = event.getTrades();
        // The event hands over the trades of this villager's own profession, by level.
        if (profession == VillagerProfession.LIBRARIAN) {
            trades.get(1).add((entity, random) -> offer(2, Medicine.BANDAGE, 12, 5));
        } else if (profession == VillagerProfession.FARMER) {
            trades.get(1).add((entity, random) -> offer(3, Medicine.HONEY_TEA, 10, 5));
            trades.get(2).add((entity, random) -> offer(5, Medicine.VITAMINS, 8, 10));
        } else if (profession == VillagerProfession.CLERIC) {
            trades.get(1).add((entity, random) -> offer(4, Medicine.ANTISEPTIC, 10, 5));
            trades.get(2).add((entity, random) -> offer(5, Medicine.COOLING_GEL, 8, 10));
            trades.get(4).add((entity, random) -> offer(8, Medicine.ANTIBIOTICS, 6, 15));
        }
    }

    @SubscribeEvent
    public static void wanderer(WandererTradesEvent event) {
        event.getGenericTrades().add((entity, random) -> offer(2, Medicine.PLANTAIN_COMPRESS, 12, 3));
        event.getGenericTrades().add((entity, random) -> offer(3, Medicine.COUGH_DROPS, 10, 5));
        event.getRareTrades().add((entity, random) -> offer(12, Medicine.FLU_VACCINE, 4, 20));
    }
}
