package com.sevensins.mixin;

import com.sevensins.Envy;
import com.sevensins.Lust;
import com.sevensins.Pride;
import com.sevensins.Wrath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Damage changes from sins, and Pride's weaker healing. */
@Mixin(LivingEntity.class)
public abstract class CombatMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float sevensins$prideDamage(float amount, ServerLevel level, DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer attacker && attacker != (Object) this) {
            amount *= Pride.damageMultiplier(attacker) * Lust.damageMultiplier(attacker, source)
                    * Wrath.damageMultiplier(attacker, source)
                    * Envy.damageMultiplier(attacker, (LivingEntity) (Object) this);
        }
        if ((Object) this instanceof ServerPlayer victim) {
            amount *= Wrath.damageTakenMultiplier(victim);
        }
        return amount;
    }

    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float sevensins$prideHealing(float amount) {
        return (Object) this instanceof ServerPlayer player
                ? amount * Pride.healingMultiplier(player) : amount;
    }
}
