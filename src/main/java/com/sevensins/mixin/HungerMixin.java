package com.sevensins.mixin;

import com.sevensins.Gluttony;
import com.sevensins.Sloth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Sloth drains hunger more slowly, Gluttony faster. */
@Mixin(Player.class)
public abstract class HungerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float sevensins$slothHunger(float amount) {
        return (Object) this instanceof ServerPlayer player
                ? amount * Sloth.exhaustionMultiplier(player)
                        * Gluttony.exhaustionMultiplier(player) : amount;
    }
}
