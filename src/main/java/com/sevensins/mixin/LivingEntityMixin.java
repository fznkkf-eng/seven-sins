package com.sevensins.mixin;

import com.sevensins.Sin;
import com.sevensins.SinData;
import com.sevensins.SinTeams;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Splash and lingering potions apply effects without damage, so block those here. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true)
    private void sevensins$blockTeammateEffects(MobEffectInstance effect, Entity source,
            CallbackInfoReturnable<Boolean> callback) {
        if (effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) return;
        boolean foodImmune = (Object) this instanceof ServerPlayer glutton
                && SinData.get(glutton) == Sin.GLUTTONY
                && (effect.getEffect().equals(MobEffects.POISON) || effect.getEffect().equals(MobEffects.HUNGER));
        // Sicnorp has no debuffs at all
        boolean immune = (Object) this instanceof ServerPlayer player && SinData.get(player) == Sin.SICNORP;
        if (immune || foodImmune || SinTeams.areTeammates(source, (Entity) (Object) this)) {
            callback.setReturnValue(false);
        }
    }
}
