package com.kcd.event;

import com.kcd.KcdMod;
import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import com.kcd.rpg.Skill;
import com.kcd.rpg.Stat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Experience sources that map vanilla activities onto Kingdom Come: Deliverance stats and skills.
 *
 * <p>Combat, stealth, lockpicking and the other systems will register their own sources later
 * through {@link KcdPlayerManager#grantStatXp} and {@link KcdPlayerManager#grantSkillXp}.
 */
@EventBusSubscriber(modid = KcdMod.MODID)
public final class KcdXpEvents {
    /** Blocks travelled (on foot while sprinting, or on horseback) per experience tick. */
    private static final float TRAVEL_XP_DISTANCE = 10.0F;
    /** Reading the same kind of book repeatedly grants experience at most once per this many ticks. */
    private static final long BOOK_XP_COOLDOWN_TICKS = 30L * 20L;

    private static final Map<UUID, Long> NEXT_BOOK_XP_TICK = new HashMap<>();

    private KcdXpEvents() {}

    /** Running improves Vitality and Agility; riding improves Horsemanship. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }

        double moved;
        boolean riding;
        if (player.isPassenger() && player.getVehicle() instanceof AbstractHorse horse) {
            // A rider is moved by the horse, so the horse's motion is what counts.
            Vec3 motion = horse.getDeltaMovement();
            moved = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            riding = true;
        } else {
            if (!player.isSprinting()) {
                return;
            }
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            moved = Math.sqrt(dx * dx + dz * dz);
            riding = false;
        }
        if (moved <= 0.0 || moved > 1.0) {
            // Nothing moved, or a teleport: do not count it.
            return;
        }

        KcdPlayerData data = KcdPlayerManager.get(player);
        if (data.addTravelDistance((float) moved) < TRAVEL_XP_DISTANCE) {
            return;
        }
        data.consumeTravelDistance(TRAVEL_XP_DISTANCE);

        if (riding) {
            KcdPlayerManager.grantSkillXp(player, Skill.HORSEMANSHIP, 2);
        } else {
            KcdPlayerManager.grantStatXp(player, Stat.VITALITY, 2);
            KcdPlayerManager.grantStatXp(player, Stat.AGILITY, 1);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        NEXT_BOOK_XP_TICK.remove(event.getEntity().getUUID());
    }

    /** Reading a written book improves Speech and Reading. */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!event.getItemStack().is(Items.WRITTEN_BOOK)) {
            return;
        }

        long now = player.level().getGameTime();
        Long nextAllowed = NEXT_BOOK_XP_TICK.get(player.getUUID());
        if (nextAllowed != null && now < nextAllowed) {
            return;
        }
        NEXT_BOOK_XP_TICK.put(player.getUUID(), now + BOOK_XP_COOLDOWN_TICKS);

        KcdPlayerManager.grantStatXp(player, Stat.SPEECH, 50);
        KcdPlayerManager.grantSkillXp(player, Skill.READING, 30);
    }

    /** Hitting a target with an arrow improves Bow and Agility. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer player
                && source.getDirectEntity() instanceof AbstractArrow
                && event.getEntity() != player) {
            KcdPlayerManager.grantSkillXp(player, Skill.BOW, 15);
            KcdPlayerManager.grantStatXp(player, Stat.AGILITY, 5);
        }
    }

    /** Killing an animal improves Hunting. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Animal && event.getSource().getEntity() instanceof ServerPlayer player) {
            KcdPlayerManager.grantSkillXp(player, Skill.HUNTING, 30);
        }
    }
}
