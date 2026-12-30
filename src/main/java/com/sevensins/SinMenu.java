package com.sevensins;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The sin menu: a chest screen whose title is a huge picture that hides the chest, with
 * invisible items as buttons, so players need no mod. The player's own items are not
 * sent to the client while it is open, or they would be drawn over the card.
 */
public final class SinMenu {
    private SinMenu() {}

    private static final int LEFT = 45;       // row 6, first column
    private static final int RIGHT = 53;      // row 6, last column
    private static final int CANCEL = 8;      // row 1, last column, only when rerolling
    private static final int CANCEL_GLYPH = 0xE3F0;

    public static void open(ServerPlayer player) {
        showPage(player, 0, false);
    }

    /** Opened by a Soul of Rebirth: the current sin is left out. */
    public static void openReroll(ServerPlayer player) {
        Sin current = SinData.get(player);
        showPage(player, current != null && current.ordinal() == 0 ? 1 : 0, true);
    }

    private static void showPage(ServerPlayer player, int index, boolean reroll) {
        SinEffects.switchTo(player, Sin.values()[index]);
        show(player, index, false, reroll);
    }

    public static void close(ServerPlayer player) {
        SinEffects.cancel(player);
        if (player.containerMenu instanceof Menu) player.closeContainer();
    }

    private static void show(ServerPlayer player, int index, boolean confirm, boolean reroll) {
        Component title = picture(index, confirm, reroll && !confirm);
        if (player.containerMenu instanceof Menu menu) {
            // Same window with a new title, so it does not flicker or move the mouse
            menu.fill(index, confirm);
            player.connection.send(new ClientboundOpenScreenPacket(menu.containerId, MenuType.GENERIC_9x6, title));
            menu.hide();
        } else {
            player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> {
                Menu menu = new Menu(id, inventory, player, reroll);
                menu.fill(index, confirm);
                return menu;
            }, title));
            if (player.containerMenu instanceof Menu menu) menu.hide();
        }
    }

    /** Backdrop, card and both buttons. Positions are GUI pixels from the chest's corner. */
    private static Component picture(int index, boolean confirm, boolean cancel) {
        int first = 0xE000 + index * 16;
        Canvas canvas = new Canvas();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 5; column++) {
                canvas.draw(first + 10 + row, -552 + column * 256, 257);
            }
        }
        for (int tile = 0; tile < 6; tile++) {
            canvas.draw(first + tile, 24 + (tile % 2) * 64, 65);
        }
        canvas.draw(first + (confirm ? 8 : 6), 7, 19);
        canvas.draw(first + (confirm ? 9 : 7), 151, 19);
        if (cancel) canvas.draw(CANCEL_GLYPH, 151, 19);

        JsonObject json = new JsonObject();
        json.addProperty("text", canvas.text.toString());
        json.addProperty("font", "sevensins:cards");
        json.addProperty("color", "white");
        json.addProperty("shadow_color", 0);
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    private static final class Canvas {
        final StringBuilder text = new StringBuilder();
        private int cursor = 8;               // where the chest title starts

        void draw(int glyph, int x, int advance) {
            int move = x - cursor;
            int base = move < 0 ? 0xF920 : 0xF900;
            for (int bit = 0; bit < 11; bit++) {
                if ((Math.abs(move) & 1 << bit) != 0) text.append((char) (base + bit));
            }
            text.append((char) glyph);
            cursor = x + advance;
        }
    }

    private static ItemStack button(String name) {
        ItemStack stack = new ItemStack(Items.PAPER);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "blank"));
        stack.set(DataComponents.ITEM_NAME, Component.literal(name));
        return stack;
    }

    private static final class Menu extends ChestMenu {
        private final SimpleContainer buttons;
        private final ServerPlayer viewer;
        private int index;
        private boolean confirm;
        private final boolean reroll;

        Menu(int id, Inventory inventory, ServerPlayer viewer, boolean reroll) {
            this(id, inventory, new SimpleContainer(54), viewer, reroll);
        }

        private Menu(int id, Inventory inventory, SimpleContainer buttons, ServerPlayer viewer,
                boolean reroll) {
            super(MenuType.GENERIC_9x6, id, inventory, buttons, 6);
            this.buttons = buttons;
            this.viewer = viewer;
            this.reroll = reroll;
        }

        /** Sends the buttons, and empty slots in place of the player's inventory. */
        void hide() {
            List<ItemStack> items = new ArrayList<>();
            for (int slot = 0; slot < slots.size(); slot++) {
                items.add(slot < 54 ? buttons.getItem(slot).copy() : ItemStack.EMPTY);
            }
            viewer.connection.send(new ClientboundContainerSetContentPacket(
                    containerId, incrementStateId(), items, ItemStack.EMPTY));
        }

        @Override
        public void sendAllDataToRemote() {
            hide();
        }

        /** Normal syncing would show the inventory again. */
        @Override
        public void broadcastChanges() {}

        /** Give the client its real inventory back. */
        @Override
        public void removed(Player player) {
            super.removed(player);
            viewer.level().getServer().execute(viewer.inventoryMenu::sendAllDataToRemote);
        }

        void fill(int index, boolean confirm) {
            this.index = index;
            this.confirm = confirm;
            buttons.clearContent();
            String name = Sin.values()[index].displayName;
            buttons.setItem(LEFT, button(confirm ? "Become " + name : "Previous"));
            buttons.setItem(RIGHT, button(confirm ? "Cancel" : "Next"));
            if (!confirm) {                   // clicking anywhere on the card chooses it
                for (int slot = 0; slot < 54; slot++) {
                    if (slot % 9 != 0 && slot % 9 != 8) buttons.setItem(slot, button("Choose " + name));
                }
                if (reroll) buttons.setItem(CANCEL, button("Cancel"));
            }
        }

        /** Never calls super, so nothing in this window can be moved. */
        @Override
        public void clicked(int slot, int mouseButton, ClickType type, Player who) {
            if (!(who instanceof ServerPlayer player)) return;
            hide();
            if (type != ClickType.PICKUP || slot < 0 || slot >= 54 || buttons.getItem(slot).isEmpty()) return;
            // Act after the click has finished being handled
            player.level().getServer().execute(() -> press(player, slot));
        }

        private void press(ServerPlayer player, int slot) {
            if (player.containerMenu != this || !player.isAlive()) return;
            Sin current = SinData.get(player);
            // First choice needs no sin yet, a reroll needs one
            if (reroll == (current == null)) return;
            if (!confirm) {
                if (reroll && slot == CANCEL) close(player);
                else if (slot == LEFT) showPage(player, step(current, -1), reroll);
                else if (slot == RIGHT) showPage(player, step(current, 1), reroll);
                else show(player, index, true, reroll);
            } else if (slot == RIGHT) {
                show(player, index, false, reroll);
            } else if (slot == LEFT) {
                Sin sin = Sin.values()[index];
                if (sin == current) return;
                // Taking the item and changing the sin happen together, or not at all
                if (reroll && !Reroll.consume(player)) {
                    close(player);
                    return;
                }
                close(player);
                SinData.set(player, sin);
                SinTeams.join(player, sin);
                if (reroll) Reroll.afterChange(player, current, sin);
                SinEffects.bind(player, sin);
            }
        }

        /** The next card in that direction, skipping the current sin. */
        private int step(Sin current, int direction) {
            int next = index;
            do {
                next = Math.floorMod(next + direction, Sin.PUBLIC);
            } while (Sin.values()[next] == current);
            return next;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }
}
