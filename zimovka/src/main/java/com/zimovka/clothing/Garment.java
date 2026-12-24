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
    BALACLAVA("balaclava", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    STRIPED_SHIRT("striped_shirt", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    LONG_JOHNS("long_johns", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    WOOL_SOCKS("wool_socks", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    USHANKA("ushanka", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    SWEATER("sweater", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    PADDED_TROUSERS("padded_trousers", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    FELT_BOOTS("felt_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    KNIT_CAP("knit_cap", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FLANNEL_SHIRT("flannel_shirt", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    FUR_HOOD("fur_hood", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    WINTER_COAT("winter_coat", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    SNOW_PANTS("snow_pants", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    WINTER_BOOTS("winter_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    // Underwear wave 2: head
    NIGHTCAP("nightcap", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FISHERMAN_BEANIE("fisherman_beanie", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    TRAIN_CONDUCTOR_CAP("train_conductor_cap", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    COSSACK_HAT("cossack_hat", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    SAILOR_CAP("sailor_cap", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    BAKLAVA_LIGHT("baklava_light", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FUR_TRAPPER_HAT("fur_trapper_hat", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    WOOL_HELMET_LINER("wool_helmet_liner", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    SKI_MASK_KNIT("ski_mask_knit", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    PILOT_CAP("pilot_cap", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    FLAT_CAP_WARM("flat_cap_warm", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    BANDANA_WINTER("bandana_winter", ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    // Underwear wave 2: chest
    THERMAL_UNDERSHIRT("thermal_undershirt", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    HENLEY_SHIRT("henley_shirt", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    WOOL_VEST("wool_vest", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    BATHROBE("bathrobe", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    TOWEL_ROBE("towel_robe", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    FLANNEL_VEST("flannel_vest", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    QUILTED_VEST_LINER("quilted_vest_liner", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    COTTON_TURTLENECK("cotton_turtleneck", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    SUMMER_UNDERSHIRT("summer_undershirt", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    FISHNET_THERMAL("fishnet_thermal", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    LONG_SLEEVE_TEE("long_sleeve_tee", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    WOOL_CARDIGAN_LIGHT("wool_cardigan_light", ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    // Underwear wave 2: legs
    THERMAL_LEGGINGS("thermal_leggings", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    FLEECE_PANTS_LINER("fleece_pants_liner", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    SILK_LONG_JOHNS("silk_long_johns", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    WOOL_TIGHTS("wool_tights", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    BICYCLE_SHORTS_THERMAL("bicycle_shorts_thermal", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    LONG_EVENING_PANTS("long_evening_pants", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    FISHERMAN_WADERS_LINER("fisherman_waders_liner", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    KNITTED_LEGGINGS("knitted_leggings", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    WINTER_PAJAMA_PANTS("winter_pajama_pants", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    SHEPHERD_WRAP_LEGS("shepherd_wrap_legs", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    OVERSIZED_SWEATPANTS("oversized_sweatpants", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    HUNTING_THERMAL_PANTS("hunting_thermal_pants", ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    // Underwear wave 2: feet
    WOOL_SOCKS_LONG("wool_socks_long", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    SILK_SOCKS("silk_socks", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    THICK_SOCKS_LINER("thick_socks_liner", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    SHEEP_WOOL_STOCKINGS("sheep_wool_stockings", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    KNITTED_SOCKS_PINK("knitted_socks_pink", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    FELT_INSOLES_SOCKS("felt_insoles_socks", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    TERRY_SOCKS("terry_socks", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    TIGHT_SOCKS("tight_socks", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    WARM_SLIPPERS("warm_slippers", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    THERMAL_BOOT_COVERS("thermal_boot_covers", ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    // Clothing wave 2: head
    CANADIAN_HAT("canadian_hat", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    DEER_FUR_HAT("deer_fur_hat", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    MOUNTAINEER_HELMET_LINER("mountaineer_helmet_liner", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    SIBERIAN_FUR_HAT("siberian_fur_hat", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    LEATHER_FLIGHT_HELMET("leather_flight_helmet", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    ARCTIC_SHAPKA("arctic_shapka", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    WOLF_FUR_USHANKA("wolf_fur_ushanka", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    DUCK_HUNTER_CAP("duck_hunter_cap", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    WINTER_SPORTS_HELMET("winter_sports_helmet", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    HARE_FUR_EARFLAPS("hare_fur_earflaps", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    GOAT_WOOL_HAT("goat_wool_hat", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    SHEEP_FUR_BALACLAVA("sheep_fur_balaclava", ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    // Clothing wave 2: chest
    PARKA("parka", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    DOWN_JACKET("down_jacket", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    LEATHER_COAT("leather_coat", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    SHEEPSKIN_COAT("sheepskin_coat", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    QUILTED_JACKET("quilted_jacket", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    FUR_COAT("fur_coat", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    WOOL_GREATCOAT("wool_greatcoat", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    MOUNTAIN_JACKET("mountain_jacket", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    FISHERMAN_JACKET("fisherman_jacket", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    HUNTING_JACKET("hunting_jacket", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    SWEDISH_PARKA("swedish_parka", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    ARCTIC_SHELL_JACKET("arctic_shell_jacket", ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    // Clothing wave 2: legs
    FUR_TROUSERS("fur_trousers", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    LEATHER_TROUSERS("leather_trousers", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    WINTER_JEANS_LINED("winter_jeans_lined", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    MOUNTAIN_PANTS("mountain_pants", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    FISHERMAN_WADERS("fisherman_waders", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    SKI_PANTS("ski_pants", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    SAILOR_TROUSERS_WARM("sailor_trousers_warm", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    HUNTER_LEATHER_PANTS("hunter_leather_pants", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    SHEPHERD_FELT_PANTS("shepherd_felt_pants", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    ARCTIC_BIB_OVERALLS("arctic_bib_overalls", ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    // Clothing wave 2: feet
    ARCTIC_BOOTS("arctic_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    DEER_LEATHER_BOOTS("deer_leather_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    RUBBER_WINTER_BOOTS("rubber_winter_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    MOUNTAIN_BOOTS("mountain_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    FISHERMAN_BOOTS("fisherman_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    SKI_BOOTS("ski_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    FUR_BOOTS("fur_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    HUNTING_BOOTS_WARM("hunting_boots_warm", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    SHEEPSKIN_BOOTS("sheepskin_boots", ClothingLayer.CLOTHING, EquipmentSlot.FEET),
    WINTER_SNEAKERS("winter_sneakers", ClothingLayer.CLOTHING, EquipmentSlot.FEET);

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
