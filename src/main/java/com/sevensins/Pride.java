package com.sevensins;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/** Pride: buffs, passive, debuffs and Royal Pressure. Numbers move to the config in step 14. */
public final class Pride {
    private Pride() {}

    private static final double EXTRA_HEALTH = 4;          // 2 hearts
    private static final double KNOCKBACK_RESISTANCE = 0.1;
    private static final float DAMAGE_BONUS = 0.10f;
    private static final float HIGH_HEALTH = 0.8f;
    private static final float HIGH_HEALTH_BONUS = 0.10f;
    private static final float LOW_HEALTH = 0.3f;
    private static final float LOW_HEALTH_PENALTY = 0.15f;
    private static final float HEALING = 0.9f;
    private static final double RADIUS = 8;
    private static final int EFFECT_TICKS = 20 * 5;
    private static final int COOLDOWN_TICKS = 20 * 45;

    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "pride");

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server ->
                server.getPlayerList().getPlayers().forEach(Pride::update));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
            update(player);
            if (!alive && SinData.get(player) == Sin.PRIDE) player.setHealth(player.getMaxHealth());
        });
    }

    private static void update(ServerPlayer player) {
        boolean pride = SinData.get(player) == Sin.PRIDE;
        set(player, Attributes.MAX_HEALTH, EXTRA_HEALTH, pride);
        set(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE, pride);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void set(ServerPlayer player, Holder<Attribute> attribute, double amount, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (on && !instance.hasModifier(ID)) {
            instance.addPermanentModifier(
                    new AttributeModifier(ID, amount, AttributeModifier.Operation.ADD_VALUE));
        } else if (!on && instance.hasModifier(ID)) {
            instance.removeModifier(ID);
        }
    }

    /** Applies to everything a Pride player deals: melee, arrows, explosions. */
    public static float damageMultiplier(ServerPlayer attacker) {
        if (SinData.get(attacker) != Sin.PRIDE) return 1;
        float health = attacker.getHealth() / attacker.getMaxHealth();
        float multiplier = 1 + DAMAGE_BONUS;
        if (health > HIGH_HEALTH) multiplier += HIGH_HEALTH_BONUS;
        if (health < LOW_HEALTH) multiplier -= LOW_HEALTH_PENALTY;
        return multiplier;
    }

    public static float healingMultiplier(ServerPlayer player) {
        return SinData.get(player) == Sin.PRIDE ? HEALING : 1;
    }

    /** Returns the cooldown in ticks. */
    static int royalPressure(ServerPlayer player) {
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(RADIUS), target -> affects(player, target))) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, EFFECT_TICKS, 1), player);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EFFECT_TICKS, 0), player);
        }
        player.level().sendParticles(ParticleTypes.WITCH,
                player.getX(), player.getY() + 1, player.getZ(), 80, 3, 0.5, 3, 0);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 1.0f, 0.6f);
        return COOLDOWN_TICKS;
    }

    private static boolean affects(ServerPlayer owner, LivingEntity target) {
        if (target == owner || !target.isAlive() || owner.distanceTo(target) > RADIUS) return false;
        if (target instanceof Enemy) return true;
        return target instanceof ServerPlayer other && !other.isCreative() && !other.isSpectator()
                && !SinTeams.areTeammates(owner, other);
    }
}
