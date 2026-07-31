package com.wardanger.relicsofthefallen.content.item;

import com.wardanger.relicsofthefallen.registry.ModItems;
import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server-authoritative 180-degree Excalibur sweep used by players. */
@EventBusSubscriber(modid = RelicsOfTheFallen.MOD_ID)
public final class ExcaliburAbility {
    public static final int COOLDOWN_TICKS = 8 * 20;
    public static final int HIT_DELAY_TICKS = 5;
    /** The half-circle advances through one left-to-right sector per server tick. */
    public static final int SWEEP_SEGMENTS = 7;
    private static final double RANGE = 5.0;
    private static final double KNOCKBACK = 0.85;
    private static final Map<UUID, PendingSweep> PENDING_SWEEPS = new HashMap<>();
    private static final Map<UUID, ActiveSweep> ACTIVE_SWEEPS = new HashMap<>();

    private ExcaliburAbility() {
    }

    public static void tryUse(ServerPlayer player) {
        InteractionHand hand = findExcaliburHand(player);
        if (hand == null || player.isSpectator()) {
            return;
        }

        ItemStack sword = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(sword)) {
            return;
        }

        PENDING_SWEEPS.put(
                player.getUUID(),
                new PendingSweep(hand, player.level().getGameTime() + HIT_DELAY_TICKS)
        );
        player.getCooldowns().addCooldown(sword, COOLDOWN_TICKS);
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        PendingSweep pending = PENDING_SWEEPS.get(player.getUUID());
        if (pending != null && player.level().getGameTime() >= pending.executeAtGameTime()) {
            PENDING_SWEEPS.remove(player.getUUID());
            ItemStack sword = player.getItemInHand(pending.hand());
            if (player.isAlive() && sword.is(ModItems.EXCALIBUR.get())) {
                ACTIVE_SWEEPS.put(
                        player.getUUID(),
                        new ActiveSweep(pending.hand(), horizontalFacing(player), player.level().getGameTime())
                );
            }
        }

        ActiveSweep active = ACTIVE_SWEEPS.get(player.getUUID());
        if (active == null || player.level().getGameTime() < active.nextSegmentGameTime) {
            return;
        }

        ItemStack sword = player.getItemInHand(active.hand);
        if (!player.isAlive() || !sword.is(ModItems.EXCALIBUR.get())) {
            ACTIVE_SWEEPS.remove(player.getUUID());
            return;
        }

        performSweepSegment(player, active);
        active.segment++;
        active.nextSegmentGameTime++;
        if (active.segment >= SWEEP_SEGMENTS) {
            ACTIVE_SWEEPS.remove(player.getUUID());
        }
    }

    private static void performSweepSegment(ServerPlayer player, ActiveSweep active) {
        ServerLevel level = player.level();
        Vec3 forward = active.forward;
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        double rangeSqr = RANGE * RANGE;
        float damage = (float) Math.max(9.0, player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.10);
        double sectorStart = -Math.PI * 0.5 + Math.PI * active.segment / SWEEP_SEGMENTS;
        double sectorEnd = -Math.PI * 0.5 + Math.PI * (active.segment + 1) / SWEEP_SEGMENTS;

        List<LivingEntity> targets = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(RANGE, 2.25, RANGE),
                target -> target != player
                        && target.isAlive()
                        && target.isAttackable()
                        && !player.isAlliedTo(target)
                        && player.canAttack(target)
                        && player.hasLineOfSight(target)
        );
        for (LivingEntity target : targets) {
            Vec3 offset = target.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            if (offset.lengthSqr() > 1.0E-6 && offset.lengthSqr() <= rangeSqr) {
                Vec3 direction = offset.normalize();
                double forwardAmount = direction.dot(forward);
                double sideAmount = direction.dot(right);
                double angle = Math.atan2(sideAmount, forwardAmount);
                boolean insideSector = angle >= sectorStart
                        && (active.segment == SWEEP_SEGMENTS - 1 ? angle <= sectorEnd : angle < sectorEnd);
                if (forwardAmount >= 0.0
                        && insideSector
                        && active.hitTargets.add(target.getUUID())
                        && target.hurtServer(level, level.damageSources().playerAttack(player), damage)) {
                    target.knockback(KNOCKBACK, player.getX() - target.getX(), player.getZ() - target.getZ());
                }
            }
        }

        spawnSweepSegment(level, player, forward, sectorStart, sectorEnd);
        if (active.segment == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.25F, 0.72F);
            player.swing(active.hand);
            player.resetAttackStrengthTicker();
        }
    }

    private static InteractionHand findExcaliburHand(ServerPlayer player) {
        if (player.getMainHandItem().is(ModItems.EXCALIBUR.get())) {
            return InteractionHand.MAIN_HAND;
        }
        if (player.getOffhandItem().is(ModItems.EXCALIBUR.get())) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    private static Vec3 horizontalFacing(ServerPlayer player) {
        Vec3 facing = player.getLookAngle().multiply(1.0, 0.0, 1.0);
        return facing.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : facing.normalize();
    }

    private static void spawnSweepSegment(
            ServerLevel level,
            ServerPlayer player,
            Vec3 forward,
            double sectorStart,
            double sectorEnd
    ) {
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        for (double radius : new double[]{1.65, 2.75, 3.85}) {
            for (int point = 0; point <= 3; point++) {
                double angle = sectorStart + (sectorEnd - sectorStart) * point / 3.0;
                Vec3 direction = forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
                level.sendParticles(
                        ParticleTypes.SWEEP_ATTACK,
                        player.getX() + direction.x * radius,
                        player.getY() + 1.0,
                        player.getZ() + direction.z * radius,
                        1, 0.0, 0.025, 0.0, 0.0
                );
            }
        }
    }

    private record PendingSweep(InteractionHand hand, long executeAtGameTime) {
    }

    private static final class ActiveSweep {
        private final InteractionHand hand;
        private final Vec3 forward;
        private final Set<UUID> hitTargets = new HashSet<>();
        private long nextSegmentGameTime;
        private int segment;

        private ActiveSweep(InteractionHand hand, Vec3 forward, long nextSegmentGameTime) {
            this.hand = hand;
            this.forward = forward;
            this.nextSegmentGameTime = nextSegmentGameTime;
        }
    }
}
