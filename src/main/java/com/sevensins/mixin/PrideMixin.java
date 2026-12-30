package com.sevensins.mixin;

import com.sevensins.Pride;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Pride's damage changes and weaker healing. */
@Mixin(LivingEntity.class)
public abstract class PrideMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float sevensins$prideDamage(float amount, ServerLevel level, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != (Object) this) {
            return amount * Pride.damageMultiplier(attacker);
        }
        return amount;
    }

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float sevensins$prideHealing(float amount) {
        return (Object) this instanceof ServerPlayer player
                ? amount * Pride.healingMultiplier(player) : amount;
    }
}
