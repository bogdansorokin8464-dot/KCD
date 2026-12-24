package com.zimovka.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.zimovka.character.CharacterBuild;
import com.zimovka.health.Disease;
import com.zimovka.health.HealthCapability;
import com.zimovka.health.HealthEvents;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.SymptomProfile;
import com.zimovka.health.Symptoms;
import com.zimovka.network.ZimovkaNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

/**
 * {@code /zimovka status} shows your health; operators can also give and cure diseases to try them out:
 * {@code /zimovka disease <name> [severity] [players]}, {@code /zimovka cure [players]},
 * {@code /zimovka immunity <value> [players]}, {@code /zimovka exposure <chill|frost|heat> <value> [players]}.
 */
public final class ZimovkaCommand {
    private static final DynamicCommandExceptionType UNKNOWN_DISEASE =
            new DynamicCommandExceptionType(name -> Component.translatable("command.zimovka.unknown_disease", name));
    private static final List<String> EXPOSURES = List.of("chill", "frost", "heat", "wetness");

    private ZimovkaCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("zimovka")
                .then(Commands.literal("character").executes(context -> {
                    ServerPlayer player=context.getSource().getPlayerOrException();
                    if(!CharacterBuild.created(player)) ZimovkaNetwork.openCharacterCreation(player);
                    return 1;
                }))
                .then(Commands.literal("status")
                        .executes(context -> status(context, context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> status(context, EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("disease").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("disease", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(Disease.values()).map(Disease::id), builder))
                                .executes(context -> give(context, -1, self(context)))
                                .then(Commands.argument("severity", FloatArgumentType.floatArg(0, Disease.MAX_SEVERITY))
                                        .executes(context -> give(context, FloatArgumentType.getFloat(context, "severity"), self(context)))
                                        .then(Commands.argument("players", EntityArgument.players())
                                                .executes(context -> give(context, FloatArgumentType.getFloat(context, "severity"),
                                                        EntityArgument.getPlayers(context, "players")))))))
                .then(Commands.literal("cure").requires(source -> source.hasPermission(2))
                        .executes(context -> change(context, self(context), PlayerHealth::cureAll, "command.zimovka.cured"))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> change(context, EntityArgument.getPlayers(context, "players"),
                                        PlayerHealth::cureAll, "command.zimovka.cured"))))
                .then(Commands.literal("immunity").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0, 100))
                                .executes(context -> immunity(context, self(context)))
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(context -> immunity(context, EntityArgument.getPlayers(context, "players"))))))
                .then(Commands.literal("exposure").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("kind", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(EXPOSURES, builder))
                                .then(Commands.argument("value", FloatArgumentType.floatArg(0, 100))
                                        .executes(context -> exposure(context, self(context)))
                                        .then(Commands.argument("players", EntityArgument.players())
                                                .executes(context -> exposure(context, EntityArgument.getPlayers(context, "players"))))))));
    }

    private static Collection<ServerPlayer> self(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return List.of(context.getSource().getPlayerOrException());
    }

    private static int give(CommandContext<CommandSourceStack> context, float severity, Collection<ServerPlayer> players)
            throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "disease");
        Disease disease = Disease.byId(name).orElseThrow(() -> UNKNOWN_DISEASE.create(name));
        float amount = severity < 0 ? disease.onset() : severity;
        return change(context, players, health -> health.setSeverity(disease, amount), "command.zimovka.given");
    }

    private static int immunity(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players) {
        float value = FloatArgumentType.getFloat(context, "value");
        return change(context, players, health -> health.setImmunity(value), "command.zimovka.changed");
    }

    private static int exposure(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players)
            throws CommandSyntaxException {
        String kind = StringArgumentType.getString(context, "kind");
        float value = FloatArgumentType.getFloat(context, "value");
        Consumer<PlayerHealth> action = switch (kind) {
            case "chill" -> health -> health.setChill(value);
            case "frost" -> health -> health.setFrost(value);
            case "heat" -> health -> health.setHeat(value);
            case "wetness" -> health -> health.setWetness(value / 100);
            default -> throw UNKNOWN_DISEASE.create(kind);
        };
        return change(context, players, action, "command.zimovka.changed");
    }

    private static int change(CommandContext<CommandSourceStack> context, Collection<ServerPlayer> players,
                              Consumer<PlayerHealth> action, String message) {
        int changed = 0;
        for (ServerPlayer player : players) {
            PlayerHealth health = HealthCapability.of(player);
            if (health == null) {
                continue;
            }
            action.accept(health);
            if (!player.isCreative() && !player.isSpectator()) {
                Symptoms.apply(player, SymptomProfile.of(health));
            }
            ZimovkaNetwork.sync(player, health);
            changed++;
        }
        int count = changed;
        context.getSource().sendSuccess(() -> Component.translatable(message, count), true);
        return count;
    }

    private static int status(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        PlayerHealth health = HealthCapability.of(player);
        if (health == null) {
            return 0;
        }
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.translatable("command.zimovka.status", player.getDisplayName(),
                Math.round(health.immunity()), Math.round(health.chill()), Math.round(health.frost()),
                Math.round(health.heat()), Math.round(health.wetness() * 100)), false);
        health.cases().forEach((disease, active) -> source.sendSuccess(() -> Component.translatable(
                "command.zimovka.status.disease", disease.displayName(), active.stage(), Math.round(active.severity())), false));
        return health.cases().size();
    }
}
