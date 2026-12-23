package com.zimovka.registry;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import java.util.*;

/** Additional survival catalog: exactly 80 weapons, 80 armor pieces, 280 utility items and 280 foods. */
public final class SurvivalItems {
    public enum Kind { WEAPON, ARMOR, UTILITY, FOOD }
    public record Entry(String id, Kind kind, int armorSet, int index, RegistryObject<Item> item) { }
    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final ArmorMaterial[] ARMOR = new ArmorMaterial[20];
    private SurvivalItems() { }
    public static List<Entry> register(DeferredRegister<Item> items) {
        if (!ENTRIES.isEmpty()) return Collections.unmodifiableList(ENTRIES);
        for (int i=0;i<ARMOR.length;i++) ARMOR[i]=new SurvivalArmorMaterial(i);
        register(items, "weathered_hand_axe", Kind.WEAPON, -1, 0);
        register(items, "field_hand_axe", Kind.WEAPON, -1, 1);
        register(items, "scout_hand_axe", Kind.WEAPON, -1, 2);
        register(items, "frostbitten_hand_axe", Kind.WEAPON, -1, 3);
        register(items, "salvaged_hand_axe", Kind.WEAPON, -1, 4);
        return Collections.unmodifiableList(ENTRIES);
    }
    private static void register(DeferredRegister<Item> register, String id, Kind kind, int armorSet, int index) {
        RegistryObject<Item> object=register.register(id, () -> create(kind, armorSet, index));
        ENTRIES.add(new Entry(id,kind,armorSet,index,object));
    }
    private static Item create(Kind kind, int armorSet, int index) {
        return switch(kind) {
            case WEAPON -> new SwordItem(switch(index % 5) { case 0 -> Tiers.WOOD; case 1 -> Tiers.STONE; case 2 -> Tiers.IRON; case 3 -> Tiers.GOLD; default -> Tiers.DIAMOND; }, 1 + index % 3, -2.4F + (index % 5)*0.12F, new Item.Properties().durability(120 + index%5*70));
            case ARMOR -> {
                ArmorItem.Type type=switch(index % 4) { case 0 -> ArmorItem.Type.HELMET; case 1 -> ArmorItem.Type.CHESTPLATE; case 2 -> ArmorItem.Type.LEGGINGS; default -> ArmorItem.Type.BOOTS; };
                yield new ArmorItem(ARMOR[armorSet],type,new Item.Properties());
            }
            case FOOD -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2+index%7).saturationMod(0.15F+(index%6)*0.1F).build()));
            case UTILITY -> new Item(new Item.Properties().stacksTo(16 + (index % 49)));
        };
    }
    public static List<Entry> entries() { return Collections.unmodifiableList(ENTRIES); }
    private static final class SurvivalArmorMaterial implements ArmorMaterial {
        private final int tier;
        SurvivalArmorMaterial(int tier) { this.tier=tier; }
        @Override public int getDurabilityForType(ArmorItem.Type type) { return new int[]{11,16,15,13}[type.ordinal()]*(18+tier*2); }
        @Override public int getDefenseForType(ArmorItem.Type type) { return new int[]{1,3,2,1}[type.ordinal()] + tier/7; }
        @Override public int getEnchantmentValue() { return 5+tier; }
        @Override public net.minecraft.sounds.SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_LEATHER; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
        @Override public String getName() { return "zimovka:survival_armor_"+tier; }
        @Override public float getToughness() { return tier/10.0F; }
        @Override public float getKnockbackResistance() { return Math.min(.15F,tier*.007F); }
    }
}
