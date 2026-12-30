package com.sevensins.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.sevensins.Config;
import com.sevensins.Greed;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.BonusLevelTableCondition;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Greed: +1 Fortune on chance drops such as flint and saplings. */
@Mixin(BonusLevelTableCondition.class)
public abstract class BonusLevelTableConditionMixin {
    @ModifyExpressionValue(method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/item/ItemStack;)I"))
    private int sevensins$greedLevel(int level, @Local(argsOnly = true) LootContext context) {
        return Greed.is(context.getOptionalParameter(LootContextParams.THIS_ENTITY)) 
                ? level + Config.get().greed.fortuneBonus : level;
    }
}
