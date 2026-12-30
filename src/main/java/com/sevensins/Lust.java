package com.sevensins;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/** Lust: buffs, passive, debuffs and Charm. */
public final class Lust {
    private Lust() {}


    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "lust");

    private static final Map<UUID, Integer> charmUntil = new HashMap<>();
    private static final Map<UUID, Integer> healedAt = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Lust::tick);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> update(player));

        // Passive: hitting an enemy heals a little
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
            if (taken <= 0 || !(source.getEntity() instanceof ServerPlayer attacker)
                    || source.getDirectEntity() != attacker || !affects(attacker, victim)) return;
            int now = attacker.level().getServer().getTickCount();
            Integer last = healedAt.get(attacker.getUUID());
            if (SinData.get(attacker) == Sin.LUST && (last == null || now - last >= Config.ticks(Config.get().lust.hitHealDelaySeconds))) {
                healedAt.put(attacker.getUUID(), now);
                attacker.heal((float) Config.get().lust.hitHeal);
            }
        });
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        Config.Lust config = Config.get().lust;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
            if (SinData.get(player) != Sin.LUST || !player.isAlive()) {
                charmUntil.remove(player.getUUID());
                continue;
            }
            if (now % Config.ticks(config.regenEverySeconds) == 0 && nearOthers(player)) {
                player.heal((float) config.regenAmount);
            }
            // Better villager prices: vanilla already discounts for a village hero
            if (now % 20 == 0) {
                player.addEffect(new MobEffectInstance(
                        MobEffects.HERO_OF_THE_VILLAGE, 60, config.villagerDiscountLevel - 1, true, false, false));
            }
            Integer until = charmUntil.get(player.getUUID());
            if (until != null && now < until) calm(player);
        }
    }

    private static boolean nearOthers(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(ServerPlayer.class,
                player.getBoundingBox().inflate(Config.get().lust.regenRadius),
                other -> other != player && !other.isSpectator()).isEmpty();
    }

    /** Mobs forget a charming player. */
    private static void calm(ServerPlayer player) {
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(Config.get().lust.calmRadius), mob -> mob.getTarget() == player)) {
            mob.setTarget(null);
        }
    }

    private static void update(ServerPlayer player) {
        boolean lust = SinData.get(player) == Sin.LUST;
        SinAttributes.set(player, Attributes.MOVEMENT_SPEED, ID, Config.get().lust.speedBonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, lust);
        SinAttributes.set(player, Attributes.MAX_HEALTH, ID, -Config.get().lust.lostHearts * 2,
                AttributeModifier.Operation.ADD_VALUE, lust);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Only direct hits count as melee, so arrows are not weakened. */
    public static float damageMultiplier(ServerPlayer attacker, DamageSource source) {
        return SinData.get(attacker) == Sin.LUST && source.getDirectEntity() == attacker 
                ? 1 - (float) Config.get().lust.meleePenalty : 1;
    }

    /** Returns the cooldown in ticks. */
    static int charm(ServerPlayer player) {
        Config.Lust config = Config.get().lust;
        charmUntil.put(player.getUUID(), player.level().getServer().getTickCount()
                + Config.ticks(config.charmSeconds));
        calm(player);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(config.charmRadius),
                target -> target.isAlive() && player.distanceTo(target) <= config.charmRadius
                        && affects(player, target))) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Config.ticks(config.slowSeconds),
                    config.slownessLevel - 1), player);
        }
        player.level().sendParticles(ParticleTypes.HEART,
                player.getX(), player.getY() + 1, player.getZ(), 40, 3, 0.5, 3, 0);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.5f, 0.7f);
        return Config.ticks(config.cooldownSeconds);
    }

    /** Hostile mobs, and players who are not teammates. */
    private static boolean affects(ServerPlayer owner, LivingEntity target) {
        if (target == owner) return false;
        if (target instanceof Enemy) return true;
        return target instanceof ServerPlayer other && !other.isCreative() && !other.isSpectator()
                && !SinTeams.areTeammates(owner, other);
    }
}
