package com.zimovka.registry;

import com.zimovka.ZimovkaMod;
import com.zimovka.clothing.Garment;
import com.zimovka.health.Medicine;
import com.zimovka.item.ClothingItem;
import com.zimovka.item.MedicineItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ZimovkaMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ZimovkaMod.MOD_ID);

    private static final Map<Medicine, RegistryObject<Item>> MEDICINES = new EnumMap<>(Medicine.class);
    private static final Map<Garment, RegistryObject<Item>> CLOTHES = new EnumMap<>(Garment.class);

    static {
        for (Medicine medicine : Medicine.values()) {
            Item container = switch (medicine) {
                case ANTISEPTIC, ANTIBIOTICS -> Items.GLASS_BOTTLE;
                case HERBAL_TEA -> Items.BOWL;
                default -> null;
            };
            MEDICINES.put(medicine, ITEMS.register(medicine.id(),
                    () -> new MedicineItem(medicine, container, new Item.Properties().stacksTo(16))));
        }
        for (Garment garment : Garment.values()) {
            CLOTHES.put(garment, ITEMS.register(garment.id(),
                    () -> new ClothingItem(garment, new Item.Properties().stacksTo(1))));
        }
    }

    public static final java.util.List<SurvivalItems.Entry> SURVIVAL = SurvivalItems.register(ITEMS);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("medicine", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.zimovka"))
            .icon(() -> new ItemStack(of(Medicine.BANDAGE)))
            .displayItems((parameters, output) -> {
                for (Medicine medicine : Medicine.values()) {
                    output.accept(of(medicine));
                }
                for (Garment garment : Garment.values()) {
                    output.accept(of(garment));
                }
                for (SurvivalItems.Entry entry : SURVIVAL) {
                    output.accept(entry.item().get());
                }
            })
            .build());

    private ModItems() {
    }

    public static Item of(Medicine medicine) {
        return MEDICINES.get(medicine).get();
    }

    public static Item of(Garment garment) {
        return CLOTHES.get(garment).get();
    }
}
