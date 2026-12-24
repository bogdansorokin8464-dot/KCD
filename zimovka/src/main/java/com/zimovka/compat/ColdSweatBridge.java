package com.zimovka.compat;

import com.momosoftworks.coldsweat.api.event.common.insulation.InsulationTickEvent;
import com.momosoftworks.coldsweat.api.insulation.AdaptiveInsulation;
import com.momosoftworks.coldsweat.api.insulation.Insulation;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager;
import com.momosoftworks.coldsweat.common.capability.handler.ItemInsulationManager;
import com.momosoftworks.coldsweat.common.capability.insulation.ItemInsulationCap;
import com.momosoftworks.coldsweat.common.capability.temperature.AbstractTempCap;
import com.momosoftworks.coldsweat.common.item.ChameleonArmorItem;
import com.momosoftworks.coldsweat.config.ConfigSettings;
import com.momosoftworks.coldsweat.data.codec.configuration.InsulatorData;
import com.momosoftworks.coldsweat.data.codec.impl.RequirementHolder;
import com.zimovka.ZimovkaMod;
import com.zimovka.clothing.BodyPart;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.config.ZimovkaClientConfig;
import com.zimovka.health.HealthCapability;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.Surroundings;
import com.zimovka.item.ClothingItem;
import com.zimovka.registry.ModItems;
import com.zimovka.world.Season;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/** The only class that talks to Cold Sweat. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID)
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

    /** The insulation of something worn under the armor, against cold and heat. */
    public record Warmth(double cold, double heat) {
        public static final Warmth NONE = new Warmth(0, 0);

        Warmth plus(Warmth other) {
            return new Warmth(cold + other.cold, heat + other.heat);
        }
    }

    /**
     * Cold Sweat adds up the insulation of armor every second and then asks whether there is more:
     * whatever is worn under it.
     */
    @SubscribeEvent
    public static void insulate(InsulationTickEvent event) {
        Player player = event.getPlayer();
        Wardrobe wardrobe = ClothingCapability.of(player);
        if (wardrobe == null) {
            return;
        }
        Warmth own = Warmth.NONE;
        for (ClothingLayer layer : ClothingLayer.values()) {
            for (int row = 0; row < Wardrobe.PARTS_PER_LAYER; row++) {
                ItemStack stack = wardrobe.get(layer, Wardrobe.part(row));
                if (!stack.isEmpty()) {
                    if (adapt(player, stack)) {
                        wardrobe.markChanged();
                    }
                    own = own.plus(warmth(player, stack));
                }
            }
        }
        if (isWinterKit(wardrobe)) {
            own = own.plus(new Warmth(4, 2));
        } else if (isThermalKit(wardrobe)) {
            own = own.plus(new Warmth(2, 0));
        }
        // Counted with the other things worn besides armor.
        if (own.cold() > 0) {
            event.setProperty("cold_curios", event.getProperty("cold_curios") + own.cold());
        }
        if (own.heat() > 0) {
            event.setProperty("heat_curios", event.getProperty("heat_curios") + own.heat());
        }
        wardrobe.recordInsulation(event.getProperty("cold"), own.cold());
    }

    /**
     * What a piece worn under the armor adds, counted as Cold Sweat counts armor: the insulation of its
     * data, and for armor also what was sewn in and its defense points. The clothes of this mod are not
     * armor and have only their data.
     */
    public static Warmth warmth(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return Warmth.NONE;
        }
        double cold = 0;
        double heat = 0;
        for (InsulatorData insulator : ConfigSettings.INSULATING_ARMORS.get().get(stack.getItem())) {
            if (!insulator.test(player, stack)) {
                continue;
            }
            for (Insulation insulation : Insulation.deepCopy(insulator.insulation())) {
                if (insulation instanceof AdaptiveInsulation adaptive) {
                    AdaptiveInsulation.readFactorFromArmor(adaptive, stack);
                }
                cold += insulation.getCold();
                heat += insulation.getHeat();
            }
        }
        if (stack.getItem() instanceof ArmorItem) {
            for (InsulatorData sewn : RequirementHolder.filterValid(ItemInsulationManager.getAppliedArmorInsulators(stack), player)) {
                cold += sewn.getCold();
                heat += sewn.getHeat();
            }
            EquipmentSlot slot = LivingEntity.getEquipmentSlotForItem(stack);
            double defense = stack.getAttributeModifiers(slot).get(Attributes.ARMOR).stream()
                    .mapToDouble(AttributeModifier::getAmount).sum();
            cold += Math.min(defense, 20);
            heat += Math.min(defense, 20);
        }
        // Soaked clothes and threadbare ones hold less warmth than dry and whole ones.
        PlayerHealth health = HealthCapability.of(player);
        if (health != null && health.wetness() > 0) {
            double factor = 1 - 0.35 * health.wetness();
            cold *= factor;
            heat *= factor;
        }
        if (stack.getItem() instanceof ClothingItem) {
            double factor = 1 - ClothingItem.wearOf(stack) / 200.0;
            cold *= factor;
            heat *= factor;
        }
        return new Warmth(cold, heat);
    }

    /** Lets adaptive insulation follow the air, once a second as for armor; true when the item changed. */
    private static boolean adapt(Player player, ItemStack stack) {
        double world = worldTemp(player);
        double freezing = freezingPoint(player);
        double burning = burningPoint(player);
        boolean changed = false;
        for (InsulatorData insulator : ConfigSettings.INSULATING_ARMORS.get().get(stack.getItem())) {
            if (!insulator.test(player, stack)) {
                continue;
            }
            for (Insulation insulation : Insulation.deepCopy(insulator.insulation())) {
                if (insulation instanceof AdaptiveInsulation adaptive) {
                    AdaptiveInsulation.readFactorFromArmor(adaptive, stack);
                    double before = AdaptiveInsulation.getFactorFromArmor(stack);
                    double after = AdaptiveInsulation.calculateChange(adaptive, world, freezing, burning);
                    AdaptiveInsulation.setFactorToArmor(stack, after);
                    changed = before != after;
                    break;
                }
            }
        }
        ItemInsulationManager.getInsulationCap(stack).ifPresent(cap -> {
            if (cap instanceof ItemInsulationCap sewn) {
                sewn.calcAdaptiveInsulation(world, freezing, burning);
            }
        });
        return changed;
    }

    /** The cold insulation of one layer of a wardrobe. */
    public static double coldInsulation(Player player, Wardrobe wardrobe, ClothingLayer layer) {
        double cold = 0;
        for (int row = 0; row < Wardrobe.PARTS_PER_LAYER; row++) {
            cold += warmth(player, wardrobe.get(layer, Wardrobe.part(row))).cold();
        }
        if (layer == ClothingLayer.CLOTHING && isWinterKit(wardrobe)) {
            cold += 4;
        } else if (layer == ClothingLayer.UNDERWEAR && isThermalKit(wardrobe)) {
            cold += 2;
        }
        return cold;
    }

    private static boolean wearing(Wardrobe wardrobe, ClothingLayer layer, BodyPart part, Garment garment) {
        return wardrobe.get(layer, part).is(ModItems.of(garment));
    }

    /** The polar outfit whole: fur hat, long coat, snow pants and tall boots. Layers add up. */
    private static boolean isWinterKit(Wardrobe wardrobe) {
        return wearing(wardrobe, ClothingLayer.CLOTHING, BodyPart.HEAD, Garment.USHANKA)
                && wearing(wardrobe, ClothingLayer.CLOTHING, BodyPart.CHEST, Garment.WINTER_COAT)
                && wearing(wardrobe, ClothingLayer.CLOTHING, BodyPart.LEGS, Garment.SNOW_PANTS)
                && wearing(wardrobe, ClothingLayer.CLOTHING, BodyPart.FEET, Garment.WINTER_BOOTS);
    }

    /** The full thermal underwear: knit cap, flannel shirt, long johns and wool socks. */
    private static boolean isThermalKit(Wardrobe wardrobe) {
        return wearing(wardrobe, ClothingLayer.UNDERWEAR, BodyPart.HEAD, Garment.KNIT_CAP)
                && wearing(wardrobe, ClothingLayer.UNDERWEAR, BodyPart.CHEST, Garment.FLANNEL_SHIRT)
                && wearing(wardrobe, ClothingLayer.UNDERWEAR, BodyPart.LEGS, Garment.LONG_JOHNS)
                && wearing(wardrobe, ClothingLayer.UNDERWEAR, BodyPart.FEET, Garment.WOOL_SOCKS);
    }

    /** Chameleon armor gives players an empty model, and Cold Sweat draws it itself from the armor slots. */
    public static boolean hidesArmorModel(ItemStack stack) {
        return stack.getItem() instanceof ChameleonArmorItem;
    }

    /** The share of the cold that so much insulation holds back, as Cold Sweat applies it. */
    public static double coldBlocked(double insulation) {
        double strength = ConfigSettings.INSULATION_STRENGTH.get();
        return insulation <= 0 ? 0 : 1 - Math.pow(0.1, insulation * strength / 40);
    }

    /**
     * Body temperature: below zero is cold, above is hot, 100 either way hurts. Winter lowers
     * it below what Cold Sweat counts from the weather alone, more with every day that passes.
     */
    public static double bodyTemp(Player player) {
        return Temperature.get(player, Temperature.Trait.BODY) - Season.drop(player.level());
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

    /** Temperature of the air around the player, in Cold Sweat's Minecraft units, winter included. */
    public static double worldTemp(Player player) {
        return Temperature.get(player, Temperature.Trait.WORLD) - Season.drop(player.level());
    }

    public static double freezingPoint(Player player) {
        return Temperature.get(player, Temperature.Trait.FREEZING_POINT);
    }

    public static double burningPoint(Player player) {
        return Temperature.get(player, Temperature.Trait.BURNING_POINT);
    }

    /** An air temperature in the degrees of the interface, calibrated as in Cold Sweat. Client only. */
    public static int degrees(double minecraftUnits) {
        double converted = Temperature.convert(minecraftUnits, Temperature.Units.MC, units(), true);
        return (int) Math.round(converted) + ConfigSettings.TEMP_OFFSET.get();
    }

    /** The sign of those degrees. Client only. */
    public static String degreeSign() {
        return switch (units()) {
            case C -> "°C";
            case F -> "°F";
            default -> "°";
        };
    }

    private static Temperature.Units units() {
        return switch (ZimovkaClientConfig.DEGREES.get()) {
            case CELSIUS -> Temperature.Units.C;
            case FAHRENHEIT -> Temperature.Units.F;
            case COLD_SWEAT -> ConfigSettings.UNITS.get();
        };
    }

    /**
     * Whether the player may read the exact air temperature: Cold Sweat asks for its thermometer unless
     * set otherwise. Client only.
     */
    public static boolean readsAirTemperature(Player player) {
        return EntityTempManager.getTemperatureCap(player)
                .map(cap -> cap instanceof AbstractTempCap temperature && temperature.showAdvancedWorldTemp())
                .orElse(false);
    }

    public static Surroundings surroundings(Player player) {
        double world = worldTemp(player);
        double freezing = freezingPoint(player);
        double burning = burningPoint(player);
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
