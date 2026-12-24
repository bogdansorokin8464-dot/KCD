package com.zimovka.health;

import com.zimovka.ZimovkaMod;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.config.ZimovkaConfig;
import com.zimovka.item.ClothingItem;
import com.zimovka.network.ZimovkaNetwork;
import com.zimovka.registry.ModTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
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
            hardship(player, health);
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
        if (medicine == Medicine.HERBAL_TEA || medicine == Medicine.HONEY_TEA) {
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
        if (health == null || attacker == null) {
            return;
        }
        // A solid blow from a creature opens the skin: it bleeds until it is bound or dries up.
        if (event.getAmount() >= 3) {
            health.setBleeding(Math.max(health.bleedingSeconds(), 45));
        }
        if (attacker.getType().is(ModTags.INFECTIOUS)) {
            HealthLogic.tryInfect(health, ZimovkaConfig.INFECTION_CHANCE.get().floatValue(), player.getRandom(),
                    new Notifier(player, health));
        }
    }

    /** A long fall sprains or breaks: the leg mends over time, sleep and bandages help it along. */
    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !canFallIll(player)) {
            return;
        }
        PlayerHealth health = HealthCapability.of(player);
        if (health == null) {
            return;
        }
        float distance = event.getDistance();
        if (distance >= 12) {
            health.setFracture(Math.max(health.fractureSeconds(), 180));
        } else if (distance >= 6) {
            health.setFracture(Math.max(health.fractureSeconds(), 60));
        }
    }

    /** What hardship does over a second, on top of the diseases themselves. */
    private static void hardship(ServerPlayer player, PlayerHealth health) {
        double temp = ColdSweatBridge.exposureTemp(player);
        // The body gets used to the cold it lives in, and forgets the habit in warmth.
        float acclimation = health.acclimation();
        if (temp <= -30) {
            acclimation += 0.0006F;
        } else if (temp > -10) {
            acclimation -= 0.0012F;
        }
        health.setAcclimation(acclimation);
        // Staying warm costs food.
        if (temp <= -50) {
            player.causeFoodExhaustion(0.02F);
        }
        if (health.bleedingSeconds() > 0 && (player.tickCount / 20) % 2 == 0) {
            player.hurt(player.damageSources().magic(), 0.5F);
        }
        if (health.fractureSeconds() > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1, true, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 45, 1, true, false, false));
        }
        Wardrobe wardrobe = ClothingCapability.of(player);
        if (wardrobe == null) {
            return;
        }
        // A part with nothing on it freezes first, whatever the rest is wearing.
        if (temp <= -60 && !ColdSweatBridge.coldProof(player)) {
            for (int row = 0; row < 4; row++) {
                EquipmentSlot part = Wardrobe.part(row);
                if (wardrobe.get(ClothingLayer.UNDERWEAR, part).isEmpty()
                        && wardrobe.get(ClothingLayer.CLOTHING, part).isEmpty()) {
                    health.setFrost(health.frost() + 0.4F);
                }
            }
        }
        // Sickness and deep cold wear the clothes out; only hardship wears them.
        if ((!health.cases().isEmpty() || temp <= -50) && player.tickCount % 200 == 0) {
            boolean worn = false;
            for (ClothingLayer layer : ClothingLayer.values()) {
                for (int row = 0; row < 4; row++) {
                    ItemStack stack = wardrobe.get(layer, Wardrobe.part(row));
                    if (stack.getItem() instanceof ClothingItem) {
                        worn |= ClothingItem.addWear(stack, 1);
                    }
                }
            }
            if (worn) {
                wardrobe.markChanged();
            }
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
            health.setFracture(Math.max(0, health.fractureSeconds() - 60));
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
