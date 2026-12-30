package com.sevensins;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;

/** Gluttony: buffs, passive, debuffs and Devouring Bite. */
public final class Gluttony {
    private Gluttony() {}


    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "gluttony");

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Gluttony::tick);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> {
            update(player);
            if (!alive && is(player)) player.setHealth(player.getMaxHealth());
        });
        // Passive: killing a mob feeds and heals
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof Mob && source.getEntity() instanceof ServerPlayer player
                    && is(player) && player.isAlive()) {
                Config.Gluttony config = Config.get().gluttony;
                player.getFoodData().eat(config.killFood, (float) config.killSaturation);
                player.heal((float) config.killHeal);
            }
        });
    }

    public static boolean is(ServerPlayer player) {
        return SinData.get(player) == Sin.GLUTTONY;
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
            // Effects picked up before becoming Gluttony
            if (is(player)) {
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.HUNGER);
            }
        }
    }

    private static void update(ServerPlayer player) {
        boolean gluttony = is(player);
        SinAttributes.set(player, Attributes.MAX_HEALTH, ID, Config.get().gluttony.extraHearts * 2, AttributeModifier.Operation.ADD_VALUE, gluttony);
        SinAttributes.set(player, Attributes.MOVEMENT_SPEED, ID, -Config.get().gluttony.speedPenalty,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, gluttony);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    public static float exhaustionMultiplier(ServerPlayer player) {
        return is(player) ? 1 + (float) Config.get().gluttony.extraHunger : 1;
    }

    public static void eatExtra(ServerPlayer player, int nutrition) {
        if (is(player) && nutrition > 0) {
            player.getFoodData().eat((int) Math.ceil(nutrition * Config.get().gluttony.extraFood), 0.3f);
        }
    }

    /** Heals by the health really taken. Returns 0 if nothing was bitten. */
    static int bite(ServerPlayer player) {
        LivingEntity target = Envy.lookedAt(player, Config.get().gluttony.biteRange);
        if (target == null || target instanceof ArmorStand || SinTeams.areTeammates(player, target)) {
            player.sendSystemMessage(Component.literal("Nothing to bite."), true);
            return 0;
        }
        ServerLevel level = (ServerLevel) player.level();
        float before = target.getHealth();
        target.hurtServer(level, level.damageSources().playerAttack(player),
                (float) Config.get().gluttony.biteDamage);
        float taken = before - Math.max(0, target.getHealth());
        if (taken <= 0) return 0;
        player.heal(taken);
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                target.getX(), target.getY() + 1, target.getZ(), 15, 0.3, 0.4, 0.3, 0.1);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT.value(),
                SoundSource.PLAYERS, 1.5f, 0.6f);
        return Config.ticks(Config.get().gluttony.cooldownSeconds);
    }
}
