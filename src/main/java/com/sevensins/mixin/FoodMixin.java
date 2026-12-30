package com.sevensins.mixin;

import com.sevensins.Gluttony;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gluttony: food restores more. */
@Mixin(FoodProperties.class)
public abstract class FoodMixin {
    @Inject(method = "onConsume", at = @At("TAIL"))
    private void sevensins$extraFood(Level level, LivingEntity entity, ItemStack stack,
            Consumable consumable, CallbackInfo callback) {
        if (entity instanceof ServerPlayer player) {
            Gluttony.eatExtra(player, ((FoodProperties) (Object) this).nutrition());
        }
    }
}
