package com.zimovka.clothing;

import net.minecraft.world.entity.EquipmentSlot;

import javax.annotation.Nullable;

/**
 * A part of the body that clothing covers. Four of them have an armor slot of the same name;
 * the hands have none: nothing of the vanilla armor goes there, only gloves and mittens.
 */
public enum BodyPart {
    HEAD(EquipmentSlot.HEAD),
    CHEST(EquipmentSlot.CHEST),
    LEGS(EquipmentSlot.LEGS),
    FEET(EquipmentSlot.FEET),
    HANDS(null);

    private final EquipmentSlot slot;

    BodyPart(@Nullable EquipmentSlot slot) {
        this.slot = slot;
    }

    /** The armor slot over this part, or null for the hands: there is none. */
    @Nullable
    public EquipmentSlot slot() {
        return slot;
    }

    /** The part an armor slot belongs to; null for the hands in hand slots and similar. */
    @Nullable
    public static BodyPart of(EquipmentSlot slot) {
        for (BodyPart part : values()) {
            if (part.slot == slot) {
                return part;
            }
        }
        return null;
    }
}
