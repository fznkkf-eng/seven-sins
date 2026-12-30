package com.sevensins;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Saves each player's sin in their player data. */
public final class SinData {
    private static final AttachmentType<String> SIN = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "sin"),
            builder -> builder.persistent(Codec.STRING).copyOnDeath());

    private SinData() {}

    /** Loading this class registers the attachment before any player data is read. */
    public static void init() {}

    /** Returns null if the player has not chosen yet. */
    public static Sin get(ServerPlayer player) {
        String name = player.getAttached(SIN);
        if (name == null) return null;
        for (Sin sin : Sin.values()) {
            if (sin.name().equals(name)) return sin;
        }
        return null;
    }

    public static void set(ServerPlayer player, Sin sin) {
        player.setAttached(SIN, sin.name());
    }

    public static void clear(ServerPlayer player) {
        player.removeAttached(SIN);
    }
}
