package com.sevensins.mixin;

import com.sevensins.Greed;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Greed: more XP. */
@Mixin(Player.class)
public abstract class XpMixin {
    @ModifyVariable(method = "giveExperiencePoints", at = @At("HEAD"), argsOnly = true)
    private int sevensins$greedXp(int amount) {
        return (Object) this instanceof ServerPlayer player ? Greed.bonusXp(player, amount) : amount;
    }
}
