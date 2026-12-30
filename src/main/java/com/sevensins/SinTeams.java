package com.sevensins;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;

/**
 * Each sin is a team. The vanilla scoreboard team gives the name colour; the damage
 * check uses the saved sin, so moving someone with /team does not remove protection.
 */
public final class SinTeams {
    private SinTeams() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(SinTeams::createTeams);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (SinData.get(player) != null) join(player, SinData.get(player));
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, source, amount) ->
                !areTeammates(source.getEntity(), victim));
    }

    /**
     * True if the attacker (a player, or a player's pet) and the victim are two different
     * players with the same sin. Gem abilities must call this before affecting anyone.
     */
    public static boolean areTeammates(Entity attacker, Entity victim) {
        if (attacker instanceof OwnableEntity pet) attacker = pet.getOwner();
        if (!(attacker instanceof ServerPlayer first) || !(victim instanceof ServerPlayer second)) {
            return false;
        }
        if (first.getUUID().equals(second.getUUID())) return false;
        Sin sin = SinData.get(first);
        return sin != null && sin == SinData.get(second);
    }

    public static void join(ServerPlayer player, Sin sin) {
        run(player.level().getServer(), "team join " + teamName(sin) + " " + player.getScoreboardName());
    }

    public static void leave(ServerPlayer player) {
        run(player.level().getServer(), "team leave " + player.getScoreboardName());
    }

    private static String teamName(Sin sin) {
        return "sin_" + sin.displayName.toLowerCase(java.util.Locale.ROOT);
    }

    private static void createTeams(MinecraftServer server) {
        for (Sin sin : Sin.values()) {
            String team = teamName(sin);
            // "add" does nothing if the team already exists
            run(server, "team add " + team + " \"" + sin.displayName + "\"");
            run(server, "team modify " + team + " color " + sin.color.getName());
            run(server, "team modify " + team + " friendlyFire false");
        }
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
