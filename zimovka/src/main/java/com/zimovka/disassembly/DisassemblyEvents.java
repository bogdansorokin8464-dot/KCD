package com.zimovka.disassembly;

import com.zimovka.ZimovkaMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class DisassemblyEvents {
    private DisassemblyEvents() {
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player
                && player.containerMenu instanceof DisassemblyMenu menu) {
            menu.serverTick(player);
        }
    }

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(SalvageRules.INSTANCE);
    }

    /** Recipes and tags change together when data packs are reloaded. */
    @SubscribeEvent
    public static void tags(TagsUpdatedEvent event) {
        RecipeIndex.invalidate();
    }
}
