package com.kcd.rpg;

import com.kcd.KcdConfig;
import com.kcd.attachment.KcdAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Server-side helpers for reading, changing and syncing {@link KcdPlayerData}.
 */
public final class KcdPlayerManager {
    /** Vanilla walking speed attribute value. */
    private static final double BASE_WALK_SPEED = 0.1;
    /** Vitals are synced at most every this many ticks. */
    private static final int SYNC_INTERVAL_TICKS = 5;

    private KcdPlayerManager() {}

    public static KcdPlayerData get(Player player) {
        return player.getData(KcdAttachments.PLAYER_DATA);
    }

    /** Grants experience to a stat and notifies the player about a level-up. */
    public static void grantStatXp(ServerPlayer player, Stat stat, int amount) {
        if (amount <= 0) {
            return;
        }
        KcdPlayerData data = get(player);
        if (!data.grantStatXp(stat, scaleXp(amount))) {
            return;
        }
        player.displayClientMessage(Component.translatable("kcd.message.stat_level_up",
                Component.translatable(stat.getTranslationKey()).withStyle(ChatFormatting.GOLD),
                data.getStatLevel(stat)).withStyle(ChatFormatting.YELLOW), false);
        applyAttributes(player);
        syncNow(player);
    }

    /** Grants experience to a skill and notifies the player about a level-up. */
    public static void grantSkillXp(ServerPlayer player, Skill skill, int amount) {
        if (amount <= 0) {
            return;
        }
        KcdPlayerData data = get(player);
        if (!data.grantSkillXp(skill, scaleXp(amount))) {
            return;
        }
        player.displayClientMessage(Component.translatable("kcd.message.skill_level_up",
                Component.translatable(skill.getTranslationKey()).withStyle(ChatFormatting.GOLD),
                data.getSkillLevel(skill)).withStyle(ChatFormatting.YELLOW), false);
        syncNow(player);
    }

    /** Applies the attribute modifiers that depend on the character's stats. */
    public static void applyAttributes(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(BASE_WALK_SPEED * DerivedStats.speedFactor(get(player)));
        }
    }

    /** Sends the data to the owning client right away. */
    public static void syncNow(ServerPlayer player) {
        player.syncData(KcdAttachments.PLAYER_DATA);
        get(player).clearDirty();
    }

    /** Sends the data when it changed: at once for level-ups, throttled for vitals. */
    public static void syncIfNeeded(ServerPlayer player) {
        KcdPlayerData data = get(player);
        if (data.isUrgentDirty() || (data.isDirty() && player.tickCount % SYNC_INTERVAL_TICKS == 0)) {
            syncNow(player);
        }
    }

    private static int scaleXp(int amount) {
        return Math.max(1, Mth.ceil(amount * (float) KcdConfig.xpMultiplier()));
    }
}
