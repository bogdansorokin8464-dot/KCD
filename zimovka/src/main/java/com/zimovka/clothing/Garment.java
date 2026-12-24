package com.zimovka.clothing;

import net.minecraft.world.entity.EquipmentSlot;

import java.util.Locale;

/** Everything that is worn under the armor, in the order of the wardrobe's slots. */
public enum Garment {
    BALACLAVA(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD),
    STRIPED_SHIRT(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST),
    LONG_JOHNS(ClothingLayer.UNDERWEAR, EquipmentSlot.LEGS),
    WOOL_SOCKS(ClothingLayer.UNDERWEAR, EquipmentSlot.FEET),
    USHANKA(ClothingLayer.CLOTHING, EquipmentSlot.HEAD),
    SWEATER(ClothingLayer.CLOTHING, EquipmentSlot.CHEST),
    PADDED_TROUSERS(ClothingLayer.CLOTHING, EquipmentSlot.LEGS),
    FELT_BOOTS(ClothingLayer.CLOTHING, EquipmentSlot.FEET);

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
}
