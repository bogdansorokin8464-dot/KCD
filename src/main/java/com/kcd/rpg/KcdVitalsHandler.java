package com.kcd.rpg;

import com.kcd.KcdConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/**
 * Server-side logic for stamina, nourishment, energy and health.
 */
public final class KcdVitalsHandler {
    /** Fraction of the stamina cap that must be recovered before a winded character can sprint again. */
    private static final float WINDED_RECOVERY_FRACTION = 0.2F;
    /** Ticks without taking damage before the character counts as out of combat. */
    private static final int OUT_OF_COMBAT_TICKS = 30 * 20;

    private KcdVitalsHandler() {}

    /** Called once when a player joins the server. */
    public static void onLogin(ServerPlayer player) {
        KcdPlayerData data = KcdPlayerManager.get(player);
        float cap = DerivedStats.maxStamina(data, player);
        data.setStaminaCap(cap);
        data.setStamina(Math.min(data.getStamina(), cap));
        KcdPlayerManager.applyAttributes(player);
    }

    /** Called every server tick for every player. */
    public static void tick(ServerPlayer player) {
        KcdPlayerData data = KcdPlayerManager.get(player);
        neutralizeVanillaHunger(player, data);

        float cap = DerivedStats.maxStamina(data, player);
        data.setStaminaCap(cap);

        if (player.isCreative() || player.isSpectator()) {
            data.setStamina(cap);
            data.setWinded(false);
            return;
        }

        final float dt = 1.0F / 20.0F;
        boolean sleeping = player.isSleeping();

        // Nourishment and energy only drop while awake.
        if (!sleeping) {
            double decay = KcdConfig.nourishmentDecayPerSecond();
            if (player.isSprinting()) {
                decay += KcdConfig.nourishmentSprintDecayPerSecond();
            }
            data.addNourishment((float) (-decay * dt));
            data.addEnergy((float) (-KcdConfig.energyDecayPerSecond() * dt));
        }

        // Stamina: drain while active, regenerate after a short delay.
        float drain = 0.0F;
        if (!sleeping) {
            if (player.isSprinting()) {
                drain += (float) KcdConfig.sprintDrainPerSecond();
            }
            if (player.isSwimming()) {
                drain += (float) KcdConfig.swimDrainPerSecond();
            }
        }

        float stamina = data.getStamina();
        if (drain > 0.0F) {
            stamina -= drain * dt;
            data.setStaminaRegenDelay(KcdConfig.staminaRegenDelayTicks());
            if (stamina <= 0.0F) {
                stamina = 0.0F;
                data.setWinded(true);
            }
        } else if (data.getStaminaRegenDelay() > 0) {
            data.setStaminaRegenDelay(data.getStaminaRegenDelay() - 1);
        } else if (stamina < cap) {
            stamina = Math.min(cap, stamina + DerivedStats.staminaRegenPerSecond(data) * dt);
        }
        data.setStamina(Math.min(stamina, cap));

        if (data.isWinded()) {
            player.setSprinting(false);
            if (data.getStamina() >= cap * WINDED_RECOVERY_FRACTION) {
                data.setWinded(false);
            }
        }

        data.incrementTicksSinceHurt();

        // Starvation never kills: it stops at one health point, as in the original game.
        if (data.getNourishment() <= 0.0F
                && data.incrementStarvationTimer() >= KcdConfig.starvationIntervalTicks()) {
            data.resetStarvationTimer();
            if (player.getHealth() > 1.0F) {
                player.hurt(player.damageSources().starve(), (float) KcdConfig.starvationDamage());
            }
        }

        // Optional passive regeneration while out of combat, fed and rested.
        double regenPerMinute = KcdConfig.passiveHealthRegenPerMinute();
        if (regenPerMinute > 0.0
                && player.isHurt()
                && data.getTicksSinceHurt() >= OUT_OF_COMBAT_TICKS
                && !DerivedStats.isHungry(data)
                && !DerivedStats.isTired(data)
                && data.addHealthRegenProgress((float) (regenPerMinute / 60.0 * dt)) >= 1.0F) {
            data.addHealthRegenProgress(-1.0F);
            player.heal(1.0F);
        }
    }

    /** Applies the stamina cost of a jump. */
    public static void onJump(ServerPlayer player) {
        KcdPlayerData data = KcdPlayerManager.get(player);
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        float stamina = data.getStamina() - (float) KcdConfig.jumpCost();
        if (stamina <= 0.0F) {
            stamina = 0.0F;
            data.setWinded(true);
        }
        data.setStamina(stamina);
        data.setStaminaRegenDelay(KcdConfig.staminaRegenDelayTicks());
    }

    /** Called when the player wakes up from a bed. */
    public static void onWakeUp(ServerPlayer player) {
        KcdPlayerData data = KcdPlayerManager.get(player);
        data.addEnergy((float) KcdConfig.sleepEnergyRestore());
        data.setStaminaCap(DerivedStats.maxStamina(data, player));
        data.setStamina(data.getStaminaCap());
        data.setWinded(false);
        if (player.isHurt()) {
            player.heal(player.getMaxHealth());
        }
    }

    /**
     * Keeps the vanilla food bar out of the way. The mod has its own nourishment system, so the
     * vanilla one must neither starve the player nor grant regeneration or sprint penalties.
     *
     * <p>The food level is kept at 19 while the character can still eat and at 20 once full: vanilla
     * refuses to start eating at level 20, which is exactly the "you are full" rule of the original
     * game.
     */
    private static void neutralizeVanillaHunger(Player player, KcdPlayerData data) {
        FoodData food = player.getFoodData();
        food.setFoodLevel(data.getNourishment() >= KcdPlayerData.NOURISHMENT_OVEREATING ? 20 : 19);
        food.setSaturation(0.0F);
        food.setExhaustion(0.0F);
    }
}
