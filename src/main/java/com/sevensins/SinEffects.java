package com.sevensins;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Timed menu and binding effects. Players have no mod, so every frame is a picture
 * from the resource pack that the server sends at the right moment.
 */
public final class SinEffects {
    private SinEffects() {}

    // Must match tools/make_art.py
    private static final int BIND_FRAMES = 30;
    private static final int LOOP_FRAMES = 6;
    private static final int SLAM_FRAME = 13;
    private static final int TICKS_PER_FRAME = 2;
    /** How many times the last frames repeat, so the finished picture keeps moving. */
    private static final int EXTRA_LOOPS = 4;

    private static final String[] COLORS = {
            "#AA50FF", "#D2194B", "#FF461E", "#2D8CFF", "#37DC50", "#A5AAB9", "#FFAA19",
            "#000000"};
    private static final String[] SWITCH_SOUNDS = {
            "minecraft:block.amethyst_block.chime", "minecraft:block.note_block.harp",
            "minecraft:item.firecharge.use", "minecraft:entity.experience_orb.pickup",
            "minecraft:entity.illusioner.mirror_move", "minecraft:block.wool.place",
            "minecraft:entity.generic.eat"};

    private static final class Animation {
        final Sin sin;
        int tick;

        Animation(Sin sin) {
            this.sin = sin;
        }
    }

    private static final Map<UUID, Animation> running = new HashMap<>();

    /** The menu moved to another card. One screen update and one sound, to stay smooth. */
    public static void switchTo(ServerPlayer player, Sin sin) {
        cancel(player);
        sound(player, SWITCH_SOUNDS[sin.ordinal()], 0.8f, 1.0f);
    }

    /** Stops an animation that is still running. */
    public static void cancel(ServerPlayer player) {
        running.remove(player.getUUID());
    }

    /** The chains: plays after the player confirms. */
    public static void bind(ServerPlayer player, Sin sin) {
        running.put(player.getUUID(), new Animation(sin));
        sound(player, "minecraft:block.beacon.activate", 1.0f, 0.7f);
    }

    /** Forget everything about a player who left. */
    public static void forget(ServerPlayer player) {
        running.remove(player.getUUID());
    }

    public static void tick(MinecraftServer server) {
        running.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) return true;
            Animation animation = entry.getValue();
            int tick = animation.tick++;
            return bindTick(player, animation.sin, tick);
        });
    }

    private static boolean bindTick(ServerPlayer player, Sin sin, int tick) {
        if (tick % TICKS_PER_FRAME != 0) return false;
        int step = tick / TICKS_PER_FRAME;
        boolean last = step == BIND_FRAMES - 1 + EXTRA_LOOPS * LOOP_FRAMES;
        // After the sequence, keep cycling through the last frames
        int frame = step < BIND_FRAMES ? step
                : BIND_FRAMES - LOOP_FRAMES + (step - BIND_FRAMES) % LOOP_FRAMES;

        int first = 0xE400 + (sin.ordinal() * BIND_FRAMES + frame) * 4;
        // Two tiles, step back, two tiles
        String picture = "" + (char) first + '\uF801' + (char) (first + 1) + '\uF820'
                + (char) (first + 2) + '\uF801' + (char) (first + 3);
        title(player, picture, 0, last ? 4 : 20, last ? 20 : 0);

        // One clank for each chain as it launches
        if (step >= 4 && step <= 10) {
            sound(player, "minecraft:item.armor.equip_chain", 1.0f, 0.6f + (step - 4) * 0.1f);
        }
        if (step == SLAM_FRAME) {
            sound(player, "minecraft:block.anvil.land", 0.8f, 0.6f);
            sound(player, "minecraft:item.trident.thunder", 0.6f, 1.2f);
            particles(player, sin, 120);
        }
        if (step == SLAM_FRAME + 1) {
            sound(player, "minecraft:block.end_portal.spawn", 0.5f, 1.4f);
        }
        if (step == BIND_FRAMES - 1) {
            player.sendSystemMessage(net.minecraft.network.chat.Component
                    .literal("The sin of " + sin.displayName + " was bound to you.")
                    // Black text cannot be read on the chat background
                    .withStyle(sin == Sin.SICNORP ? net.minecraft.ChatFormatting.DARK_GRAY : sin.color));
        }
        return last;
    }

    private static void title(ServerPlayer player, String glyphs, int fadeIn, int stay, int fadeOut) {
        String name = player.getScoreboardName();
        JsonObject text = new JsonObject();
        text.addProperty("text", glyphs);
        text.addProperty("font", "sevensins:cards");
        text.addProperty("color", "white");
        text.addProperty("shadow_color", 0);
        run(player, "title " + name + " times " + fadeIn + " " + stay + " " + fadeOut);
        run(player, "title " + name + " title " + text);
    }

    private static void sound(ServerPlayer player, String id, float volume, float pitch) {
        String name = player.getScoreboardName();
        run(player, "execute at " + name + " run playsound " + id + " master " + name
                + " ~ ~ ~ " + volume + " " + pitch);
    }

    /** Coloured dust around the player, visible to everyone nearby. */
    private static void particles(ServerPlayer player, Sin sin, int count) {
        int rgb = Integer.parseInt(COLORS[sin.ordinal()].substring(1), 16);
        String color = "[" + (rgb >> 16 & 255) / 255f + "," + (rgb >> 8 & 255) / 255f
                + "," + (rgb & 255) / 255f + "]";
        run(player, "execute at " + player.getScoreboardName() + " run particle minecraft:dust{color:"
                + color + ",scale:1.5} ~ ~1 ~ 0.6 0.8 0.6 0 " + count);
    }

    static void run(ServerPlayer player, String command) {
        MinecraftServer server = player.level().getServer();
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
