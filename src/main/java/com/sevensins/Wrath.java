package com.sevensins;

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
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Wrath: buffs, passive, debuffs and Berserk. */
public final class Wrath {
    private Wrath() {}


    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "wrath");

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Wrath::tick);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> update(player));
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
            if (SinData.get(player) != Sin.WRATH || !player.isAlive()) continue;
            player.causeFoodExhaustion((float) Config.get().wrath.exhaustionPerTick);
            if (server.getTickCount() % 20 == 0) {
                player.addEffect(new MobEffectInstance(
                        MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false));
            }
        }
    }

    private static void update(ServerPlayer player) {
        boolean wrath = SinData.get(player) == Sin.WRATH;
        SinAttributes.set(player, Attributes.ATTACK_SPEED, ID, Config.get().wrath.attackSpeedBonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, wrath);
    }

    /** More damage the less health is left, plus a melee bonus for direct hits. */
    public static float damageMultiplier(ServerPlayer attacker, DamageSource source) {
        if (SinData.get(attacker) != Sin.WRATH) return 1;
        float missing = 1 - Math.min(1, attacker.getHealth() / attacker.getMaxHealth());
        float multiplier = 1 + (float) Config.get().wrath.maxRageBonus * missing;
        if (source.getDirectEntity() == attacker) multiplier += (float) Config.get().wrath.meleeBonus;
        return multiplier;
    }

    public static float damageTakenMultiplier(ServerPlayer victim) {
        return SinData.get(victim) == Sin.WRATH 
                ? 1 + (float) Config.get().wrath.extraDamageTaken : 1;
    }

    /** Returns the cooldown in ticks. */
    static int berserk(ServerPlayer player) {
        Config.Wrath config = Config.get().wrath;
        int duration = Config.ticks(config.berserkSeconds);
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, duration, config.strengthLevel - 1));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, duration, config.speedLevel - 1));
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, duration, config.hasteLevel - 1));
        player.level().sendParticles(ParticleTypes.FLAME,
                player.getX(), player.getY() + 1, player.getZ(), 60, 0.6, 0.8, 0.6, 0.05);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 1.2f, 0.6f);
        return Config.ticks(config.cooldownSeconds);
    }
}
