package com.sevensins;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/** The tutorial book every player gets once. */
public final class Tutorial {
    private Tutorial() {}

    private static final AttachmentType<Boolean> GIVEN = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "got_book"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    /** Title and text of each page. Built each time, so it shows the config's numbers. */
    private static String[][] pages() {
        Config c = Config.get();
        return new String[][] {
            {"Seven Sins", "Pick one sin. It is\nyour race and your\nteam.\n\nMenu closed? Type\n/sin choose\n\nInside: the sins,\ngems, rerolling,\ncommands and rules."},
            {"Gems", "Each sin has one\ngem. Right-click it\nto use its ability.\n\nAfter a use it has a\ncooldown, shown on\nyour screen.\n\nGems can't be\ndropped, traded or\nstored, and return\nafter death."},
            {"Pride", "BUFFS\n+" + num(c.pride.extraHearts) + " hearts\n+" + pct(c.pride.damageBonus) + " damage\n+" + pct(c.pride.knockbackResistance) + " knockback\nresistance\n\nPASSIVE\nMore damage above\n" + pct(c.pride.highHealth) + " health"},
            {"Pride", "DEBUFFS\n" + pct(c.pride.healingPenalty) + " less healing\nWeaker below " + pct(c.pride.lowHealth) + "\nhealth\n\nGEM\nRoyal Pressure (" + num(c.pride.cooldownSeconds) + "s)\nSlows and weakens\nnearby enemies"},
            {"Lust", "BUFFS\n+" + pct(c.lust.speedBonus) + " speed\nRegen near others\nBetter trades\n\nPASSIVE\nHits heal you a\nlittle"},
            {"Lust", "DEBUFFS\n" + num(c.lust.lostHearts) + " less heart\n" + pct(c.lust.meleePenalty) + " less melee\ndamage\n\nGEM\nCharm (" + num(c.lust.cooldownSeconds) + "s)\nMobs stop targeting\nyou, enemies slow"},
            {"Wrath", "BUFFS\n+" + pct(c.wrath.meleeBonus) + " melee damage\n+" + pct(c.wrath.attackSpeedBonus) + " attack speed\nFire resistance\n\nPASSIVE\nMore damage as\nhealth drops"},
            {"Wrath", "DEBUFFS\nTake " + pct(c.wrath.extraDamageTaken) + " more\ndamage\nHunger drains a\nbit faster\n\nGEM\nBerserk (" + num(c.wrath.cooldownSeconds) + "s)\nGo berserk for " + num(c.wrath.berserkSeconds) + "\nseconds"},
            {"Greed", "BUFFS\n+" + c.greed.fortuneBonus + " Fortune\n+" + c.greed.lootingBonus + " Looting\nMore XP\n\nPASSIVE\nNearby items are\npulled to you"},
            {"Greed", "DEBUFFS\n" + num(c.greed.lostHearts) + " less heart\n" + pct(c.greed.speedPenalty) + " slower\n\nGEM\nOre Sight (" + num(c.greed.cooldownSeconds) + "s)\nShows nearby ores\nfor " + num(c.greed.sightSeconds) + " seconds"},
            {"Envy", "BUFFS\nNight vision\nWater breathing\n+" + pct(c.envy.speedBonus) + " speed\n\nPASSIVE\nMore damage to\nplayers with more\nhealth than you"},
            {"Envy", "DEBUFFS\n" + pct(c.envy.weakerPenalty) + " less damage to\nweaker targets\n" + num(c.envy.lostHearts) + " less heart\n\nGEM\nMimic (" + num(c.envy.cooldownSeconds) + "s)\nCopies one good\neffect from a target"},
            {"Sloth", "BUFFS\n+" + num(c.sloth.extraHearts) + " hearts\nResistance while\nsneaking\nSlower hunger\n\nPASSIVE\nRegen while\nstanding still"},
            {"Sloth", "DEBUFFS\n" + pct(c.sloth.speedPenalty) + " slower\n" + pct(c.sloth.miningPenalty) + " slower mining\n\nGEM\nHeavy Slumber (" + num(c.sloth.cooldownSeconds) + "s)\nHeavily slows an\narea for " + num(c.sloth.slowSeconds) + " seconds"},
            {"Gluttony", "BUFFS\n+" + num(c.gluttony.extraHearts) + " hearts\nFood restores more\nNo poison or hunger\neffects\n\nPASSIVE\nMob kills restore\nfood and health"},
            {"Gluttony", "DEBUFFS\nHunger drains\nfaster\n" + pct(c.gluttony.speedPenalty) + " slower\n\nGEM\nDevouring Bite (" + num(c.gluttony.cooldownSeconds) + "s)\nA bite that steals\nhealth"},
            {"Rerolling", "Craft a Soul of\nRebirth, then\nright-click it.\n\nPick a new sin and\npress Confirm.\nCancel keeps your\nsin and the item.\n\nYour new gem starts\non cooldown."},
            {"Recipe", "N G N\nT S T\nN G N\n\nN: netherite ingot\nG: enchanted golden\napple\nT: totem of undying\nS: nether star"},
            {"Commands", "/sin choose\nPick your first sin\n\n/sin book\nGet this book again\n\nAdmins can set or\nreset a player's\nsin."},
            {"Server Rules", "1. Teammates can't\nhurt each other.\n\n2. You keep your\nsin until you use a\nSoul of Rebirth or\nan admin changes it.\n\n3. Don't try to\ncopy or trade gems."}
    };
    }

    private static String num(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    private static String pct(double fraction) {
        return num(Math.round(fraction * 1000) / 10.0) + "%";
    }

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            if (!Boolean.TRUE.equals(player.getAttached(GIVEN))) {
                give(player);
                player.setAttached(GIVEN, true);
            }
        });
    }

    /** Puts a copy in the inventory, or at the player's feet if it is full. */
    public static void give(ServerPlayer player) {
        List<Filterable<Component>> pages = new ArrayList<>();
        for (String[] page : pages()) {
            Component title = Component.literal(page[0])
                    .withStyle(ChatFormatting.BOLD, ChatFormatting.DARK_RED);
            Component body = Component.literal("\n\n" + page[1]);
            pages.add(Filterable.passThrough(Component.empty().append(title).append(body)));
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(
                Filterable.passThrough("Seven Sins Guide"), "Server", 0, pages, true));
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
    }
}
