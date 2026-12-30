package com.sevensins;

import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public enum Sin {
    PRIDE("Pride", ChatFormatting.DARK_PURPLE, Items.PURPLE_DYE),
    LUST("Lust", ChatFormatting.DARK_RED, Items.NETHER_WART),
    WRATH("Wrath", ChatFormatting.RED, Items.RED_DYE),
    GREED("Greed", ChatFormatting.BLUE, Items.BLUE_DYE),
    ENVY("Envy", ChatFormatting.GREEN, Items.GREEN_DYE),
    SLOTH("Sloth", ChatFormatting.GRAY, Items.GRAY_DYE),
    GLUTTONY("Gluttony", ChatFormatting.GOLD, Items.ORANGE_DYE),
    /** Secret: never in the menu, only given by an operator. Keep it after the seven. */
    SICNORP("Sicnorp", ChatFormatting.BLACK, Items.BLACK_DYE);

    /** How many sins players can pick. */
    public static final int PUBLIC = 7;

    public final String displayName;
    public final ChatFormatting color;
    public final Item icon;

    Sin(String displayName, ChatFormatting color, Item icon) {
        this.displayName = displayName;
        this.color = color;
        this.icon = icon;
    }
}
