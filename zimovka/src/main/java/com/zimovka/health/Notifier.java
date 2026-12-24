package com.zimovka.health;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Tells the player what is happening to their health. */
public final class Notifier implements HealthLogic.Listener {
    private final ServerPlayer player;
    private final PlayerHealth health;

    public Notifier(ServerPlayer player, PlayerHealth health) {
        this.player = player;
        this.health = health;
    }

    @Override
    public void contracted(Disease disease) {
        // The first cough comes soon, so the illness is noticed.
        health.coughCooldown = 4;
        player.sendSystemMessage(Component.translatable("message.zimovka.contracted", disease.displayName(),
                Component.keybind("key.zimovka.journal"))
                .withStyle(ChatFormatting.RED));
    }

    @Override
    public void stageChanged(Disease disease, int from, int to) {
        String key = to > from ? "message.zimovka.worsened" : "message.zimovka.improved";
        player.sendSystemMessage(Component.translatable(key, disease.displayName(), to)
                .withStyle(to > from ? ChatFormatting.RED : ChatFormatting.GREEN));
    }

    @Override
    public void recovered(Disease disease) {
        player.sendSystemMessage(Component.translatable("message.zimovka.recovered", disease.displayName())
                .withStyle(ChatFormatting.GREEN));
    }
}
