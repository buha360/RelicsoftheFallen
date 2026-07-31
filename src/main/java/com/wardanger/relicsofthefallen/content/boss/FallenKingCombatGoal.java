package com.wardanger.relicsofthefallen.content.boss;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Telegraph-heavy melee, dash and leap state machine for the Fallen King. */
public final class FallenKingCombatGoal extends Goal {
    private static final double MELEE_RANGE_SQR = 11.0;
    private static final double CRESCENT_RANGE = 5.0;
    private static final double GROUND_STAB_RANGE = 5.5;
    private static final int GROUND_STAB_IMPACT_TICK = 23;
    private static final int GROUND_STAB_PULL_TICK = GROUND_STAB_IMPACT_TICK + 10;
    private static final int GROUND_STAB_HOP_TICK = 12;
    private final FallenKingBoss boss;
    private final Set<UUID> dashVictims = new HashSet<>();
    private FallenKingAnimation action = FallenKingAnimation.NONE;
    private Vec3 dashDirection = Vec3.ZERO;
    private int actionTick;
    private int slashCooldown;
    private int crescentCooldown = 50;
    private int groundStabCooldown = 145;
    private int dashCooldown = 75;
    private int leapCooldown = 125;
    private int pathRecalculation;

    public FallenKingCombatGoal(FallenKingBoss boss) {
        this.boss = boss;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.boss.getTarget();
        return target instanceof Player player
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.boss.setAggressive(true);
    }

    @Override
    public void stop() {
        this.boss.setAggressive(false);
        this.boss.getNavigation().stop();
        this.action = FallenKingAnimation.NONE;
        this.actionTick = 0;
        this.boss.setCombatAnimation(FallenKingAnimation.NONE, 0);
    }

    @Override
    public void tick() {
        LivingEntity target = this.boss.getTarget();
        if (!(target instanceof Player) || !target.isAlive()) {
            return;
        }

        this.slashCooldown = Math.max(0, this.slashCooldown - 1);
        this.crescentCooldown = Math.max(0, this.crescentCooldown - 1);
        this.groundStabCooldown = Math.max(0, this.groundStabCooldown - 1);
        this.dashCooldown = Math.max(0, this.dashCooldown - 1);
        this.leapCooldown = Math.max(0, this.leapCooldown - 1);
        this.boss.getLookControl().setLookAt(target, 35.0F, 35.0F);

        if (this.action != FallenKingAnimation.NONE) {
            tickAction((ServerLevel) this.boss.level(), target);
            return;
        }

        double distanceSqr = this.boss.distanceToSqr(target);
        boolean seesTarget = this.boss.getSensing().hasLineOfSight(target);
        if (this.groundStabCooldown == 0
                && this.boss.onGround()
                && distanceSqr <= 30.0
                && seesTarget) {
            begin(FallenKingAnimation.GROUND_STAB);
            this.groundStabCooldown = 190;
            return;
        }
        if (this.crescentCooldown == 0
                && distanceSqr <= 25.0
                && seesTarget) {
            begin(FallenKingAnimation.CRESCENT_SLASH);
            this.crescentCooldown = 110;
            return;
        }
        if (this.slashCooldown == 0 && distanceSqr <= MELEE_RANGE_SQR && seesTarget) {
            begin(FallenKingAnimation.SLASH);
            this.slashCooldown = 24;
            return;
        }
        if (this.dashCooldown == 0
                && this.boss.onGround()
                && distanceSqr >= 32.0
                && distanceSqr <= 156.0
                && seesTarget) {
            begin(FallenKingAnimation.DASH_WINDUP);
            this.dashCooldown = 105;
            return;
        }
        if (this.leapCooldown == 0
                && this.boss.onGround()
                && distanceSqr >= 14.0
                && distanceSqr <= 72.0
                && seesTarget) {
            begin(FallenKingAnimation.LEAP_WINDUP);
            this.leapCooldown = 145;
            return;
        }

        if (--this.pathRecalculation <= 0) {
            this.pathRecalculation = 5 + this.boss.getRandom().nextInt(5);
            this.boss.getNavigation().moveTo(target, 1.12);
        }
    }

