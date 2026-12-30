package com.sevensins;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.UseCooldown;

/**
 * Gem items. They are vanilla knowledge books (no recipes, not placeable) with a custom
 * model and a hidden tag, so players need no mod. Instead of blocking every way of moving
 * one, a check each tick deletes strays and gives the owner a new copy.
 */
public final class Gems {
    private Gems() {}

    private static final String TAG = "sevensins_gem";

    /** Overworld game time when the gem is ready. Saved, so relogging does not skip it. */
    private static final AttachmentType<Long> READY_AT = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "gem_ready_at"),
            builder -> builder.persistent(Codec.LONG).copyOnDeath());

    private static final List<ItemEntity> dropped = new ArrayList<>();
    private static final Set<UUID> cooling = new HashSet<>();
    private static final Map<UUID, Long> quietUntil = new HashMap<>();

    /** Only sins whose gem is finished. Later steps add to this. */
    private static boolean hasGem(Sin sin) {
        return sin != Sin.SICNORP;
    }

    public static void init() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (gemOf(stack) == null) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) use(server, stack);
            return InteractionResult.SUCCESS;
        });
        // Never hand a gem to an item frame, armour stand or allay
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (gemOf(stack) == null) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server) use(server, stack);
            return InteractionResult.SUCCESS;
        });
        // Decorated pots and shelves take items without opening a menu
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (gemOf(player.getItemInHand(hand)) == null) return InteractionResult.PASS;
            Object block = world.getBlockEntity(hit.getBlockPos());
            return block instanceof Container && !(block instanceof MenuProvider)
                    ? InteractionResult.FAIL : InteractionResult.PASS;
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            // Keep gems out of death drops. The tick gives a new one after respawn.
            if (entity instanceof ServerPlayer player) removeAll(player.getInventory());
            return true;
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && gemOf(item.getItem()) != null) dropped.add(item);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                showCooldown(handler.getPlayer()));
        ServerTickEvents.END_SERVER_TICK.register(Gems::tick);
    }

    private static void tick(MinecraftServer server) {
        dropped.forEach(ItemEntity::discard);
        dropped.clear();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) continue;
            enforce(player);
            if (server.getTickCount() % 10 == 0) showText(player);
        }
    }

    /** Countdown above the hotbar, and one notice when the gem is ready again. */
    private static void showText(ServerPlayer player) {
        Sin sin = SinData.get(player);
        if (sin == null || !hasGem(sin)) {
            cooling.remove(player.getUUID());
            return;
        }
        // Leave the ability's name on screen for a moment
        if (now(player) < quietUntil.getOrDefault(player.getUUID(), 0L)) return;
        Config.Display display = Config.get().display;
        long left = ticksLeft(player);
        if (left <= 0) {
            if (cooling.remove(player.getUUID()) && display.readyMessage) {
                player.sendSystemMessage(
                        Component.literal(sin.displayName + " Gem ready!").withStyle(sin.color), true);
            }
            return;
        }
        cooling.add(player.getUUID());
        boolean holding = gemOf(player.getMainHandItem()) != null
                || gemOf(player.getOffhandItem()) != null;
        if (display.cooldownText.equals("always")
                || display.cooldownText.equals("holding") && holding) {
            player.sendSystemMessage(Component.literal(
                    sin.displayName + " Gem: " + (left + 19) / 20 + "s").withStyle(sin.color), true);
        }
    }

    /** Exactly one gem of the player's own sin, and only in their own inventory or cursor. */
    private static void enforce(ServerPlayer player) {
        Sin sin = SinData.get(player);
        boolean found = false;
        Inventory inventory = player.getInventory();
        AbstractContainerMenu menu = player.containerMenu;

        // Chests, crafting grids and anything else that is open
        for (Slot slot : menu.slots) {
            if (slot.container == inventory) continue;
            if (gemOf(slot.getItem()) != null) slot.set(ItemStack.EMPTY);
            else stripBundle(slot.getItem());
        }
        ItemStack carried = menu.getCarried();
        if (gemOf(carried) != null) {
            if (gemOf(carried) == sin) found = true;
            else menu.setCarried(ItemStack.EMPTY);
        } else {
            stripBundle(carried);
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            Sin gem = gemOf(stack);
            if (gem == null) {
                stripBundle(stack);
            } else if (gem == sin && !found) {
                found = true;
            } else {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
        if (!found && sin != null && hasGem(sin)) {
            // Fails quietly when the inventory is full and is tried again next tick
            if (inventory.add(create(sin))) showCooldown(player);
        }
    }

    private static void removeAll(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (gemOf(inventory.getItem(i)) != null) inventory.setItem(i, ItemStack.EMPTY);
            else stripBundle(inventory.getItem(i));
        }
    }

    private static void stripBundle(ItemStack stack) {
        BundleContents contents = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (contents == null || contents.itemCopyStream().noneMatch(item -> gemOf(item) != null)) return;
        stack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(
                contents.itemCopyStream().filter(item -> gemOf(item) == null).toList()));
    }

    private static Sin gemOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        String name = data.copyTag().getStringOr(TAG, "");
        for (Sin sin : Sin.values()) {
            if (sin.name().equals(name)) return sin;
        }
        return null;
    }

    private static Identifier gemId(Sin sin) {
        return Identifier.fromNamespaceAndPath(SevenSins.MOD_ID,
                sin.name().toLowerCase(java.util.Locale.ROOT) + "_gem");
    }

    private static ItemStack create(Sin sin) {
        ItemStack stack = new ItemStack(Items.KNOWLEDGE_BOOK);
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG, sin.name());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.ITEM_MODEL, gemId(sin));
        stack.set(DataComponents.ITEM_NAME,
                Component.literal(sin.displayName + " Gem").withStyle(sin.color));
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(DataComponents.USE_COOLDOWN, new UseCooldown(1.0f, Optional.of(gemId(sin))));
        return stack;
    }

    private static void use(ServerPlayer player, ItemStack stack) {
        Sin sin = SinData.get(player);
        if (sin == null || gemOf(stack) != sin || player.isSpectator() || ticksLeft(player) > 0) return;
        int cooldown;
        String ability;
        if (sin == Sin.PRIDE) {
            cooldown = Pride.royalPressure(player);
            ability = "Royal Pressure!";
        } else if (sin == Sin.LUST) {
            cooldown = Lust.charm(player);
            ability = "Charm!";
        } else if (sin == Sin.WRATH) {
            cooldown = Wrath.berserk(player);
            ability = "Berserk!";
        } else if (sin == Sin.GREED) {
            cooldown = Greed.oreSight(player);
            ability = "Ore Sight!";
        } else if (sin == Sin.ENVY) {
            cooldown = Envy.mimic(player);
            // Nothing copied: keep the gem ready and the reason on screen
            if (cooldown == 0) return;
            ability = "Mimic!";
        } else if (sin == Sin.SLOTH) {
            cooldown = Sloth.heavySlumber(player);
            ability = "Heavy Slumber!";
        } else if (sin == Sin.GLUTTONY) {
            cooldown = Gluttony.bite(player);
            if (cooldown == 0) return;
            ability = "Devouring Bite!";
        } else {
            return;
        }
        player.setAttached(READY_AT, now(player) + cooldown);
        quietUntil.put(player.getUUID(), now(player) + 40);
        showCooldown(player);
        player.sendSystemMessage(Component.literal(ability).withStyle(sin.color), true);
    }

    /** A rerolled gem starts on its full cooldown. */
    static void startCooldown(ServerPlayer player, Sin sin) {
        int ticks = switch (sin) {
            case PRIDE -> Config.ticks(Config.get().pride.cooldownSeconds);
            case LUST -> Config.ticks(Config.get().lust.cooldownSeconds);
            case WRATH -> Config.ticks(Config.get().wrath.cooldownSeconds);
            case GREED -> Config.ticks(Config.get().greed.cooldownSeconds);
            case ENVY -> Config.ticks(Config.get().envy.cooldownSeconds);
            case SLOTH -> Config.ticks(Config.get().sloth.cooldownSeconds);
            case GLUTTONY -> Config.ticks(Config.get().gluttony.cooldownSeconds);
            case SICNORP -> 0;
        };
        player.setAttached(READY_AT, now(player) + ticks);
        showCooldown(player);
    }

    private static long now(ServerPlayer player) {
        return player.level().getServer().overworld().getGameTime();
    }

    private static long ticksLeft(ServerPlayer player) {
        Long ready = player.getAttached(READY_AT);
        return ready == null ? 0 : Math.max(0, ready - now(player));
    }

    /** The grey sweep over the hotbar icon. */
    private static void showCooldown(ServerPlayer player) {
        Sin sin = SinData.get(player);
        long left = ticksLeft(player);
        if (sin != null && left > 0) player.getCooldowns().addCooldown(gemId(sin), (int) left);
    }
}
