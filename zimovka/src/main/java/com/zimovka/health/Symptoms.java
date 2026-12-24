package com.zimovka.health;

import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.config.ZimovkaConfig;
import com.zimovka.registry.ModItems;
import com.zimovka.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Makes the player feel the diseases: slowness, coughing, fever and the rest. Server side only. */
public final class Symptoms {
    public static final ResourceKey<DamageType> DISEASE_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("zimovka", "disease"));

    private static final UUID SPEED_ID = UUID.fromString("3c9a7d10-2f4e-4b8a-8d63-1a5b9c0e7f21");
    private static final UUID ATTACK_ID = UUID.fromString("3c9a7d10-2f4e-4b8a-8d63-1a5b9c0e7f22");
    private static final UUID ATTACK_SPEED_ID = UUID.fromString("3c9a7d10-2f4e-4b8a-8d63-1a5b9c0e7f23");
    private static final UUID HEALTH_ID = UUID.fromString("3c9a7d10-2f4e-4b8a-8d63-1a5b9c0e7f24");

    private Symptoms() {
    }

    /** Sets the lasting effects. Cheap to call again: nothing changes unless the diseases did. */
    public static void apply(ServerPlayer player, SymptomProfile profile) {
        set(player, Attributes.MOVEMENT_SPEED, SPEED_ID, profile.speed() - 1, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(player, Attributes.ATTACK_DAMAGE, ATTACK_ID, profile.attackDamage(), AttributeModifier.Operation.ADDITION);
        set(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_ID, profile.attackSpeed() - 1, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(player, Attributes.MAX_HEALTH, HEALTH_ID, profile.maxHealth(), AttributeModifier.Operation.ADDITION);
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        ColdSweatBridge.applyModifiers(player, profile.fever(), profile.coldDampening(), profile.heatDampening());
    }

    public static void clear(ServerPlayer player) {
        apply(player, SymptomProfile.HEALTHY);
    }

    /** The things that happen over time, called once a second. */
    public static void second(ServerPlayer player, PlayerHealth health, SymptomProfile profile) {
        RandomSource random = player.getRandom();
        if (profile.exhaustion() > 0) {
            player.causeFoodExhaustion(profile.exhaustion());
        }
        if (random.nextFloat() < profile.nausea()) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 140, 0, false, false, true));
        }
        if (profile.coughInterval() > 0 && --health.coughCooldown <= 0) {
            health.coughCooldown = Math.max(3, Math.round(profile.coughInterval() * (0.6F + random.nextFloat() * 0.8F)));
            cough(player, health, profile.sneezes() && random.nextBoolean());
        }
        if (profile.damageInterval() == 0) {
            health.damageTimer = 0;
        } else if (++health.damageTimer >= profile.damageInterval()) {
            health.damageTimer = 0;
            if (ZimovkaConfig.DISEASES_CAN_KILL.get() || player.getHealth() > 2) {
                player.hurt(new DamageSource(player.level().registryAccess()
                        .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DISEASE_DAMAGE)), 1);
            }
        }
    }

    public static void cough(ServerPlayer player, PlayerHealth health, boolean sneeze) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        SoundEvent sound = sneeze ? SoundEvents.PANDA_SNEEZE : ModSounds.COUGH.get();
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS,
                0.9F, 0.9F + random.nextFloat() * 0.2F);
        Vec3 mouth = player.getEyePosition().add(player.getLookAngle().scale(0.4)).add(0, -0.15, 0);
        level.sendParticles(ParticleTypes.SNEEZE, mouth.x, mouth.y, mouth.z, sneeze ? 8 : 4, 0.08, 0.05, 0.08, 0.02);
        if (ZimovkaConfig.CONTAGION.get()) {
            spread(player, health);
        }
    }

    /** Players close to a coughing one may catch the illness. */
    private static void spread(ServerPlayer source, PlayerHealth health) {
        Disease disease = health.has(Disease.FLU) ? Disease.FLU : health.has(Disease.COLD) ? Disease.COLD : null;
        if (disease == null) {
            return;
        }
        float chance = disease == Disease.FLU ? 0.1F : 0.05F;
        for (ServerPlayer other : source.serverLevel().players()) {
            if (other == source || other.distanceToSqr(source) > 16 || other.isCreative() || other.isSpectator()) {
                continue;
            }
            PlayerHealth target = HealthCapability.of(other);
            if (target != null) {
                float caught = chance;
                Wardrobe wardrobe = ClothingCapability.of(other);
                if (wardrobe != null && (wardrobe.get(ClothingLayer.CLOTHING, EquipmentSlot.HEAD).is(ModItems.of(Garment.FILTER_MASK))
                        || wardrobe.get(ClothingLayer.UNDERWEAR, EquipmentSlot.HEAD).is(ModItems.of(Garment.FILTER_MASK)))) {
                    caught *= 0.3F;
                }
                HealthLogic.tryCatch(target, disease, caught, other.getRandom(), new Notifier(other, target));
            }
        }
    }

    private static void set(ServerPlayer player, Attribute attribute, UUID id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier old = instance.getModifier(id);
        if (old != null && old.getAmount() == amount) {
            return;
        }
        if (old != null) {
            instance.removeModifier(id);
        }
        if (amount != 0) {
            instance.addTransientModifier(new AttributeModifier(id, "zimovka disease", amount, operation));
        }
    }
}
