package com.sevensins;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/** Pride: buffs, passive, debuffs and Royal Pressure. */
public final class Pride {
    private Pride() {}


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
        SinAttributes.set(player, Attributes.MAX_HEALTH, ID,
                Config.get().pride.extraHearts * 2, AttributeModifier.Operation.ADD_VALUE, pride);
        SinAttributes.set(player, Attributes.KNOCKBACK_RESISTANCE, ID,
                Config.get().pride.knockbackResistance, AttributeModifier.Operation.ADD_VALUE, pride);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Applies to everything a Pride player deals: melee, arrows, explosions. */
    public static float damageMultiplier(ServerPlayer attacker) {
        if (SinData.get(attacker) != Sin.PRIDE) return 1;
        float health = attacker.getHealth() / attacker.getMaxHealth();
        Config.Pride config = Config.get().pride;
        float multiplier = 1 + (float) config.damageBonus;
        if (health > config.highHealth) multiplier += (float) config.highHealthBonus;
        if (health < config.lowHealth) multiplier -= (float) config.lowHealthPenalty;
        return Math.max(0, multiplier);
    }

    public static float healingMultiplier(ServerPlayer player) {
        return SinData.get(player) == Sin.PRIDE ? 1 - (float) Config.get().pride.healingPenalty : 1;
    }

    /** Returns the cooldown in ticks. */
    static int royalPressure(ServerPlayer player) {
        Config.Pride config = Config.get().pride;
        int duration = Config.ticks(config.effectSeconds);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(config.radius), target -> affects(player, target))) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, config.slownessLevel - 1), player);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, config.weaknessLevel - 1), player);
        }
        player.level().sendParticles(ParticleTypes.WITCH,
                player.getX(), player.getY() + 1, player.getZ(), 80, 3, 0.5, 3, 0);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 1.0f, 0.6f);
        return Config.ticks(config.cooldownSeconds);
    }

    private static boolean affects(ServerPlayer owner, LivingEntity target) {
        if (target == owner || !target.isAlive() || owner.distanceTo(target) > Config.get().pride.radius) return false;
        if (target instanceof Enemy) return true;
        return target instanceof ServerPlayer other && !other.isCreative() && !other.isSpectator()
                && !SinTeams.areTeammates(owner, other);
    }
}
