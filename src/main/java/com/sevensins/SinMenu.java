package com.sevensins;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;

/** Card menu built on vanilla dialogs, so players need no mod. */
public final class SinMenu {
    private SinMenu() {}

    public static void open(ServerPlayer player) {
        showPage(player, 0);
    }

    public static void showPage(ServerPlayer player, int index) {
        // SinEffects draws the card over the next few ticks
        SinEffects.switchTo(player, Sin.values()[index]);
    }

    /** One frame of the card page. popStep -1 is the card at its normal size. */
    static void showPageFrame(ServerPlayer player, Sin sin, int popStep, String tint) {
        int count = Sin.PUBLIC;
        int index = sin.ordinal();
        JsonObject dialog = base("minecraft:multi_action", "Choose your sin", sin, popStep, tint);
        JsonArray actions = new JsonArray();
        actions.add(button("\u25C0", 40, "sin page " + ((index + count - 1) % count + 1)));
        actions.add(button("Choose " + sin.displayName, 110, "sin pick " + (index + 1)));
        actions.add(button("\u25B6", 40, "sin page " + ((index + 1) % count + 1)));
        dialog.add("actions", actions);
        dialog.addProperty("columns", 3);
        show(player, dialog);
    }

    public static void showConfirm(ServerPlayer player, int index) {
        Sin sin = Sin.values()[index];
        SinEffects.cancel(player);
        JsonObject dialog = base("minecraft:confirmation", "Become " + sin.displayName + "?", sin, -1, "white");
        dialog.add("yes", button("Confirm", 100, "sin confirm " + (index + 1)));
        dialog.add("no", button("Cancel", 100, "sin page " + (index + 1)));
        show(player, dialog);
    }

    public static void close(ServerPlayer player) {
        SinEffects.cancel(player);
        SinEffects.run(player, "dialog clear " + player.getScoreboardName());
    }

    private static JsonObject base(String type, String title, Sin sin, int popStep, String tint) {
        JsonObject dialog = new JsonObject();
        dialog.addProperty("type", type);
        dialog.addProperty("title", title);
        dialog.addProperty("pause", false);
        dialog.addProperty("after_action", "none");
        dialog.addProperty("can_close_with_escape", true);

        // The card is six picture tiles in a custom font: 2 wide, 3 high
        StringBuilder card = new StringBuilder();
        for (int tile = 0; tile < 6; tile++) {
            int first = popStep < 0 ? 0xE000 : 0xE100 + popStep * 42;
            card.append((char) (first + sin.ordinal() * 6 + tile));
            if (tile % 2 == 0) card.append('\uF801');
            else if (tile < 5) card.append(popStep < 0 ? '\uF802' : (char) (0xF810 + popStep));
        }
        JsonObject picture = new JsonObject();
        picture.addProperty("text", card.toString());
        picture.addProperty("font", "sevensins:cards");
        picture.addProperty("color", tint);
        picture.addProperty("shadow_color", 0);

        JsonArray extra = new JsonArray();
        extra.add(picture);
        JsonObject contents = new JsonObject();
        contents.addProperty("text", "");
        contents.add("extra", extra);
        // Empty lines make room below the text line for the picture
        JsonObject space = new JsonObject();
        space.addProperty("text", "\n".repeat(21) + " ");
        extra.add(space);

        JsonObject body = new JsonObject();
        body.addProperty("type", "minecraft:plain_message");
        body.add("contents", contents);
        body.addProperty("width", 200);
        JsonArray bodies = new JsonArray();
        bodies.add(body);
        dialog.add("body", bodies);
        return dialog;
    }

    private static JsonObject button(String label, int width, String command) {
        JsonObject action = new JsonObject();
        action.addProperty("type", "run_command");
        action.addProperty("command", command);
        JsonObject button = new JsonObject();
        button.addProperty("label", label);
        button.addProperty("width", width);
        button.add("action", action);
        return button;
    }

    private static void show(ServerPlayer player, JsonObject dialog) {
        SinEffects.run(player, "dialog show " + player.getScoreboardName() + " " + dialog);
    }
}
