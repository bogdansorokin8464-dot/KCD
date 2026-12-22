package com.zimovka.compat;

import com.momosoftworks.coldsweat.api.util.Temperature;
import com.zimovka.health.Surroundings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/** The only class that talks to Cold Sweat. */
public final class ColdSweatBridge {
    private static final ResourceLocation BASE_TEMPERATURE = new ResourceLocation("cold_sweat", "base_temperature");
    private static final ResourceLocation COLD_DAMPENING = new ResourceLocation("cold_sweat", "cold_dampening");
    private static final ResourceLocation HEAT_DAMPENING = new ResourceLocation("cold_sweat", "heat_dampening");
    private static final ResourceLocation GRACE = new ResourceLocation("cold_sweat", "grace");
    private static final ResourceLocation ICE_RESISTANCE = new ResourceLocation("cold_sweat", "ice_resistance");

    private static final UUID FEVER_ID = UUID.fromString("7a0f3c2e-5b1d-4c6e-9a51-7e2f4d8b0c11");
    private static final UUID CHILLS_ID = UUID.fromString("7a0f3c2e-5b1d-4c6e-9a51-7e2f4d8b0c12");
    private static final UUID SWELTER_ID = UUID.fromString("7a0f3c2e-5b1d-4c6e-9a51-7e2f4d8b0c13");

    private ColdSweatBridge() {
    }

    /** Body temperature: below zero is cold, above is hot, 100 either way hurts. */
    public static double bodyTemp(Player player) {
        return Temperature.get(player, Temperature.Trait.BODY);
    }

    /** Body temperature without the fever this mod adds, so that a fever never counts as heat outside. */
    public static double exposureTemp(Player player) {
        return bodyTemp(player) - appliedFever(player);
    }

    public static double appliedFever(Player player) {
        AttributeInstance attribute = attribute(player, BASE_TEMPERATURE);
        AttributeModifier modifier = attribute == null ? null : attribute.getModifier(FEVER_ID);
        return modifier == null ? 0 : modifier.getAmount();
    }

    public static void applyModifiers(Player player, float fever, float coldDampening, float heatDampening) {
        set(attribute(player, BASE_TEMPERATURE), FEVER_ID, "zimovka fever", fever);
        set(attribute(player, COLD_DAMPENING), CHILLS_ID, "zimovka chills", coldDampening);
        set(attribute(player, HEAT_DAMPENING), SWELTER_ID, "zimovka swelter", heatDampening);
    }

    /** Warms the core of a cold player, but never past neutral. */
    public static void warm(Player player, double amount) {
        double core = Temperature.get(player, Temperature.Trait.CORE);
        if (core < 0) {
            Temperature.add(player, Temperature.Trait.CORE, Math.min(amount, -core));
        }
    }

    public static Surroundings surroundings(Player player) {
        double world = Temperature.get(player, Temperature.Trait.WORLD);
        double freezing = Temperature.get(player, Temperature.Trait.FREEZING_POINT);
        double burning = Temperature.get(player, Temperature.Trait.BURNING_POINT);
        if (burning <= freezing) {
            return Surroundings.COMFORT;
        }
        if (world < freezing - 0.4) {
            return Surroundings.FREEZING;
        }
        if (world < freezing) {
            return Surroundings.CHILLY;
        }
        if (world > burning + 0.4) {
            return Surroundings.SCORCHING;
        }
        return world > burning ? Surroundings.HOT : Surroundings.COMFORT;
    }

    public static boolean coldProof(Player player) {
        return has(player, GRACE) || has(player, ICE_RESISTANCE);
    }

    public static boolean heatProof(Player player) {
        return has(player, GRACE) || player.hasEffect(MobEffects.FIRE_RESISTANCE);
    }

    private static boolean has(Player player, ResourceLocation id) {
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(id);
        return effect != null && player.hasEffect(effect);
    }

    private static AttributeInstance attribute(Player player, ResourceLocation id) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
        return attribute == null ? null : player.getAttribute(attribute);
    }

    private static void set(AttributeInstance attribute, UUID id, String name, double amount) {
        if (attribute == null) {
            return;
        }
        AttributeModifier old = attribute.getModifier(id);
        if (old != null && old.getAmount() == amount) {
            return;
        }
        if (old != null) {
            attribute.removeModifier(id);
        }
        if (amount != 0) {
            attribute.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }
}
