package com.sevensins;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Envy: buffs, passive, debuffs and Mimic. */
public final class Envy {
    private Envy() {}

    // Night vision flashes below 10 seconds left, so keep well above that
    private static final int BUFF_TICKS = 20 * 20;

    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "envy");

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Envy::tick);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> update(player));
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
            if (SinData.get(player) == Sin.ENVY && player.isAlive() && server.getTickCount() % 20 == 0) {
                buff(player, MobEffects.NIGHT_VISION);
                buff(player, MobEffects.WATER_BREATHING);
            }
        }
    }

    private static void buff(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, BUFF_TICKS, 0, true, false, false));
    }

    private static void update(ServerPlayer player) {
        boolean envy = SinData.get(player) == Sin.ENVY;
        // The speed modifier also tells us the player was Envy a moment ago
        if (!envy && player.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(ID)) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            player.removeEffect(MobEffects.WATER_BREATHING);
        }
        SinAttributes.set(player, Attributes.MOVEMENT_SPEED, ID, Config.get().envy.speedBonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, envy);
        SinAttributes.set(player, Attributes.MAX_HEALTH, ID, -Config.get().envy.lostHearts * 2, AttributeModifier.Operation.ADD_VALUE, envy);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Compares current health: bonus against stronger players, penalty against anything weaker. */
    public static float damageMultiplier(ServerPlayer attacker, LivingEntity victim) {
        if (SinData.get(attacker) != Sin.ENVY) return 1;
        if (victim.getHealth() < attacker.getHealth()) return 1 - (float) Config.get().envy.weakerPenalty;
        if (victim instanceof ServerPlayer && victim.getHealth() > attacker.getHealth()) {
            return 1 + (float) Config.get().envy.strongerBonus;
        }
        return 1;
    }

    /** Copies a good effect from whoever the player looks at. Returns 0 if nothing was copied. */
    static int mimic(ServerPlayer player) {
        LivingEntity target = lookedAt(player, Config.get().envy.range);
        if (target == null) return fail(player, "Look at a target first.");

        List<MobEffectInstance> choices = new ArrayList<>();
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.getEffect().value().getCategory() != MobEffectCategory.BENEFICIAL) continue;
            MobEffectInstance own = player.getEffect(effect.getEffect());
            if (own == null || own.getAmplifier() < effect.getAmplifier()) choices.add(effect);
        }
        if (choices.isEmpty()) return fail(player, "Nothing to copy from that target.");

        MobEffectInstance picked = choices.get(player.getRandom().nextInt(choices.size()));
        int longest = Config.ticks(Config.get().envy.maxCopySeconds);
        int ticks = picked.isInfiniteDuration()
                ? longest : Math.min(longest, picked.getDuration());
        player.addEffect(new MobEffectInstance(picked.getEffect(), ticks, picked.getAmplifier()));

        player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER,
                player.getX(), player.getY() + 1, player.getZ(), 40, 0.6, 0.8, 0.6, 0);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE,
                SoundSource.PLAYERS, 1.2f, 1.0f);
        return Config.ticks(Config.get().envy.cooldownSeconds);
    }

    private static int fail(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message), true);
        return 0;
    }

    /** The closest visible living thing under the crosshair. */
    static LivingEntity lookedAt(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range),
                other -> other != player && other.isAlive() && !other.isSpectator()
                        && !other.isInvisible())) {
            var hit = other.getBoundingBox().inflate(0.3).clip(eye, end);
            if (hit.isEmpty() || !player.hasLineOfSight(other)) continue;
            double distance = eye.distanceToSqr(hit.get());
            if (distance < bestDistance) {
                best = other;
                bestDistance = distance;
            }
        }
        return best;
    }
}
