package com.zimovka.health;

import com.zimovka.ZimovkaMod;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.config.ZimovkaConfig;
import com.zimovka.network.ZimovkaNetwork;
import com.zimovka.registry.ModTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Connects the rules of {@link HealthLogic} to what happens in the game. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
public final class HealthEvents {
    private static final ResourceLocation CAPABILITY_ID = new ResourceLocation(ZimovkaMod.MOD_ID, "health");

    private HealthEvents() {
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            HealthCapability.Provider provider = new HealthCapability.Provider();
            event.addCapability(CAPABILITY_ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            second(player);
        }
    }

    /** One second of a player's health. */
    public static void second(ServerPlayer player) {
        PlayerHealth health = HealthCapability.of(player);
        if (health == null || !player.isAlive()) {
            return;
        }
        boolean peaceful = player.level().getDifficulty() == Difficulty.PEACEFUL;
        if (peaceful || !ZimovkaConfig.DISEASES.get()) {
            health.cureAll();
        }
        if (player.isCreative() || player.isSpectator()) {
            // Illness waits while the player is out of survival.
            Symptoms.clear(player);
        } else {
            if (!peaceful && ZimovkaConfig.DISEASES.get()) {
                Environment environment = EnvironmentSensor.sense(player, health);
                HealthLogic.tick(health, environment, ZimovkaConfig.rules(), player.getRandom(), new Notifier(player, health));
            }
            SymptomProfile profile = SymptomProfile.of(health);
            Symptoms.apply(player, profile);
            Symptoms.second(player, health, profile);
        }
        ZimovkaNetwork.sync(player, health);
    }

    public static void useMedicine(ServerPlayer player, Medicine medicine) {
        PlayerHealth health = HealthCapability.of(player);
        if (health == null) {
            return;
        }
        HealthLogic.takeMedicine(health, medicine, new Notifier(player, health));
        if (medicine == Medicine.BANDAGE) {
            player.heal(4);
        }
        if (medicine == Medicine.HERBAL_TEA) {
            ColdSweatBridge.warm(player, 30);
        }
        Symptoms.apply(player, SymptomProfile.of(health));
        ZimovkaNetwork.sync(player, health);
    }

    @SubscribeEvent
    public static void wound(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0 || !canFallIll(player)) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        PlayerHealth health = HealthCapability.of(player);
        if (attacker != null && health != null && attacker.getType().is(ModTags.INFECTIOUS)) {
            HealthLogic.tryInfect(health, ZimovkaConfig.INFECTION_CHANCE.get().floatValue(), player.getRandom(),
                    new Notifier(player, health));
        }
    }

    @SubscribeEvent
    public static void eat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !canFallIll(player)) {
            return;
        }
        ItemStack food = event.getItem();
        float chance = food.is(ModTags.SPOILED_FOOD) ? ZimovkaConfig.SPOILED_FOOD_CHANCE.get().floatValue()
                : food.is(ModTags.RAW_FOOD) ? ZimovkaConfig.RAW_FOOD_CHANCE.get().floatValue() : 0;
        PlayerHealth health = HealthCapability.of(player);
        if (chance > 0 && health != null) {
            HealthLogic.tryPoison(health, chance, player.getRandom(), new Notifier(player, health));
        }
    }

    private static boolean canFallIll(ServerPlayer player) {
        return ZimovkaConfig.DISEASES.get() && !player.isCreative() && !player.isSpectator()
                && player.level().getDifficulty() != Difficulty.PEACEFUL;
    }

    @SubscribeEvent
    public static void wakeUp(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.wakeImmediately() || !player.isSleepingLongEnough()) {
            return;
        }
        PlayerHealth health = HealthCapability.of(player);
        if (health != null) {
            health.setRested(HealthLogic.REST_SECONDS);
            health.setImmunity(health.immunity() + 20);
        }
    }

    /** Sick and frozen hands dig slower; runs on both sides, so the client predicts it too. */
    @SubscribeEvent
    public static void digging(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        PlayerHealth health = HealthCapability.of(player);
        if (health != null && !player.isCreative()) {
            float mining = SymptomProfile.of(health).mining();
            if (mining != 1) {
                event.setNewSpeed(event.getNewSpeed() * mining);
            }
        }
    }

    @SubscribeEvent
    public static void healing(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PlayerHealth health = HealthCapability.of(player);
            if (health != null) {
                event.setAmount(event.getAmount() * SymptomProfile.of(health).healing());
            }
        }
    }

    /** Death cures everything; travelling back from the End keeps the diseases. */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            return;
        }
        event.getOriginal().reviveCaps();
        PlayerHealth old = HealthCapability.of(event.getOriginal());
        PlayerHealth copy = HealthCapability.of(event.getEntity());
        if (old != null && copy != null) {
            copy.load(old.save());
        }
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }

    private static void sync(Player player) {
        if (player instanceof ServerPlayer server) {
            PlayerHealth health = HealthCapability.of(server);
            if (health != null) {
                ZimovkaNetwork.sync(server, health);
            }
        }
    }
}
