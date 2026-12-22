package com.zimovka.registry;

import com.zimovka.ZimovkaMod;
import com.zimovka.disassembly.DisassemblyMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES,
            ZimovkaMod.MOD_ID);

    public static final RegistryObject<MenuType<DisassemblyMenu>> DISASSEMBLY = MENUS.register("disassembly",
            () -> IForgeMenuType.create((id, inventory, data) -> new DisassemblyMenu(id, inventory)));

    private ModMenus() {
    }
}
