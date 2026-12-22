package com.zimovka.clothing;

import com.zimovka.item.ClothingItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;

/** What a player wears under the armor: underwear and clothing for each part of the body. */
public class Wardrobe {
    /** The parts of the body from the head down. */
    private static final EquipmentSlot[] PARTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    public static final int SIZE = ClothingLayer.values().length * PARTS.length;

    private final Slots items = new Slots();
    /** Whether the clients are yet to hear of a change. */
    private boolean changed;
    /** Cold Sweat's last count of the cold insulation: everything worn, and these clothes alone. */
    private double insulation;
    private double ownInsulation;

    /** Rows of the parts of the body, from the head down. */
    public static int row(EquipmentSlot part) {
        return 3 - part.getIndex();
    }

    public static EquipmentSlot part(int row) {
        return PARTS[row];
    }

    public static int index(ClothingLayer layer, EquipmentSlot part) {
        return layer.ordinal() * PARTS.length + row(part);
    }

    /** The part of the body of a slot of the wardrobe. */
    public static EquipmentSlot partOf(int slot) {
        return PARTS[slot % PARTS.length];
    }

    /**
     * Whether this can be worn under the armor on that part of the body: the clothes of this mod, any
     * armor, and what other mods declare as worn there. Not elytra, pumpkins or heads.
     */
    public static boolean fits(ItemStack stack, EquipmentSlot part) {
        if (stack.getItem() instanceof ClothingItem clothing) {
            return clothing.garment().part() == part;
        }
        EquipmentSlot declared = stack.getEquipmentSlot();
        if (declared != null) {
            return declared == part;
        }
        return stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == part;
    }

    public ItemStack get(ClothingLayer layer, EquipmentSlot part) {
        return items.getStackInSlot(index(layer, part));
    }

    public void set(ClothingLayer layer, EquipmentSlot part, ItemStack stack) {
        items.setStackInSlot(index(layer, part), stack);
    }

    /** The slots, in the order of {@link Garment}. */
    public IItemHandlerModifiable items() {
        return items;
    }

    /** For changes inside an item, which the slots do not notice. */
    public void markChanged() {
        changed = true;
    }

    /** Whether something changed since the last call. */
    public boolean takeChanged() {
        boolean was = changed;
        changed = false;
        return was;
    }

    public void recordInsulation(double total, double own) {
        insulation = total;
        ownInsulation = own;
    }

    /** The cold insulation of armor and whatever else is worn besides these clothes. */
    public double otherInsulation() {
        return Math.max(0, insulation - ownInsulation);
    }

    /** All the cold insulation Cold Sweat last counted. */
    public double insulation() {
        return insulation;
    }

    public CompoundTag save() {
        return items.serializeNBT();
    }

    public void load(CompoundTag tag) {
        items.deserializeNBT(tag);
        changed = true;
    }

    private class Slots extends ItemStackHandler {
        Slots() {
            super(SIZE);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return fits(stack, partOf(slot));
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed = true;
        }
    }
}
