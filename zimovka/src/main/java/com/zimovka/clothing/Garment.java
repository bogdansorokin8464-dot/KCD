package com.zimovka.clothing;

import java.util.List;
import java.util.Locale;

/**
 * Everything that is worn under the armor. {@link #SLOTS} holds the usual garment of each
 * wardrobe cell, in the order of {@link Wardrobe} slots; the rest share those cells, so a
 * cell holds one garment at a time, whichever it was dressed with.
 */
public enum Garment {
    BALACLAVA(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    STRIPED_SHIRT(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    LONG_JOHNS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    WOOL_SOCKS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    USHANKA(ClothingLayer.CLOTHING, BodyPart.HEAD),
    SWEATER(ClothingLayer.CLOTHING, BodyPart.CHEST),
    PADDED_TROUSERS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    FELT_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    SUN_GLASS(ClothingLayer.CLOTHING, BodyPart.HEAD),
    FILTER_MASK(ClothingLayer.CLOTHING, BodyPart.HEAD),
    WATERPROOF_CLOAK(ClothingLayer.CLOTHING, BodyPart.CHEST),
    KNIT_CAP(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    FLANNEL_SHIRT(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    FUR_HOOD(ClothingLayer.CLOTHING, BodyPart.HEAD),
    WINTER_COAT(ClothingLayer.CLOTHING, BodyPart.CHEST),
    SNOW_PANTS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    WINTER_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    // Underwear wave 2: head
    NIGHTCAP(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    FISHERMAN_BEANIE(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    TRAIN_CONDUCTOR_CAP(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    COSSACK_HAT(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    SAILOR_CAP(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    BAKLAVA_LIGHT(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    FUR_TRAPPER_HAT(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    WOOL_HELMET_LINER(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    SKI_MASK_KNIT(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    PILOT_CAP(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    FLAT_CAP_WARM(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    BANDANA_WINTER(ClothingLayer.UNDERWEAR, BodyPart.HEAD),
    // Underwear wave 2: chest
    THERMAL_UNDERSHIRT(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    HENLEY_SHIRT(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    WOOL_VEST(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    BATHROBE(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    TOWEL_ROBE(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    FLANNEL_VEST(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    QUILTED_VEST_LINER(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    COTTON_TURTLENECK(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    SUMMER_UNDERSHIRT(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    FISHNET_THERMAL(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    LONG_SLEEVE_TEE(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    WOOL_CARDIGAN_LIGHT(ClothingLayer.UNDERWEAR, BodyPart.CHEST),
    // Underwear wave 2: legs
    THERMAL_LEGGINGS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    FLEECE_PANTS_LINER(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    SILK_LONG_JOHNS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    WOOL_TIGHTS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    BICYCLE_SHORTS_THERMAL(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    LONG_EVENING_PANTS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    FISHERMAN_WADERS_LINER(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    KNITTED_LEGGINGS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    WINTER_PAJAMA_PANTS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    SHEPHERD_WRAP_LEGS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    OVERSIZED_SWEATPANTS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    HUNTING_THERMAL_PANTS(ClothingLayer.UNDERWEAR, BodyPart.LEGS),
    // Underwear wave 2: feet
    WOOL_SOCKS_LONG(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    SILK_SOCKS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    THICK_SOCKS_LINER(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    SHEEP_WOOL_STOCKINGS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    KNITTED_SOCKS_PINK(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    FELT_INSOLES_SOCKS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    TERRY_SOCKS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    TIGHT_SOCKS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    WARM_SLIPPERS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    THERMAL_BOOT_COVERS(ClothingLayer.UNDERWEAR, BodyPart.FEET),
    // Clothing wave 2: head
    CANADIAN_HAT(ClothingLayer.CLOTHING, BodyPart.HEAD),
    DEER_FUR_HAT(ClothingLayer.CLOTHING, BodyPart.HEAD),
    MOUNTAINEER_HELMET_LINER(ClothingLayer.CLOTHING, BodyPart.HEAD),
    SIBERIAN_FUR_HAT(ClothingLayer.CLOTHING, BodyPart.HEAD),
    LEATHER_FLIGHT_HELMET(ClothingLayer.CLOTHING, BodyPart.HEAD),
    ARCTIC_SHAPKA(ClothingLayer.CLOTHING, BodyPart.HEAD),
    WOLF_FUR_USHANKA(ClothingLayer.CLOTHING, BodyPart.HEAD),
    DUCK_HUNTER_CAP(ClothingLayer.CLOTHING, BodyPart.HEAD),
    WINTER_SPORTS_HELMET(ClothingLayer.CLOTHING, BodyPart.HEAD),
    HARE_FUR_EARFLAPS(ClothingLayer.CLOTHING, BodyPart.HEAD),
    GOAT_WOOL_HAT(ClothingLayer.CLOTHING, BodyPart.HEAD),
    SHEEP_FUR_BALACLAVA(ClothingLayer.CLOTHING, BodyPart.HEAD),
    // Clothing wave 2: chest
    PARKA(ClothingLayer.CLOTHING, BodyPart.CHEST),
    DOWN_JACKET(ClothingLayer.CLOTHING, BodyPart.CHEST),
    LEATHER_COAT(ClothingLayer.CLOTHING, BodyPart.CHEST),
    SHEEPSKIN_COAT(ClothingLayer.CLOTHING, BodyPart.CHEST),
    QUILTED_JACKET(ClothingLayer.CLOTHING, BodyPart.CHEST),
    FUR_COAT(ClothingLayer.CLOTHING, BodyPart.CHEST),
    WOOL_GREATCOAT(ClothingLayer.CLOTHING, BodyPart.CHEST),
    MOUNTAIN_JACKET(ClothingLayer.CLOTHING, BodyPart.CHEST),
    FISHERMAN_JACKET(ClothingLayer.CLOTHING, BodyPart.CHEST),
    HUNTING_JACKET(ClothingLayer.CLOTHING, BodyPart.CHEST),
    SWEDISH_PARKA(ClothingLayer.CLOTHING, BodyPart.CHEST),
    ARCTIC_SHELL_JACKET(ClothingLayer.CLOTHING, BodyPart.CHEST),
    // Clothing wave 2: legs
    FUR_TROUSERS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    LEATHER_TROUSERS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    WINTER_JEANS_LINED(ClothingLayer.CLOTHING, BodyPart.LEGS),
    MOUNTAIN_PANTS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    FISHERMAN_WADERS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    SKI_PANTS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    SAILOR_TROUSERS_WARM(ClothingLayer.CLOTHING, BodyPart.LEGS),
    HUNTER_LEATHER_PANTS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    SHEPHERD_FELT_PANTS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    ARCTIC_BIB_OVERALLS(ClothingLayer.CLOTHING, BodyPart.LEGS),
    // Clothing wave 2: feet
    ARCTIC_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    DEER_LEATHER_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    RUBBER_WINTER_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    MOUNTAIN_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    FISHERMAN_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    SKI_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    FUR_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    HUNTING_BOOTS_WARM(ClothingLayer.CLOTHING, BodyPart.FEET),
    SHEEPSKIN_BOOTS(ClothingLayer.CLOTHING, BodyPart.FEET),
    WINTER_SNEAKERS(ClothingLayer.CLOTHING, BodyPart.FEET),
    // Hands: mittens and gloves of both layers.
    KNITTED_MITTENS(ClothingLayer.UNDERWEAR, BodyPart.HANDS),
    WOOL_GLOVES(ClothingLayer.UNDERWEAR, BodyPart.HANDS),
    FLEECE_GLOVES(ClothingLayer.UNDERWEAR, BodyPart.HANDS),
    THERMAL_GLOVES(ClothingLayer.UNDERWEAR, BodyPart.HANDS),
    SILK_GLOVES(ClothingLayer.UNDERWEAR, BodyPart.HANDS),
    COTTON_GLOVES(ClothingLayer.UNDERWEAR, BodyPart.HANDS),
    LEATHER_GLOVES(ClothingLayer.CLOTHING, BodyPart.HANDS),
    WINTER_GLOVES(ClothingLayer.CLOTHING, BodyPart.HANDS),
    SKI_GLOVES(ClothingLayer.CLOTHING, BodyPart.HANDS),
    FUR_MITTENS(ClothingLayer.CLOTHING, BodyPart.HANDS),
    SHEPHERD_MITTENS(ClothingLayer.CLOTHING, BodyPart.HANDS),
    HUNTER_GLOVES(ClothingLayer.CLOTHING, BodyPart.HANDS);

    /** The ten cells of the wardrobe, in slot order; every garment belongs to one of them. */
    public static final List<Garment> SLOTS = List.of(BALACLAVA, STRIPED_SHIRT, LONG_JOHNS, WOOL_SOCKS, KNITTED_MITTENS,
            USHANKA, SWEATER, PADDED_TROUSERS, FELT_BOOTS, LEATHER_GLOVES);

    private final ClothingLayer layer;
    private final BodyPart part;

    Garment(ClothingLayer layer, BodyPart part) {
        this.layer = layer;
        this.part = part;
    }

    public ClothingLayer layer() {
        return layer;
    }

    /** The part of the body it covers. */
    public BodyPart part() {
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
    public static Garment slot(ClothingLayer layer, BodyPart part) {
        for (Garment garment : SLOTS) {
            if (garment.layer == layer && garment.part == part) {
                return garment;
            }
        }
        throw new IllegalArgumentException("no garment for " + layer + " " + part);
    }
}
