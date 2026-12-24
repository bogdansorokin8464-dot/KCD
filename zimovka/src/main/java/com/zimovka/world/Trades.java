package com.zimovka.world;

import com.zimovka.ZimovkaMod;
import com.zimovka.health.Medicine;
import com.zimovka.registry.ModItems;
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
        event.getTrades().get(VillagerProfession.LIBRARIAN).get(1)
                .add(offer(2, Medicine.BANDAGE, 12, 5));
        event.getTrades().get(VillagerProfession.FARMER).get(1)
                .add(offer(3, Medicine.HONEY_TEA, 10, 5));
        event.getTrades().get(VillagerProfession.FARMER).get(2)
                .add(offer(5, Medicine.VITAMINS, 8, 10));
        event.getTrades().get(VillagerProfession.CLERIC).get(1)
                .add(offer(4, Medicine.ANTISEPTIC, 10, 5));
        event.getTrades().get(VillagerProfession.CLERIC).get(2)
                .add(offer(5, Medicine.COOLING_GEL, 8, 10));
        event.getTrades().get(VillagerProfession.CLERIC).get(4)
                .add(offer(8, Medicine.ANTIBIOTICS, 6, 15));
    }

    @SubscribeEvent
    public static void wanderer(WandererTradesEvent event) {
        event.getGenericTrades().add(offer(2, Medicine.PLANTAIN_COMPRESS, 12, 3));
        event.getGenericTrades().add(offer(3, Medicine.COUGH_DROPS, 10, 5));
        event.getRareTrades().add(offer(12, Medicine.FLU_VACCINE, 4, 20));
    }
}
