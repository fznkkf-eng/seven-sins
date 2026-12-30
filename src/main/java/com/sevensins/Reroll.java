package com.sevensins;

import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The Soul of Rebirth. Its recipe is in data/sevensins/recipe. */
public final class Reroll {
    private Reroll() {}

    private static final String TAG = "sevensins_soul";

    public static void init() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!isSoul(player.getItemInHand(hand))) return InteractionResult.PASS;
            if (player instanceof ServerPlayer server && !server.isSpectator()) {
                if (SinData.get(server) == null) {
                    server.sendSystemMessage(Component.literal("Choose a sin first: /sin choose"));
                } else {
                    SinMenu.openReroll(server);
                }
            }
            return InteractionResult.SUCCESS;
        });
    }

    private static boolean isSoul(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().contains(TAG);
    }

    /** Takes one Soul of Rebirth. False if the player no longer has one. */
    static boolean consume(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (isSoul(stack)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Buffs and debuffs follow the saved sin on the next tick; leftovers are removed here. */
    static void afterChange(ServerPlayer player, Sin old, Sin sin) {
        removeLeftovers(player, old);
        Gems.startCooldown(player, sin);
    }

    static void removeLeftovers(ServerPlayer player, Sin old) {
        if (old == Sin.LUST) removeShort(player, MobEffects.HERO_OF_THE_VILLAGE, 60);
        if (old == Sin.SLOTH) removeShort(player, MobEffects.RESISTANCE, 30);
        if (old == Sin.WRATH) {
            removeShort(player, MobEffects.FIRE_RESISTANCE, 60);
            int berserk = Config.ticks(Config.get().wrath.berserkSeconds);
            removeShort(player, MobEffects.STRENGTH, berserk);
            removeShort(player, MobEffects.SPEED, berserk);
            removeShort(player, MobEffects.HASTE, berserk);
        }
    }

    /** Only removes an effect that is as short as the sin's own, to spare long potions. */
    private static void removeShort(ServerPlayer player, Holder<MobEffect> effect, int ticks) {
        MobEffectInstance active = player.getEffect(effect);
        if (active != null && !active.isInfiniteDuration() && active.getDuration() <= ticks) {
            player.removeEffect(effect);
        }
    }
}
