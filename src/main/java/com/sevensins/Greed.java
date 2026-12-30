package com.sevensins;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.ChunkAttachment;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Greed: buffs, passive, debuffs and Ore Sight. */
public final class Greed {
    private Greed() {}


    private static final Identifier ID = Identifier.fromNamespaceAndPath(SevenSins.MOD_ID, "greed");

    /** Outlines that only their owner receives. They are never saved to the world. */
    private static final class Marker extends ElementHolder {
        private final ServerPlayer owner;

        Marker(ServerPlayer owner) {
            this.owner = owner;
        }

        @Override
        public boolean startWatching(ServerGamePacketListenerImpl connection) {
            return connection == owner.connection && super.startWatching(connection);
        }
    }

    private record Sight(ServerLevel level, int until, List<Marker> markers) {}

    private static final Map<UUID, Sight> sights = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Greed::tick);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, player, alive) -> update(player));
    }

    public static boolean is(Object entity) {
        return entity instanceof ServerPlayer player && SinData.get(player) == Sin.GREED;
    }

    /** Extra XP, rounded by chance so that 1-point orbs still benefit. */
    public static int bonusXp(ServerPlayer player, int amount) {
        if (amount <= 0 || !is(player)) return amount;
        float total = amount * (1 + (float) Config.get().greed.xpBonus);
        int whole = (int) total;
        return player.getRandom().nextFloat() < total - whole ? whole + 1 : whole;
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            update(player);
            if (now % 2 == 0 && is(player) && player.isAlive() && !player.isSpectator()
                    && !player.isShiftKeyDown()) {
                pullItems(player);
            }
        }
        // End Ore Sight on time, death, logout, dimension change or sin change
        sights.entrySet().removeIf(entry -> {
            Sight sight = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (now < sight.until() && player != null && player.isAlive()
                    && player.level() == sight.level() && is(player)) {
                return false;
            }
            sight.markers().forEach(ElementHolder::destroy);
            return true;
        });
    }

    private static void update(ServerPlayer player) {
        boolean greed = is(player);
        SinAttributes.set(player, Attributes.MAX_HEALTH, ID, -Config.get().greed.lostHearts * 2, AttributeModifier.Operation.ADD_VALUE, greed);
        SinAttributes.set(player, Attributes.MOVEMENT_SPEED, ID, -Config.get().greed.speedPenalty,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, greed);
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Items just thrown keep their pickup delay, and nothing moves if it cannot be picked up. */
    private static void pullItems(ServerPlayer player) {
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(Config.get().greed.magnetRadius),
                item -> item.isAlive() && !item.hasPickUpDelay())) {
            if (player.getInventory().getFreeSlot() < 0
                    && player.getInventory().getSlotWithRemainingSpace(item.getItem()) < 0) continue;
            Vec3 towards = player.position().add(0, 0.5, 0).subtract(item.position());
            item.setDeltaMovement(towards.normalize().scale(Config.get().greed.magnetSpeed));
        }
    }

    /** Returns the cooldown in ticks. */
    static int oreSight(ServerPlayer player) {
        Config.Greed config = Config.get().greed;
        int reach = config.scanRadius;
        ServerLevel level = (ServerLevel) player.level();
        BlockPos center = player.blockPosition();
        List<BlockPos> ores = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-reach, -reach, -reach),
                center.offset(reach, reach, reach))) {
            if (level.hasChunkAt(pos) && colorOf(level.getBlockState(pos)) != 0) ores.add(pos.immutable());
        }
        // Closest first, so the limit drops the far ones
        ores.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));

        Sight old = sights.remove(player.getUUID());
        if (old != null) old.markers().forEach(ElementHolder::destroy);

        List<Marker> markers = new ArrayList<>();
        for (BlockPos pos : ores.subList(0, Math.min(config.maxMarkers, ores.size()))) {
            BlockState state = level.getBlockState(pos);
            BlockDisplayElement element = new BlockDisplayElement(state);
            element.setScale(new Vector3f(0.98f));
            element.setTranslation(new Vector3f(-0.49f));
            element.setGlowing(true);
            element.setGlowColorOverride(colorOf(state));
            Marker marker = new Marker(player);
            marker.addElement(element);
            ChunkAttachment.ofTicking(marker, level, Vec3.atCenterOf(pos));
            markers.add(marker);
        }
        sights.put(player.getUUID(), new Sight(level,
                level.getServer().getTickCount() + Config.ticks(config.sightSeconds), markers));

        player.sendSystemMessage(Component.literal("Ores found: " + ores.size()));
        level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.5f, 1.6f);
        return Config.ticks(config.cooldownSeconds);
    }

    /** Outline colour for an ore, or 0 if the block is not one. */
    private static int colorOf(BlockState state) {
        if (state.is(BlockTags.DIAMOND_ORES)) return 0x33EBFF;
        if (state.is(BlockTags.EMERALD_ORES)) return 0x17DD62;
        if (state.is(BlockTags.GOLD_ORES)) return 0xFFD700;
        if (state.is(BlockTags.IRON_ORES)) return 0xE0B69A;
        if (state.is(BlockTags.COPPER_ORES)) return 0xE77C56;
        if (state.is(BlockTags.COAL_ORES)) return 0x505050;
        if (state.is(BlockTags.LAPIS_ORES)) return 0x2E5BFF;
        if (state.is(BlockTags.REDSTONE_ORES)) return 0xFF2020;
        if (state.is(Blocks.NETHER_QUARTZ_ORE)) return 0xFFFFFF;
        if (state.is(Blocks.ANCIENT_DEBRIS)) return 0x8B4A32;
        return 0;
    }
}