    private void tickAction(ServerLevel level, LivingEntity target) {
        switch (this.action) {
            case SLASH -> tickSlash(level, target);
            case CRESCENT_SLASH -> tickCrescentSlash(level);
            case GROUND_STAB -> tickGroundStab(level);
            case DASH_WINDUP -> tickDashWindup(level, target);
            case DASH -> tickDash(level);
            case LEAP_WINDUP -> tickLeapWindup(level, target);
            case LEAP -> tickLeap(level);
            case SLAM -> tickSlam();
            default -> finishAction();
        }
    }

    private void tickSlash(ServerLevel level, LivingEntity target) {
        this.boss.getNavigation().stop();
        if (this.actionTick == 6) {
            this.boss.swing(InteractionHand.MAIN_HAND);
            level.playSound(null, this.boss.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.72F);
            level.sendParticles(
                    ParticleTypes.SWEEP_ATTACK,
                    this.boss.getX(), this.boss.getY() + 1.25, this.boss.getZ(),
                    1, 0.35, 0.2, 0.35, 0.0
            );
            if (this.boss.distanceToSqr(target) <= MELEE_RANGE_SQR
                    && this.boss.getSensing().hasLineOfSight(target)) {
                this.boss.doHurtTarget(level, target);
            }
        }
        if (this.actionTick >= FallenKingAnimation.SLASH.duration() - 1) {
            finishAction();
        } else {
            advanceAction();
        }
    }

    private void tickCrescentSlash(ServerLevel level) {
        this.boss.getNavigation().stop();
        if (this.actionTick == 0) {
            level.playSound(null, this.boss.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.HOSTILE, 0.75F, 0.48F);
        }
        if (this.actionTick == 12) {
            this.boss.swing(InteractionHand.MAIN_HAND);
            level.playSound(null, this.boss.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.35F, 0.55F);
            spawnCrescentArc(level);
            hurtPlayersInFront(level, CRESCENT_RANGE, 8.0F, 1.0);
        }
        if (this.actionTick >= FallenKingAnimation.CRESCENT_SLASH.duration() - 1) {
            finishAction();
        } else {
            advanceAction();
        }
    }

    private void tickGroundStab(ServerLevel level) {
        this.boss.getNavigation().stop();
        if (this.actionTick == 0) {
            level.playSound(null, this.boss.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.HOSTILE, 0.9F, 0.42F);
        }
        if (this.actionTick == GROUND_STAB_HOP_TICK && this.boss.onGround()) {
            this.boss.setDeltaMovement(0.0, 0.42, 0.0);
            this.boss.hurtMarked = true;
        }
        if (this.actionTick == GROUND_STAB_IMPACT_TICK) {
            this.boss.swing(InteractionHand.MAIN_HAND);
            performGroundStab(level);
        }
        if (this.actionTick == GROUND_STAB_PULL_TICK) {
            level.playSound(null, this.boss.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.HOSTILE, 0.55F, 0.72F);
            level.sendParticles(
                    ParticleTypes.DUST_PLUME,
                    this.boss.getX(), this.boss.getY() + 0.15, this.boss.getZ(),
                    8, 0.24, 0.05, 0.24, 0.018
            );
        }
        if (this.actionTick >= FallenKingAnimation.GROUND_STAB.duration() - 1) {
            finishAction();
        } else {
            advanceAction();
        }
    }

    private void spawnCrescentArc(ServerLevel level) {
        Vec3 forward = horizontalFacing();
        Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
        for (int point = 0; point <= 12; point++) {
            double angle = -Math.PI * 0.5 + Math.PI * point / 12.0;
            Vec3 direction = forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
            double radius = 2.65;
            level.sendParticles(
                    ParticleTypes.SWEEP_ATTACK,
                    this.boss.getX() + direction.x * radius,
                    this.boss.getY() + 1.05,
                    this.boss.getZ() + direction.z * radius,
                    1, 0.0, 0.04, 0.0, 0.0
            );
        }
    }

    private void hurtPlayersInFront(ServerLevel level, double range, float damage, double knockback) {
        Vec3 forward = horizontalFacing();
        double rangeSqr = range * range;
        for (Player player : level.getEntitiesOfClass(
                Player.class,
                this.boss.getBoundingBox().inflate(range, 2.0, range),
                player -> player.isAlive() && !player.isCreative() && !player.isSpectator()
        )) {
            Vec3 offset = player.position().subtract(this.boss.position()).multiply(1.0, 0.0, 1.0);
            if (offset.lengthSqr() <= rangeSqr
                    && offset.lengthSqr() > 1.0E-6
                    && offset.normalize().dot(forward) >= 0.0
                    && this.boss.getSensing().hasLineOfSight(player)
                    && player.hurtServer(level, level.damageSources().mobAttack(this.boss), damage)) {
                player.knockback(knockback, this.boss.getX() - player.getX(), this.boss.getZ() - player.getZ());
            }
        }
    }

