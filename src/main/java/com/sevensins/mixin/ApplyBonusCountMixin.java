package com.sevensins.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.sevensins.Config;
import com.sevensins.Greed;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Greed: +1 Fortune on ore and crop drops. */
@Mixin(ApplyBonusCount.class)
public abstract class ApplyBonusCountMixin {
    @ModifyExpressionValue(method = "run",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel"))
    private int sevensins$greedLevel(int level, @Local(argsOnly = true) LootContext context) {
        return Greed.is(context.getOptionalParameter(LootContextParams.THIS_ENTITY)) 
                ? level + Config.get().greed.fortuneBonus : level;
    }
}
