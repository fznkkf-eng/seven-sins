package com.sevensins;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

/** Sloth: buffs, passive, debuffs and Heavy Slumber. */
public final class Sloth {
    private Sloth() {}


    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "sloth");

    private record Still(Vec3 position, int since) {}

    private static final Map<UUID, Still> still = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Sloth::tick);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
            update(player);
            if (!alive && SinData.get(player) == Sin.SLOTH) player.setHealth(player.getMaxHealth());
        });
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        Config.Sloth config = Config.get().sloth;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
            if (SinData.get(player) != Sin.SLOTH || !player.isAlive()) {
                still.remove(player.getUUID());
                continue;
            }
            if (player.isShiftKeyDown() && now % 5 == 0) {
                player.addEffect(new MobEffectInstance(
                        MobEffects.RESISTANCE, 30, config.sneakResistanceLevel - 1, true, false, true));
            }
            Still last = still.get(player.getUUID());
            if (last == null || last.position().distanceToSqr(player.position()) > 0.001) {
                still.put(player.getUUID(), new Still(player.position(), now));
            } else if (now - last.since() >= Config.ticks(config.stillSeconds)
                    && now % Config.ticks(config.regenEverySeconds) == 0) {
                player.heal((float) config.regenAmount);
            }
        }
    }

    private static void update(ServerPlayer player) {
        boolean sloth = SinData.get(player) == Sin.SLOTH;
        SinAttributes.set(player, Attributes.MAX_HEALTH, ID, Config.get().sloth.extraHearts * 2, AttributeModifier.Operation.ADD_VALUE, sloth);
        SinAttributes.set(player, Attributes.MOVEMENT_SPEED, ID, -Config.get().sloth.speedPenalty,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, sloth);
        SinAttributes.set(player, Attributes.BLOCK_BREAK_SPEED, ID, -Config.get().sloth.miningPenalty,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, sloth);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    public static float exhaustionMultiplier(ServerPlayer player) {
        return SinData.get(player) == Sin.SLOTH 
                ? 1 - (float) Config.get().sloth.hungerReduction : 1;
    }

    /** Returns the cooldown in ticks. */
    static int heavySlumber(ServerPlayer player) {
        Config.Sloth config = Config.get().sloth;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(config.radius), target -> affects(player, target))) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Config.ticks(config.slowSeconds),
                    config.slownessLevel - 1), player);
        }
        player.level().sendParticles(ParticleTypes.CLOUD,
                player.getX(), player.getY() + 0.5, player.getZ(), 120, 4, 0.3, 4, 0.01);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE,
                SoundSource.PLAYERS, 1.2f, 0.5f);
        return Config.ticks(config.cooldownSeconds);
    }

    private static boolean affects(ServerPlayer owner, LivingEntity target) {
        if (target == owner || !target.isAlive() || owner.distanceTo(target) > Config.get().sloth.radius) return false;
        if (target instanceof Enemy) return true;
        return target instanceof ServerPlayer other && !other.isCreative() && !other.isSpectator()
                && !SinTeams.areTeammates(owner, other);
    }
}
