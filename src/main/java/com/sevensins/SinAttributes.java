package com.sevensins;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** Adds, removes or updates a sin's modifier, so /sin reload reaches players at once. */
final class SinAttributes {
    private SinAttributes() {}

    static void set(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount,
            AttributeModifier.Operation operation, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        AttributeModifier old = instance.getModifier(id);
        if (old != null && (!on || old.amount() != amount)) {
            instance.removeModifier(id);
            old = null;
        }
        if (on && old == null) {
            instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }
}