    private void performGroundStab(ServerLevel level) {
        this.boss.setDeltaMovement(Vec3.ZERO);
        this.boss.hurtMarked = true;
        level.playSound(null, this.boss.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 1.35F, 0.48F);
        level.sendParticles(ParticleTypes.EXPLOSION, this.boss.getX(), this.boss.getY() + 0.12, this.boss.getZ(), 2, 0.45, 0.08, 0.45, 0.0);
        for (int point = 0; point < 20; point++) {
            double angle = Math.PI * 2.0 * point / 20.0;
            double radius = 3.15;
            level.sendParticles(
                    ParticleTypes.DUST_PLUME,
                    this.boss.getX() + Math.cos(angle) * radius,
                    this.boss.getY() + 0.12,
                    this.boss.getZ() + Math.sin(angle) * radius,
                    2, 0.16, 0.04, 0.16, 0.025
            );
        }
        for (Player player : level.getEntitiesOfClass(
                Player.class,
                this.boss.getBoundingBox().inflate(GROUND_STAB_RANGE, 2.0, GROUND_STAB_RANGE),
                player -> player.isAlive() && !player.isCreative() && !player.isSpectator()
        )) {
            if (this.boss.distanceToSqr(player) <= GROUND_STAB_RANGE * GROUND_STAB_RANGE
                    && player.hurtServer(level, level.damageSources().mobAttack(this.boss), 11.0F)) {
                player.knockback(1.35, this.boss.getX() - player.getX(), this.boss.getZ() - player.getZ());
            }
        }
    }

    private Vec3 horizontalFacing() {
        Vec3 direction = this.boss.getLookAngle().multiply(1.0, 0.0, 1.0);
        if (direction.lengthSqr() < 1.0E-6) {
            return new Vec3(0.0, 0.0, 1.0);
        }
        return direction.normalize();
    }

    private void tickDashWindup(ServerLevel level, LivingEntity target) {
        this.boss.getNavigation().stop();
        if (this.actionTick == 0) {
            level.playSound(null, this.boss.blockPosition(), SoundEvents.BREEZE_CHARGE, SoundSource.HOSTILE, 0.8F, 0.62F);
        }
        if ((this.actionTick & 1) == 0) {
            level.sendParticles(
                    ParticleTypes.CLOUD,
                    this.boss.getX(), this.boss.getY() + 0.2, this.boss.getZ(),
                    7, 0.35, 0.08, 0.35, 0.01
            );
        }
        if (this.actionTick >= FallenKingAnimation.DASH_WINDUP.duration() - 1) {
            Vec3 direction = target.position().subtract(this.boss.position()).multiply(1.0, 0.0, 1.0);
            this.dashDirection = direction.lengthSqr() < 1.0E-6 ? this.boss.getLookAngle().multiply(1.0, 0.0, 1.0).normalize() : direction.normalize();
            this.dashVictims.clear();
            begin(FallenKingAnimation.DASH);
            level.playSound(null, this.boss.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.HOSTILE, 1.05F, 0.55F);
            this.boss.setDeltaMovement(this.dashDirection.x * 1.28, 0.08, this.dashDirection.z * 1.28);
            faceDirection(this.dashDirection);
            this.boss.hurtMarked = true;
        } else {
            advanceAction();
        }
    }

    private void tickDash(ServerLevel level) {
        faceDirection(this.dashDirection);
        this.boss.setDeltaMovement(
                this.dashDirection.x * 1.28,
                this.boss.getDeltaMovement().y,
                this.dashDirection.z * 1.28
        );
        this.boss.hurtMarked = true;
        level.sendParticles(
                ParticleTypes.CLOUD,
                this.boss.getX() - this.dashDirection.x,
                this.boss.getY() + 0.3,
                this.boss.getZ() - this.dashDirection.z,
                5, 0.25, 0.15, 0.25, 0.02
        );
        for (Player player : level.getEntitiesOfClass(
                Player.class,
                this.boss.getBoundingBox().inflate(0.65),
                player -> player.isAlive() && !player.isCreative() && !player.isSpectator()
        )) {
            if (this.dashVictims.add(player.getUUID())) {
                this.boss.doHurtTarget(level, player);
                player.knockback(1.05, this.boss.getX() - player.getX(), this.boss.getZ() - player.getZ());
            }
        }
        if (this.boss.horizontalCollision || this.actionTick >= FallenKingAnimation.DASH.duration() - 1) {
            this.boss.setDeltaMovement(this.boss.getDeltaMovement().multiply(0.22, 1.0, 0.22));
            finishAction();
        } else {
            advanceAction();
        }
    }

