package com.zimovka.world;

import com.zimovka.ZimovkaMod;
import com.zimovka.health.Medicine;
import com.zimovka.registry.ModItems;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemListing;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Villages sell the remedies of this mod, so illness far from home is not a sentence. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class Trades {
    private Trades() {
    }

    private static ItemListing offer(int emeralds, Medicine medicine, int uses, int experience) {
        return (entity, random) -> new MerchantOffer(new ItemStack(Items.EMERALD, emeralds),
                ModItems.of(medicine).getDefaultInstance(), uses, experience, 0.05F);
    }

    private static void add(VillagerTradesEvent event, VillagerProfession profession, int level, ItemListing offer) {
        Int2ObjectMap<List<ItemListing>> byLevel = event.getTrades().get(profession);
        if (byLevel != null) {
            byLevel.get(level).add(offer);
        }
    }

    @SubscribeEvent
    public static void villagers(VillagerTradesEvent event) {
        add(event, VillagerProfession.LIBRARIAN, 1, offer(2, Medicine.BANDAGE, 12, 5));
        add(event, VillagerProfession.FARMER, 1, offer(3, Medicine.HONEY_TEA, 10, 5));
        add(event, VillagerProfession.FARMER, 2, offer(5, Medicine.VITAMINS, 8, 10));
        add(event, VillagerProfession.CLERIC, 1, offer(4, Medicine.ANTISEPTIC, 10, 5));
        add(event, VillagerProfession.CLERIC, 2, offer(5, Medicine.COOLING_GEL, 8, 10));
        add(event, VillagerProfession.CLERIC, 4, offer(8, Medicine.ANTIBIOTICS, 6, 15));
    }

    @SubscribeEvent
    public static void wanderer(WandererTradesEvent event) {
        event.getGenericTrades().add(offer(2, Medicine.PLANTAIN_COMPRESS, 12, 3));
        event.getGenericTrades().add(offer(3, Medicine.COUGH_DROPS, 10, 5));
        event.getRareTrades().add(offer(12, Medicine.FLU_VACCINE, 4, 20));
    }
}
