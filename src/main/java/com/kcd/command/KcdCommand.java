package com.kcd.command;

import com.kcd.attachment.KcdAttachments;
import com.kcd.rpg.KcdPlayerData;
import com.kcd.rpg.KcdPlayerManager;
import com.kcd.rpg.RpgLevel;
import com.kcd.rpg.Skill;
import com.kcd.rpg.Stat;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * The {@code /kcd} command: character inspection and administration.
 */
public final class KcdCommand {
    private static final String[] STAT_NAMES = Arrays.stream(Stat.values())
            .map(Stat::getSerializedName)
            .toArray(String[]::new);
    private static final String[] SKILL_NAMES = Arrays.stream(Skill.values())
            .map(Skill::getSerializedName)
            .toArray(String[]::new);
    private static final String[] VITAL_NAMES = {"stamina", "nourishment", "energy"};

    private KcdCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("kcd")
                .then(Commands.literal("stats")
                        .executes(context -> showStats(context.getSource())))
                .then(Commands.literal("set")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("stat")
                                .then(Commands.argument("stat", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(STAT_NAMES, builder))
                                        .then(Commands.argument("level", IntegerArgumentType.integer(RpgLevel.MIN, RpgLevel.MAX))
                                                .executes(context -> setStat(context.getSource(),
                                                        StringArgumentType.getString(context, "stat"),
                                                        IntegerArgumentType.getInteger(context, "level"))))))
                        .then(Commands.literal("skill")
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_NAMES, builder))
                                        .then(Commands.argument("level", IntegerArgumentType.integer(RpgLevel.MIN, RpgLevel.MAX))
                                                .executes(context -> setSkill(context.getSource(),
                                                        StringArgumentType.getString(context, "skill"),
                                                        IntegerArgumentType.getInteger(context, "level"))))))
                        .then(Commands.literal("vital")
                                .then(Commands.argument("vital", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(VITAL_NAMES, builder))
                                        .then(Commands.argument("value", FloatArgumentType.floatArg(0.0F))
                                                .executes(context -> setVital(context.getSource(),
                                                        StringArgumentType.getString(context, "vital"),
                                                        FloatArgumentType.getFloat(context, "value")))))))
                .then(Commands.literal("xp")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("stat")
                                .then(Commands.argument("stat", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(STAT_NAMES, builder))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                .executes(context -> addStatXp(context.getSource(),
                                                        StringArgumentType.getString(context, "stat"),
                                                        IntegerArgumentType.getInteger(context, "amount"))))))
                        .then(Commands.literal("skill")
                                .then(Commands.argument("skill", StringArgumentType.word())
                                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(SKILL_NAMES, builder))
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                .executes(context -> addSkillXp(context.getSource(),
                                                        StringArgumentType.getString(context, "skill"),
                                                        IntegerArgumentType.getInteger(context, "amount")))))))
                .then(Commands.literal("reset")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> reset(context.getSource()))));
    }

    private static int showStats(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        KcdPlayerData data = KcdPlayerManager.get(player);

        source.sendSuccess(() -> Component.translatable("kcd.command.stats.header", data.getMainLevel())
                .withStyle(ChatFormatting.GOLD), false);

        for (Stat stat : Stat.values()) {
            int level = data.getStatLevel(stat);
            int xp = data.getStatXp(stat);
            int needed = RpgLevel.xpToNext(level);
            source.sendSuccess(() -> Component.literal(" - ")
                    .append(Component.translatable(stat.getTranslationKey()).withStyle(ChatFormatting.YELLOW))
                    .append(Component.literal(": " + level + " (" + xp + "/" + needed + ")")), false);
        }
        for (Skill skill : Skill.values()) {
            int level = data.getSkillLevel(skill);
            int xp = data.getSkillXp(skill);
            int needed = RpgLevel.xpToNext(level);
            source.sendSuccess(() -> Component.literal(" - ")
                    .append(Component.translatable(skill.getTranslationKey()).withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(": " + level + " (" + xp + "/" + needed + ")")), false);
        }

        source.sendSuccess(() -> Component.translatable("kcd.command.stats.vitals",
                Math.round(data.getStamina()), Math.round(data.getStaminaCap()),
                Math.round(data.getNourishment()), Math.round(data.getEnergy())), false);
        return 1;
    }

    private static int setStat(CommandSourceStack source, String name, int level) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Stat stat = Stat.byName(name);
        if (stat == null) {
            return unknown(source, name);
        }
        KcdPlayerData data = KcdPlayerManager.get(player);
        data.setStatLevel(stat, level);
        KcdPlayerManager.applyAttributes(player);
        KcdPlayerManager.syncNow(player);
        source.sendSuccess(() -> Component.translatable("kcd.command.set",
                Component.translatable(stat.getTranslationKey()), data.getStatLevel(stat)), true);
        return 1;
    }

    private static int setSkill(CommandSourceStack source, String name, int level) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Skill skill = Skill.byName(name);
        if (skill == null) {
            return unknown(source, name);
        }
        KcdPlayerData data = KcdPlayerManager.get(player);
        data.setSkillLevel(skill, level);
        KcdPlayerManager.syncNow(player);
        source.sendSuccess(() -> Component.translatable("kcd.command.set",
                Component.translatable(skill.getTranslationKey()), data.getSkillLevel(skill)), true);
        return 1;
    }

    private static int setVital(CommandSourceStack source, String name, float value) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        KcdPlayerData data = KcdPlayerManager.get(player);
        switch (name) {
            case "stamina" -> data.setStamina(value);
            case "nourishment" -> data.setNourishment(value);
            case "energy" -> data.setEnergy(value);
            default -> {
                return unknown(source, name);
            }
        }
        KcdPlayerManager.syncNow(player);
        source.sendSuccess(() -> Component.translatable("kcd.command.vital_set",
                Component.translatable("kcd.vital." + name), Math.round(value)), true);
        return 1;
    }

    private static int addStatXp(CommandSourceStack source, String name, int amount) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Stat stat = Stat.byName(name);
        if (stat == null) {
            return unknown(source, name);
        }
        KcdPlayerManager.grantStatXp(player, stat, amount);
        source.sendSuccess(() -> Component.translatable("kcd.command.xp_added", amount,
                Component.translatable(stat.getTranslationKey())), true);
        return 1;
    }

    private static int addSkillXp(CommandSourceStack source, String name, int amount) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Skill skill = Skill.byName(name);
        if (skill == null) {
            return unknown(source, name);
        }
        KcdPlayerManager.grantSkillXp(player, skill, amount);
        source.sendSuccess(() -> Component.translatable("kcd.command.xp_added", amount,
                Component.translatable(skill.getTranslationKey())), true);
        return 1;
    }

    private static int reset(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.setData(KcdAttachments.PLAYER_DATA, new KcdPlayerData());
        KcdPlayerManager.applyAttributes(player);
        KcdPlayerManager.syncNow(player);
        source.sendSuccess(() -> Component.translatable("kcd.command.reset"), true);
        return 1;
    }

    private static int unknown(CommandSourceStack source, String name) {
        source.sendFailure(Component.translatable("kcd.command.unknown", name));
        return 0;
    }
}
