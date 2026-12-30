package com.sevensins;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** /string fills every empty hotbar and inventory slot with a stack of string. */
public final class StringCommand {
    private static final int MAX_USES = 2;
    private static final long WINDOW = TimeUnit.SECONDS.toNanos(15);

    // When each player's recent uses happened. Kept after logout so rejoining can't skip the wait.
    private static final Map<UUID, Deque<Long>> USES = new HashMap<>();

    private StringCommand() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("string")
                        .executes(context -> run(context.getSource().getPlayerOrException()))));
    }

    private static int run(ServerPlayer player) {
        long now = System.nanoTime();
        Deque<Long> uses = USES.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        while (!uses.isEmpty() && now - uses.peekFirst() >= WINDOW) uses.removeFirst();

        if (uses.size() >= MAX_USES) {
            long left = WINDOW - (now - uses.peekFirst());
            long second = TimeUnit.SECONDS.toNanos(1);
            long seconds = (left + second - 1) / second;
            player.sendSystemMessage(Component.literal("/string is on cooldown: " + seconds + "s left."));
            return 0;
        }

        Inventory inventory = player.getInventory();
        int filled = 0;
        // Hotbar and main inventory only, not armor or offhand
        for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
            if (!inventory.getItem(slot).isEmpty()) continue;
            inventory.setItem(slot, new ItemStack(Items.STRING, 64));
            filled++;
        }

        if (filled == 0) {
            // A full inventory does not use up a charge
            player.sendSystemMessage(Component.literal("Your inventory is already full."));
            return 0;
        }
        uses.addLast(now);
        player.sendSystemMessage(Component.literal("Filled " + filled + " slots with string."));
        return filled;
    }
}