    private void tickLeapWindup(ServerLevel level, LivingEntity target) {
        this.boss.getNavigation().stop();
        if (this.actionTick == 0) {
            level.playSound(null, this.boss.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.HOSTILE, 0.9F, 0.52F);
        }
        if ((this.actionTick & 1) == 0) {
            level.sendParticles(ParticleTypes.DUST_PLUME, this.boss.getX(), this.boss.getY() + 0.1, this.boss.getZ(), 5, 0.4, 0.05, 0.4, 0.01);
        }
        if (this.actionTick >= FallenKingAnimation.LEAP_WINDUP.duration() - 1) {
            Vec3 direction = target.position().subtract(this.boss.position()).multiply(1.0, 0.0, 1.0);
            direction = direction.lengthSqr() < 1.0E-6 ? Vec3.ZERO : direction.normalize().scale(0.58);
            begin(FallenKingAnimation.LEAP);
            this.boss.setOnGround(false);
            this.boss.setDeltaMovement(direction.x, 0.76, direction.z);
            this.boss.hurtMarked = true;
            level.playSound(null, this.boss.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.HOSTILE, 1.0F, 0.68F);
        } else {
            advanceAction();
        }
    }

    private void tickLeap(ServerLevel level) {
        if ((this.actionTick & 1) == 0) {
            level.sendParticles(ParticleTypes.CRIT, this.boss.getX(), this.boss.getY() + 1.0, this.boss.getZ(), 2, 0.25, 0.35, 0.25, 0.01);
        }
        if ((this.actionTick > 4 && this.boss.onGround())
                || this.actionTick >= FallenKingAnimation.LEAP.duration() - 1) {
            performSlam(level);
            begin(FallenKingAnimation.SLAM);
        } else {
            advanceAction();
        }
    }

    private void performSlam(ServerLevel level) {
        this.boss.setDeltaMovement(this.boss.getDeltaMovement().multiply(0.12, 0.0, 0.12));
        level.playSound(null, this.boss.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 1.15F, 0.62F);
        level.sendParticles(ParticleTypes.EXPLOSION, this.boss.getX(), this.boss.getY() + 0.15, this.boss.getZ(), 2, 0.5, 0.1, 0.5, 0.0);
        level.sendParticles(ParticleTypes.DUST_PLUME, this.boss.getX(), this.boss.getY() + 0.1, this.boss.getZ(), 28, 1.2, 0.15, 1.2, 0.08);
        for (Player player : level.getEntitiesOfClass(
                Player.class,
                this.boss.getBoundingBox().inflate(3.5, 1.5, 3.5),
                player -> player.isAlive() && !player.isCreative() && !player.isSpectator()
        )) {
            if (player.hurtServer(level, level.damageSources().mobAttack(this.boss), 9.0F)) {
                player.knockback(1.2, this.boss.getX() - player.getX(), this.boss.getZ() - player.getZ());
            }
        }
    }

    private void tickSlam() {
        this.boss.getNavigation().stop();
        if (this.actionTick >= FallenKingAnimation.SLAM.duration() - 1) {
            finishAction();
        } else {
            advanceAction();
        }
    }

    private void begin(FallenKingAnimation animation) {
        this.action = animation;
        this.actionTick = 0;
        this.boss.setCombatAnimation(animation, 0);
    }

    private void advanceAction() {
        this.actionTick++;
        this.boss.setCombatAnimation(this.action, this.actionTick);
    }

    private void finishAction() {
        this.action = FallenKingAnimation.NONE;
        this.actionTick = 0;
        this.boss.setCombatAnimation(FallenKingAnimation.NONE, 0);
    }

    private void faceDirection(Vec3 direction) {
        if (direction.lengthSqr() < 1.0E-6) {
            return;
        }
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * 180.0 / Math.PI) - 90.0F;
        this.boss.setYRot(yaw);
        this.boss.setYHeadRot(yaw);
        this.boss.setYBodyRot(yaw);
    }
}
