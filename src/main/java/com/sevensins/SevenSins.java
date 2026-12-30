package com.sevensins;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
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
        SinData.init();
        SinTeams.init();
        Sicnorp.init();
        Tutorial.init();
        Gems.init();
        Pride.init();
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
                        .then(menuStep("page", SinMenu::showPage))
                        .then(menuStep("pick", SinMenu::showConfirm))
                        .then(menuStep("confirm", (player, index) -> {
                            Sin sin = Sin.values()[index];
                            SinData.set(player, sin);
                            SinMenu.close(player);
                            SinTeams.join(player, sin);
                            SinEffects.bind(player, sin);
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
                                                        SinMenu.close(target);
                                                        SinData.set(target, sin);
                                                        SinTeams.join(target, sin);
                                                        SinEffects.bind(target, sin);
                                                        return 1;
                                                    }
                                                    context.getSource().sendFailure(
                                                            Component.literal("Unknown sin: " + name));
                                                    return 0;
                                                }))))
                        .then(Commands.literal("reset")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(context -> {
                                            ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                            SinData.clear(target);
                                            SinTeams.leave(target);
                                            target.sendSystemMessage(Component.literal(
                                                    "Your sin was reset. Type /sin choose"));
                                            return 1;
                                        })))
                        // Temporary, for testing. Replaced by admin commands in step 14.
                        .then(Commands.literal("testreset").executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            SinData.clear(player);
                            SinTeams.leave(player);
                            player.sendSystemMessage(Component.literal("Sin cleared. Type /sin choose"));
                            return 1;
                        }))));

        LOGGER.info("Seven Sins loaded");
    }

    /** "/sin <name> <1-7>", used by the menu buttons. Only works before a sin is chosen. */
    private static LiteralArgumentBuilder<CommandSourceStack> menuStep(
            String name, BiConsumer<ServerPlayer, Integer> step) {
        return Commands.literal(name).then(
                Commands.argument("number", IntegerArgumentType.integer(1, Sin.PUBLIC))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            if (SinData.get(player) == null) {
                                step.accept(player, IntegerArgumentType.getInteger(context, "number") - 1);
                            }
                            return 1;
                        }));
    }
}
