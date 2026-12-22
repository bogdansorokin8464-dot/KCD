package com.zimovka;

import com.zimovka.clothing.Wardrobe;
import com.zimovka.command.ZimovkaCommand;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.config.ZimovkaConfig;
import com.zimovka.health.PlayerHealth;
import com.zimovka.network.ZimovkaNetwork;
import com.zimovka.registry.ModItems;
import com.zimovka.registry.ModMenus;
import com.zimovka.registry.ModSounds;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Survival in winter for Minecraft 1.20.1: diseases, remedies and a survivalist HUD on top of Cold Sweat. */
@Mod(ZimovkaMod.MOD_ID)
public class ZimovkaMod {
    public static final String MOD_ID = "zimovka";

    public ZimovkaMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModMenus.MENUS.register(modBus);
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.register(PlayerHealth.class);
            event.register(Wardrobe.class);
        });
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ZimovkaNetwork::register));
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> ZimovkaCommand.register(event.getDispatcher()));

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ZimovkaConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ZimovkaClientConfig.SPEC);
    }
}
