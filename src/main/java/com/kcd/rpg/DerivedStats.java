package com.kcd.rpg;

import com.kcd.KcdConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Values derived from stats, skills and equipment. Pure functions without side effects, usable on
 * both sides.
 */
public final class DerivedStats {
    /** Nourishment below this value makes the character hungry. */
    public static final float HUNGRY_THRESHOLD = 50.0F;
    /** Energy below this value makes the character tired. */
    public static final float TIRED_THRESHOLD = 25.0F;

    /** Charisma of a character who wears no visible clothing. */
    private static final int BARE_CHARISMA = 2;

    /**
     * Charisma contributed by each piece of vanilla armour. Kingdom Come: Deliverance computes
     * Charisma from the average quality of the visible clothes; until the mod has its own
     * medieval clothing this is an approximation. Unknown items contribute nothing.
     */
    private static final Map<Item, Integer> CHARISMA_VALUES = new HashMap<>();

    static {
        register(5, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
        register(6, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS);
        register(7, Items.TURTLE_HELMET);
        register(8, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
        register(9, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
        register(10, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.ELYTRA);
        register(12, Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS);
    }

    private DerivedStats() {}

    private static void register(int value, Item... items) {
        for (Item item : items) {
            CHARISMA_VALUES.put(item, value);
        }
    }

    /**
     * @return the current effective stamina cap: the Vitality based maximum, reduced while health,
     *         nourishment or energy are low and while overeating.
     */
    public static float maxStamina(KcdPlayerData data, @Nullable Player player) {
        double base = KcdConfig.baseStamina() + KcdConfig.staminaPerVitality() * data.getStatLevel(Stat.VITALITY);
        float factor = 1.0F;

        if (player != null) {
            float maxHealth = player.getMaxHealth();
            if (maxHealth > 0.0F) {
                float healthRatio = Mth.clamp(player.getHealth() / maxHealth, 0.0F, 1.0F);
                factor *= 0.4F + 0.6F * healthRatio;
            }
        }

        float nourishment = data.getNourishment();
        if (nourishment < HUNGRY_THRESHOLD) {
            factor *= nourishment <= 0.0F ? 0.6F : 0.8F;
        } else if (nourishment > KcdPlayerData.NOURISHMENT_OVEREATING) {
            factor *= 0.8F;
        }

        float energy = data.getEnergy();
        if (energy < TIRED_THRESHOLD) {
            factor *= energy <= 0.0F ? 0.6F : 0.8F;
        }

        return (float) base * factor;
    }

    /** @return stamina regenerated per second while resting. */
    public static float staminaRegenPerSecond(KcdPlayerData data) {
        double regen = KcdConfig.baseStaminaRegenPerSecond()
                + KcdConfig.staminaRegenPerVitality() * (data.getStatLevel(Stat.VITALITY) - 1);
        float factor = 1.0F;
        if (isHungry(data)) {
            factor *= 0.7F;
        }
        if (isTired(data)) {
            factor *= 0.7F;
        }
        if (data.isWinded()) {
            factor *= 0.5F;
        }
        return (float) regen * factor;
    }

    /** @return how much weight the character can carry; each Strength level adds 4, as in the original game. */
    public static int carryCapacity(KcdPlayerData data) {
        return 60 + 4 * data.getStatLevel(Stat.STRENGTH);
    }

    /** @return the movement speed multiplier granted by Agility. */
    public static float speedFactor(KcdPlayerData data) {
        return 1.0F + 0.01F * (data.getStatLevel(Stat.AGILITY) - 1);
    }

    /** @return Charisma (0-20): the average charisma value of the worn armour pieces. */
    public static int charisma(Player player) {
        int sum = 0;
        int pieces = 0;
        for (ItemStack stack : player.getArmorSlots()) {
            Integer value = CHARISMA_VALUES.get(stack.getItem());
            if (value != null) {
                sum += value;
                pieces++;
            }
        }
        if (pieces == 0) {
            return BARE_CHARISMA;
        }
        return Mth.clamp(Math.round((float) sum / pieces), 0, RpgLevel.MAX);
    }

    public static boolean isHungry(KcdPlayerData data) {
        return data.getNourishment() < HUNGRY_THRESHOLD;
    }

    public static boolean isTired(KcdPlayerData data) {
        return data.getEnergy() < TIRED_THRESHOLD;
    }

    public static boolean isOvereating(KcdPlayerData data) {
        return data.getNourishment() > KcdPlayerData.NOURISHMENT_OVEREATING;
    }
}
