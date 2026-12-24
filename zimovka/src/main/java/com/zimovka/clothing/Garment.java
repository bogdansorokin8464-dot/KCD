package com.zimovka.clothing;

import net.minecraft.world.entity.EquipmentSlot;

import java.util.List;
import java.util.Locale;

/**
 * Everything that is worn under the armor. The first eight are the usual garment of each
 * wardrobe cell, in the order of {@link Wardrobe} slots; the rest share those cells, so a
 * cell holds one garment at a time, whichever it was dressed with.
 */
public enum Garment {
    BALACLAVA(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    STRIPED_SHIRT(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    LONG_JOHNS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    WOOL_SOCKS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    USHANKA(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    SWEATER(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    PADDED_TROUSERS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    FELT_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    SUN_GLASS(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    FILTER_MASK(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    WATERPROOF_CLOAK(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    KNIT_CAP(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FLANNEL_SHIRT(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    FUR_HOOD(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    WINTER_COAT(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    SNOW_PANTS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    WINTER_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    // Underwear wave 2: head
    NIGHTCAP(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FISHERMAN_BEANIE(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    TRAIN_CONDUCTOR_CAP(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    COSSACK_HAT(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    SAILOR_CAP(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    BAKLAVA_LIGHT(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FUR_TRAPPER_HAT(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    WOOL_HELMET_LINER(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    SKI_MASK_KNIT(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    PILOT_CAP(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FLAT_CAP_WARM(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    BANDANA_WINTER(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    // Underwear wave 2: chest
    THERMAL_UNDERSHIRT(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    HENLEY_SHIRT(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    WOOL_VEST(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    BATHROBE(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    TOWEL_ROBE(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    FLANNEL_VEST(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    QUILTED_VEST_LINER(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    COTTON_TURTLENECK(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    SUMMER_UNDERSHIRT(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    FISHNET_THERMAL(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    LONG_SLEEVE_TEE(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    WOOL_CARDIGAN_LIGHT(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    // Underwear wave 2: legs
    THERMAL_LEGGINGS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    FLEECE_PANTS_LINER(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    SILK_LONG_JOHNS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    WOOL_TIGHTS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    BICYCLE_SHORTS_THERMAL(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    LONG_EVENING_PANTS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    FISHERMAN_WADERS_LINER(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    KNITTED_LEGGINGS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    WINTER_PAJAMA_PANTS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    SHEPHERD_WRAP_LEGS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    OVERSIZED_SWEATPANTS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    HUNTING_THERMAL_PANTS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    // Underwear wave 2: feet
    WOOL_SOCKS_LONG(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    SILK_SOCKS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    THICK_SOCKS_LINER(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    SHEEP_WOOL_STOCKINGS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    KNITTED_SOCKS_PINK(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    FELT_INSOLES_SOCKS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    TERRY_SOCKS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    TIGHT_SOCKS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    WARM_SLIPPERS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    THERMAL_BOOT_COVERS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    // Clothing wave 2: head
    CANADIAN_HAT(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    DEER_FUR_HAT(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    MOUNTAINEER_HELMET_LINER(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    SIBERIAN_FUR_HAT(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    LEATHER_FLIGHT_HELMET(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    ARCTIC_SHAPKA(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    WOLF_FUR_USHANKA(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    DUCK_HUNTER_CAP(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    WINTER_SPORTS_HELMET(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    HARE_FUR_EARFLAPS(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    GOAT_WOOL_HAT(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    SHEEP_FUR_BALACLAVA(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    // Clothing wave 2: chest
    PARKA(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    DOWN_JACKET(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    LEATHER_COAT(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    SHEEPSKIN_COAT(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    QUILTED_JACKET(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    FUR_COAT(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    WOOL_GREATCOAT(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    MOUNTAIN_JACKET(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    FISHERMAN_JACKET(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    HUNTING_JACKET(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    SWEDISH_PARKA(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    ARCTIC_SHELL_JACKET(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    // Clothing wave 2: legs
    FUR_TROUSERS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    LEATHER_TROUSERS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    WINTER_JEANS_LINED(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    MOUNTAIN_PANTS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    FISHERMAN_WADERS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    SKI_PANTS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    SAILOR_TROUSERS_WARM(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    HUNTER_LEATHER_PANTS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    SHEPHERD_FELT_PANTS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    ARCTIC_BIB_OVERALLS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    // Clothing wave 2: feet
    ARCTIC_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    DEER_LEATHER_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    RUBBER_WINTER_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    MOUNTAIN_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    FISHERMAN_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    SKI_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    FUR_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    HUNTING_BOOTS_WARM(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    SHEEPSKIN_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    WINTER_SNEAKERS(ClothingLayer.CLOTHING, EquipmentSlot.FEET);

    /** The eight cells of the wardrobe, in slot order; every garment belongs to one of them. */
    public static final List<Garment> SLOTS = List.of(BALACLAVA, STRIPED_SHIRT, LONG_JOHNS, WOOL_SOCKS,
            USHANKA, SWEATER, PADDED_TROUSERS, FELT_BOOTS);

    private final ClothingLayer layer;
    private final EquipmentSlot part;

    Garment(ClothingLayer layer, EquipmentSlot part) {
        this.layer = layer;
        this.part = part;
    }

    public ClothingLayer layer() {
        return layer;
    }

    /** The part of the body it covers, named after the armor worn there. */
    public EquipmentSlot part() {
        return part;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The wardrobe cell this garment is worn in. */
    public int slotIndex() {
        return Wardrobe.index(layer, part);
    }

    /** The usual garment of a wardrobe cell, whose silhouette the empty slot shows. */
    public static Garment slot(ClothingLayer layer, EquipmentSlot part) {
        for (Garment garment : SLOTS) {
            if (garment.layer == layer && garment.part == part) {
                return garment;
            }
        }
        throw new IllegalArgumentException("no garment for " + layer + " " + part);
    }
}
