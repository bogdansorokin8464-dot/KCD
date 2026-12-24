package com.zimovka.menu;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

/** Switches between the inventory and its tabs, keeping what the pointer carries. */
public final class TabSwitch {
    @FunctionalInterface
    public interface Factory {
        AbstractContainerMenu create(int id, Inventory inventory);
    }

    private TabSwitch() {
    }

    public static void open(ServerPlayer player, Factory factory, Component title) {
        AbstractContainerMenu current = player.containerMenu;
        if (!player.isAlive() || player.isSpectator()
                || current != player.inventoryMenu && !(current instanceof InventoryTab)) {
            return;
        }
        ItemStack carried = current.getCarried();
        current.setCarried(ItemStack.EMPTY);
        NetworkHooks.openScreen(player, new SimpleMenuProvider((id, inventory, opener) -> {
            AbstractContainerMenu menu = factory.create(id, inventory);
            menu.setCarried(carried);
            return menu;
        }, title));
    }
}
