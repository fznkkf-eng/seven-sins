package com.sevensins;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.mojang.brigadier.arguments.StringArgumentType;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SevenSins implements ModInitializer {
    public static final String MOD_ID = "sevensins";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // Wait a moment after joining, or the menu is lost behind the loading screen
    private static final int MENU_DELAY_TICKS = 60;
    private final Map<UUID, Integer> waiting = new HashMap<>();

    @Override
    public void onInitialize() {
        loadConfig();
        SinData.init();
        SinTeams.init();
        Sicnorp.init();
        Tutorial.init();
        Gems.init();
        Pride.init();
        Lust.init();
        Wrath.init();
        Greed.init();
        Envy.init();
        Sloth.init();
        Gluttony.init();
        Reroll.init();
        StringCommand.init();
        PolymerResourcePackUtils.addModAssets(MOD_ID);
        PolymerResourcePackUtils.markAsRequired();

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (SinData.get(player) == null) {
                waiting.put(player.getUUID(), MENU_DELAY_TICKS);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            waiting.remove(handler.getPlayer().getUUID());
            SinEffects.forget(handler.getPlayer());
        });
        ServerTickEvents.END_SERVER_TICK.register(SinEffects::tick);

        ServerTickEvents.END_SERVER_TICK.register(server ->
                waiting.entrySet().removeIf(entry -> {
                    entry.setValue(entry.getValue() - 1);
                    if (entry.getValue() > 0) return false;
                    ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                    if (player != null && SinData.get(player) == null) {
                        SinMenu.open(player);
                        player.sendSystemMessage(Component.literal("Closed the menu? Type /sin choose"));
                    }
                    return true;
                }));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("sin")
                        .then(Commands.literal("choose").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            if (SinData.get(player) == null) {
                                SinMenu.open(player);
                            } else {
                                player.sendSystemMessage(Component.literal("You already have a sin."));
                            }
                            return 1;
                        }))
                        .then(Commands.literal("book").executes(context -> {
                            Tutorial.give(context.getSource().getPlayerOrException());
                            return 1;
                        }))
                        // Operators only. The one way to get the secret sin.
                        .then(Commands.literal("set")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("sin", StringArgumentType.word())
                                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                                        Arrays.stream(Sin.values()).map(sin ->
                                                                sin.name().toLowerCase(Locale.ROOT)), builder))
                                                .executes(context -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                                    String name = StringArgumentType.getString(context, "sin");
                                                    for (Sin sin : Sin.values()) {
                                                        if (!sin.name().equalsIgnoreCase(name)) continue;
                                                        return setSin(context.getSource(), target, sin);
                                                    }
                                                    context.getSource().sendFailure(
                                                            Component.literal("Unknown sin: " + name));
                                                    return 0;
                                                }))))
                        .then(Commands.literal("reset")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> resetSin(context.getSource(),
                                                EntityArgument.getPlayer(context, "player")))))
                        .then(Commands.literal("reload")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> {
                                    Config.Result result = loadConfig();
                                    if (result.ok()) {
                                        context.getSource().sendSuccess(
                                                () -> Component.literal(result.message()), true);
                                        return 1;
                                    }
                                    context.getSource().sendFailure(Component.literal(
                                            "Config not reloaded, old numbers kept: " + result.message()));
                                    return 0;
                                }))));

        LOGGER.info("Seven Sins loaded");
    }

    private static Config.Result loadConfig() {
        Config.Result result = Config.load(
                FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"));
        if (result.ok()) LOGGER.info(result.message());
        else LOGGER.error("Bad config, not applied: {}", result.message());
        return result;
    }

    private static int setSin(CommandSourceStack source, ServerPlayer target, Sin sin) {
        Sin old = SinData.get(target);
        String name = target.getScoreboardName();
        if (old == sin) {
            source.sendFailure(Component.literal(name + " already has " + sin.displayName + "."));
            return 0;
        }
        SinMenu.close(target);
        SinData.set(target, sin);
        SinTeams.join(target, sin);
        // Same rules as a reroll: old effects go, the new gem starts on cooldown
        if (old != null) Reroll.afterChange(target, old, sin);
        SinEffects.bind(target, sin);
        source.sendSuccess(() -> Component.literal(name + " is now " + sin.displayName + "."), true);
        return 1;
    }

    private static int resetSin(CommandSourceStack source, ServerPlayer target) {
        Sin old = SinData.get(target);
        String name = target.getScoreboardName();
        if (old == null) {
            source.sendFailure(Component.literal(name + " has no sin."));
            return 0;
        }
        SinMenu.close(target);
        SinData.clear(target);
        SinTeams.leave(target);
        Reroll.removeLeftovers(target, old);
        target.sendSystemMessage(Component.literal("Your sin was reset. Type /sin choose"));
        source.sendSuccess(() -> Component.literal("Reset the sin of " + name + "."), true);
        return 1;
    }
}
