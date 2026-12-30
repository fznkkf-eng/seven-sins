package com.sevensins;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;

/**
 * The secret meme sin. Buffs, no debuffs and three passives:
 * Plot Armor (survive a death), Skill Issue (life steal), Aura (weaken everyone nearby).
 */
public final class Sicnorp {
    private Sicnorp() {}

    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "sicnorp");

    private static final Map<UUID, Integer> plotArmorUsedAt = new HashMap<>();
    private static int ticks;
    // How often buffs and aura are refreshed (20 ticks = 1 second)
    private static final int UPDATE_TICKS = 20;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ticks++;
            if (ticks % UPDATE_TICKS != 0) return;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (SinData.get(player) == Sin.SICNORP) {
                    apply(player);
                    aura(player);
                } else if (player.getAttribute(Attributes.MAX_HEALTH).hasModifier(ID)) {
                    remove(player);
                }
            }
        });

        // Passive 1: Plot Armor
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer player) || SinData.get(player) != Sin.SICNORP) return true;
            // /kill and the void still work
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
            Integer used = plotArmorUsedAt.get(player.getUUID());
            if (used != null && ticks - used < Config.ticks(Config.get().sicnorp.plotArmorCooldownSeconds)) return true;
            plotArmorUsedAt.put(player.getUUID(), ticks);
            player.setHealth(player.getMaxHealth());
            player.sendSystemMessage(Component.literal("Plot Armor saved you."));
            player.level().playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE,
                    SoundSource.PLAYERS, 1.0f, 1.0f);
            return false;
        });

        // Passive 2: Skill Issue
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, base, taken, blocked) -> {
            if (source.getEntity() instanceof ServerPlayer attacker && attacker != victim
                    && SinData.get(attacker) == Sin.SICNORP) {
                attacker.heal(taken * (float) Config.get().sicnorp.lifeSteal);
            }
        });
    }

    private static void apply(ServerPlayer player) {
        Config.Sicnorp config = Config.get().sicnorp;
        boolean fresh = !player.getAttribute(Attributes.MAX_HEALTH).hasModifier(ID);
        add(player, Attributes.MAX_HEALTH, config.extraHearts * 2, AttributeModifier.Operation.ADD_VALUE);
        add(player, Attributes.ATTACK_DAMAGE, config.damageBonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        add(player, Attributes.ATTACK_SPEED, config.attackSpeedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        add(player, Attributes.MOVEMENT_SPEED, config.speedBonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        add(player, Attributes.KNOCKBACK_RESISTANCE, config.knockbackResistance, AttributeModifier.Operation.ADD_VALUE);
        add(player, Attributes.SAFE_FALL_DISTANCE, config.safeFallDistance, AttributeModifier.Operation.ADD_VALUE);
        if (fresh) player.setHealth(player.getMaxHealth());

        // 15 seconds, refreshed constantly, so night vision never starts flashing
        for (Holder<MobEffect> effect : effects()) {
            int level = effect == MobEffects.RESISTANCE ? config.resistanceLevel - 1 : 0;
            player.addEffect(new MobEffectInstance(effect, 300, level, true, false));
        }
    }

    private static List<Holder<MobEffect>> effects() {
        return List.of(MobEffects.RESISTANCE, MobEffects.FIRE_RESISTANCE, MobEffects.NIGHT_VISION,
                MobEffects.WATER_BREATHING, MobEffects.SATURATION);
    }

    private static void add(ServerPlayer player, Holder<Attribute> attribute, double amount,
            AttributeModifier.Operation operation) {
        SinAttributes.set(player, attribute, ID, amount, operation, true);
    }

    private static void remove(ServerPlayer player) {
        for (Holder<Attribute> attribute : List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE,
                Attributes.ATTACK_SPEED, Attributes.MOVEMENT_SPEED, Attributes.KNOCKBACK_RESISTANCE,
                Attributes.SAFE_FALL_DISTANCE)) {
            player.getAttribute(attribute).removeModifier(ID);
        }
        for (Holder<MobEffect> effect : effects()) {
            player.removeEffect(effect);
        }
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
    }

    // Passive 3: Aura
    private static void aura(ServerPlayer player) {
        if (player.isSpectator()) return;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(Config.get().sicnorp.auraRadius), target -> affects(player, target))) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40,
                    Config.get().sicnorp.weaknessLevel - 1), player);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40,
                    Config.get().sicnorp.slownessLevel - 1), player);
        }
    }

    private static boolean affects(ServerPlayer owner, LivingEntity target) {
        if (target instanceof Enemy) return true;
        return target instanceof ServerPlayer other && other != owner && !other.isCreative()
                && !other.isSpectator() && !SinTeams.areTeammates(owner, other);
    }
}
