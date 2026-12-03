package com.kcd.event;

import com.kcd.KcdConfig;
import com.kcd.KcdMod;
import com.kcd.command.KcdCommand;
import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import com.kcd.rpg.KcdVitalsHandler;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Core server-side event handlers: vitals ticking, synchronization and vanilla integration.
 */
@EventBusSubscriber(modid = KcdMod.MODID)
public final class KcdServerEvents {
    private KcdServerEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KcdVitalsHandler.tick(player);
            KcdPlayerManager.syncIfNeeded(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KcdVitalsHandler.onLogin(player);
            KcdPlayerManager.syncNow(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KcdVitalsHandler.onLogin(player);
            KcdPlayerManager.syncNow(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KcdPlayerManager.syncNow(player);
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KcdVitalsHandler.onJump(player);
        }
    }

    /** Tells a full character that they cannot eat. */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        ItemStack stack = event.getItemStack();
        FoodProperties food = stack.getFoodProperties(player);
        if (food == null || food.canAlwaysEat()) {
            return;
        }
        if (KcdPlayerManager.get(player).getNourishment() >= KcdPlayerData.NOURISHMENT_OVEREATING) {
            player.displayClientMessage(Component.translatable("kcd.message.full"), true);
        }
    }

    /** Vanilla food restores the mod's nourishment and heals instead of filling the vanilla food bar. */
    @SubscribeEvent
    public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack stack = event.getItem();
        FoodProperties food = stack.getFoodProperties(player);
        if (food == null) {
            return;
        }
        KcdPlayerData data = KcdPlayerManager.get(player);
        data.addNourishment(food.nutrition() * (float) KcdConfig.nourishmentPerFoodPoint());

        float heal = food.nutrition() * (float) KcdConfig.healPerFoodPoint();
        if (heal > 0.0F && player.isHurt()) {
            player.heal(heal);
        }
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KcdVitalsHandler.onWakeUp(player);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            KcdPlayerManager.get(player).resetTicksSinceHurt();
        }
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!KcdConfig.disableNaturalRegeneration()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (ServerLevel level : server.getAllLevels()) {
            level.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, server);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        KcdCommand.register(event.getDispatcher());
    }
}
