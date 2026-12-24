package com.zimovka.clothing;

import com.mojang.datafixers.util.Pair;
import com.zimovka.ZimovkaMod;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.item.ClothingItem;
import com.zimovka.menu.InventoryTab;
import com.zimovka.menu.TabSwitch;
import com.zimovka.registry.ModMenus;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/**
 * The clothing tab of the inventory: for each part of the body a slot of underwear, of clothing and
 * of armor, above the player's inventory. The server also tells how warm each layer is.
 */
public class ClothingMenu extends AbstractContainerMenu implements InventoryTab {
    public static final int ARMOR = Wardrobe.SIZE;
    private static final int INVENTORY = ARMOR + 4;
    private static final int HOTBAR = INVENTORY + 27;
    private static final int END = HOTBAR + 9;

    /** What the server tells: cold insulation of each layer times ten, and the share of cold held back. */
    public static final int UNDERWEAR_WARMTH = 0;
    public static final int CLOTHING_WARMTH = 1;
    public static final int ARMOR_WARMTH = 2;
    public static final int BLOCKED = 3;

    private final ContainerData warmth = new SimpleContainerData(4);
    private final Player owner;

    public ClothingMenu(int id, Inventory inventory) {
        super(ModMenus.CLOTHING.get(), id);
        owner = inventory.player;
        Wardrobe wardrobe = ClothingCapability.of(owner);
        IItemHandler items = wardrobe == null ? new ItemStackHandler(Wardrobe.SIZE) : wardrobe.items();
        for (Garment garment : Garment.SLOTS) {
            addSlot(new GarmentSlot(items, garment, slotX(garment.layer().ordinal()), slotY(Wardrobe.row(garment.part()))));
        }
        for (BodyPart part : BodyPart.values()) {
            if (part.slot() != null) {
                addSlot(new ArmorSlot(inventory, part.slot(), slotX(2), slotY(part.ordinal())));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + 18 * column, 102 + 18 * row));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + 18 * column, 160));
        }
        addDataSlots(warmth);
    }

    /** Columns of the layers, from the skin outwards: underwear, clothing, armor. */
    public static int slotX(int column) {
        return 8 + 18 * column;
    }

    public static int slotY(int row) {
        return 8 + 18 * row;
    }

    /** Switches the player from the inventory or another tab to this one. */
    public static void open(ServerPlayer player) {
        TabSwitch.open(player, ClothingMenu::new, Component.translatable("container.zimovka.clothing"));
    }

    public int warmth(int value) {
        return warmth.get(value);
    }

    @Override
    public void broadcastChanges() {
        if (owner instanceof ServerPlayer) {
            countWarmth();
        }
        super.broadcastChanges();
    }

    /** The clothes as they are now; armor and the rest as Cold Sweat last counted them. */
    private void countWarmth() {
        Wardrobe wardrobe = ClothingCapability.of(owner);
        if (wardrobe == null) {
            return;
        }
        double underwear = ColdSweatBridge.coldInsulation(owner, wardrobe, ClothingLayer.UNDERWEAR);
        double clothing = ColdSweatBridge.coldInsulation(owner, wardrobe, ClothingLayer.CLOTHING);
        double other = wardrobe.otherInsulation();
        warmth.set(UNDERWEAR_WARMTH, (int) Math.round(underwear * 10));
        warmth.set(CLOTHING_WARMTH, (int) Math.round(clothing * 10));
        warmth.set(ARMOR_WARMTH, (int) Math.round(other * 10));
        warmth.set(BLOCKED, (int) Math.round(ColdSweatBridge.coldBlocked(underwear + clothing + other) * 100));
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isSpectator();
    }

    /** Shift-click: clothes and armor are put on, anything else goes between inventory and hotbar. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < INVENTORY ? moveItemStackTo(stack, INVENTORY, END, false)
                : wear(stack) || (index < HOTBAR ? moveItemStackTo(stack, HOTBAR, END, false)
                : moveItemStackTo(stack, INVENTORY, HOTBAR, false));
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    /**
     * The clothes of this mod go into their own layer, or else the other one. Armor goes into the armor
     * slot; only when that is taken does it go under it, into the clothing and then the underwear.
     */
    private boolean wear(ItemStack stack) {
        if (stack.getItem() instanceof ClothingItem clothing) {
            Garment garment = clothing.garment();
            ClothingLayer other = garment.layer() == ClothingLayer.UNDERWEAR ? ClothingLayer.CLOTHING
                    : ClothingLayer.UNDERWEAR;
            return into(stack, Wardrobe.index(garment.layer(), garment.part()))
                    || into(stack, Wardrobe.index(other, garment.part()));
        }
        EquipmentSlot part = Mob.getEquipmentSlotForItem(stack);
        if (part.getType() != EquipmentSlot.Type.ARMOR) {
            return false;
        }
        BodyPart worn = BodyPart.of(part);
        if (worn == null) {
            return false;
        }
        return into(stack, ARMOR + worn.ordinal())
                || into(stack, Wardrobe.index(ClothingLayer.CLOTHING, worn))
                || into(stack, Wardrobe.index(ClothingLayer.UNDERWEAR, worn));
    }

    private boolean into(ItemStack stack, int index) {
        Slot slot = slots.get(index);
        return !slot.hasItem() && slot.mayPlace(stack) && moveItemStackTo(stack, index, index + 1, false);
    }

    /** A slot under the armor, with the silhouette of its usual garment while empty. */
    private static class GarmentSlot extends SlotItemHandler {
        private final Pair<ResourceLocation, ResourceLocation> silhouette;

        GarmentSlot(IItemHandler items, Garment garment, int x, int y) {
            super(items, garment.slotIndex(), x, y);
            silhouette = Pair.of(InventoryMenu.BLOCK_ATLAS,
                    new ResourceLocation(ZimovkaMod.MOD_ID, "item/empty_slot_" + garment.id()));
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return silhouette;
        }
    }

    /** An armor slot that behaves as in the vanilla inventory. */
    private class ArmorSlot extends Slot {
        private final EquipmentSlot part;

        ArmorSlot(Inventory inventory, EquipmentSlot part, int x, int y) {
            super(inventory, 36 + part.getIndex(), x, y);
            this.part = part;
        }

        @Override
        public void setByPlayer(ItemStack stack) {
            if (Equipable.get(stack) != null) {
                owner.onEquipItem(part, getItem(), stack);
            }
            super.setByPlayer(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.canEquip(part, owner);
        }

        @Override
        public boolean mayPickup(Player player) {
            ItemStack stack = getItem();
            return (stack.isEmpty() || player.isCreative() || !EnchantmentHelper.hasBindingCurse(stack))
                    && super.mayPickup(player);
        }

        @Override
        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
            return Pair.of(InventoryMenu.BLOCK_ATLAS, switch (part) {
                case HEAD -> InventoryMenu.EMPTY_ARMOR_SLOT_HELMET;
                case CHEST -> InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE;
                case LEGS -> InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS;
                default -> InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS;
            });
        }
    }
}
