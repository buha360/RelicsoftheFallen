package com.wardanger.relicsofthefallen.content.boss;

import com.wardanger.relicsofthefallen.content.arena.ArenaControllerBlock;
import com.wardanger.relicsofthefallen.registry.ModBlocks;
import com.wardanger.relicsofthefallen.registry.ModEntities;
import com.wardanger.relicsofthefallen.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** First combat foundation for the Hall's unique knight boss. */
public final class FallenKingBoss extends Monster {
    private static final int FINALE_LEAP_TICKS = 16;
    private static final int FINALE_STAB_HOP_START_TICK = 4;
    private static final int FINALE_STAB_IMPACT_TICK = 23;
    private static final int FINALE_HOLD_TICKS = 60;
    private static final EntityDataAccessor<Integer> COMBAT_ANIMATION = SynchedEntityData.defineId(
            FallenKingBoss.class,
            EntityDataSerializers.INT
    );
    private static final EntityDataAccessor<Integer> COMBAT_ANIMATION_TICK = SynchedEntityData.defineId(
            FallenKingBoss.class,
            EntityDataSerializers.INT
    );
    private final ServerBossEvent bossEvent = (ServerBossEvent) new ServerBossEvent(
            UUID.randomUUID(),
            this.getDisplayName(),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    ).setDarkenScreen(true);
    private boolean finaleActive;
    private boolean completingFinale;
    private int finaleTicks;
    private @Nullable BlockPos arenaOrigin;
    private @Nullable Direction arenaFacing;
    private @Nullable BlockPos finaleStonePos;
    private @Nullable Vec3 finaleStart;
    private @Nullable DamageSource finaleDamageSource;

    public FallenKingBoss(EntityType<? extends FallenKingBoss> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 250;
        this.setPersistenceRequired();
        this.setLeftHanded(false);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.EXCALIBUR.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 40.0)
                .add(Attributes.ATTACK_DAMAGE, 5.5)
                .add(Attributes.ATTACK_KNOCKBACK, 1.1)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COMBAT_ANIMATION, FallenKingAnimation.NONE.id());
        builder.define(COMBAT_ANIMATION_TICK, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new FallenKingCombatGoal(this));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The King belongs to the hostile faction, but only ever hunts players. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return target instanceof Player && super.canAttack(target);
    }

    /** The king always wields Excalibur with his right arm. */
    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    public void setCombatAnimation(FallenKingAnimation animation, int animationTick) {
        this.entityData.set(COMBAT_ANIMATION, animation.id());
        this.entityData.set(COMBAT_ANIMATION_TICK, Math.max(0, animationTick));
    }

    public FallenKingAnimation getCombatAnimation() {
        return FallenKingAnimation.byId(this.entityData.get(COMBAT_ANIMATION));
    }

    public float getCombatAnimationTick(float partialTick) {
        return this.entityData.get(COMBAT_ANIMATION_TICK)
                + (getCombatAnimation() == FallenKingAnimation.NONE ? 0.0F : partialTick);
    }

    public void setArenaAnchor(BlockPos origin, Direction facing) {
        this.arenaOrigin = origin.immutable();
        this.arenaFacing = facing;
    }

    public boolean isFinaleActive() {
        return this.finaleActive;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.completingFinale && !this.finaleActive && this.level() instanceof ServerLevel level) {
            this.setHealth(1.0F);
            beginFinale(level, damageSource);
            return;
        }
        super.die(damageSource);
    }

    /** Prevents golem or ordinary-monster damage even if another mod bypasses target selection. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource damageSource, float amount) {
        if (this.finaleActive) {
            return false;
        }
        Entity attacker = damageSource.getEntity();
        if (attacker instanceof IronGolem || attacker instanceof Monster) {
            return false;
        }
        return super.hurtServer(level, damageSource, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.finaleActive && this.level() instanceof ServerLevel level) {
            tickFinale(level);
        }
    }

    private void beginFinale(ServerLevel level, DamageSource damageSource) {
        resolveArenaAnchor(level);
        this.finaleStonePos = findFinaleStone(level);
        this.finaleStart = this.position();
        this.finaleDamageSource = damageSource;
        this.finaleTicks = 0;
        this.finaleActive = true;
        this.setInvulnerable(true);
        this.setNoAi(true);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.setTarget(null);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.bossEvent.setProgress(0.0F);
    }

    private void tickFinale(ServerLevel level) {
        if (this.finaleStonePos == null || this.arenaFacing == null) {
            finishFinale(level);
            return;
        }

        Direction fixedFacing = this.arenaFacing.getOpposite();
        float fixedYaw = fixedFacing.toYRot();
        faceFinaleDirection(fixedYaw);
        this.setDeltaMovement(Vec3.ZERO);

        BlockPos landingBlock = this.finaleStonePos.relative(this.arenaFacing).above();
        Vec3 landing = Vec3.atBottomCenterOf(landingBlock);
        Vec3 start = this.finaleStart == null ? this.position() : this.finaleStart;

        if (this.finaleTicks < FINALE_LEAP_TICKS) {
            float progress = (this.finaleTicks + 1.0F) / FINALE_LEAP_TICKS;
            double x = start.x + (landing.x - start.x) * progress;
            double z = start.z + (landing.z - start.z) * progress;
            double baseY = start.y + (landing.y - start.y) * progress;
            double y = baseY + Math.sin(progress * Math.PI) * 2.1;
            this.setPos(x, y, z);
            int leapAnimationTick = Math.min(
                    FallenKingAnimation.LEAP.duration() - 1,
                    Math.round(progress * (FallenKingAnimation.LEAP.duration() - 1))
            );
            this.setCombatAnimation(FallenKingAnimation.LEAP, leapAnimationTick);
            if ((this.finaleTicks & 1) == 0) {
                level.sendParticles(ParticleTypes.CRIT, x, y + 0.8, z, 3, 0.18, 0.25, 0.18, 0.015);
            }
            this.finaleTicks++;
            return;
        }

        int stabTick = this.finaleTicks - FINALE_LEAP_TICKS;
        double hopY = landing.y;
        if (stabTick >= FINALE_STAB_HOP_START_TICK && stabTick <= FINALE_STAB_IMPACT_TICK) {
            float hopProgress = (stabTick - FINALE_STAB_HOP_START_TICK)
                    / (float) (FINALE_STAB_IMPACT_TICK - FINALE_STAB_HOP_START_TICK);
            hopY += Math.sin(hopProgress * Math.PI) * 1.10;
        }
        this.setPos(landing.x, hopY, landing.z);
        if (stabTick <= FINALE_STAB_IMPACT_TICK) {
            this.setCombatAnimation(FallenKingAnimation.GROUND_STAB, stabTick);
        } else {
            // Tick 28 is the planted two-handed pose; freeze it for the full three seconds.
            this.setCombatAnimation(FallenKingAnimation.GROUND_STAB, 28);
        }

        if (stabTick == 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.HOSTILE, 0.9F, 0.40F);
        }
        if (stabTick == FINALE_STAB_IMPACT_TICK) {
            level.playSound(null, this.finaleStonePos, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 1.35F, 0.48F);
            level.sendParticles(
                    ParticleTypes.DUST_PLUME,
                    this.finaleStonePos.getX() + 0.5,
                    this.finaleStonePos.getY() + 1.05,
                    this.finaleStonePos.getZ() + 0.5,
                    24, 0.55, 0.12, 0.55, 0.055
            );
        }

        if (stabTick >= FINALE_STAB_IMPACT_TICK + FINALE_HOLD_TICKS) {
            finishFinale(level);
            return;
        }
        this.finaleTicks++;
    }

    private void finishFinale(ServerLevel level) {
        // Keep Excalibur visible throughout the leap and planted hold. Transfer
        // it from the hand to the stone only now, in this exact server tick.
        this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        if (this.finaleStonePos != null && this.arenaFacing != null) {
            spawnEmbeddedExcalibur(level, this.finaleStonePos, this.arenaFacing.getOpposite());
        }
        this.setInvulnerable(false);
        this.setNoGravity(false);
        this.noPhysics = false;
        this.finaleActive = false;
        this.completingFinale = true;
        this.setHealth(0.0F);
        DamageSource source = this.finaleDamageSource == null
                ? level.damageSources().generic()
                : this.finaleDamageSource;
        super.die(source);
    }

    private void spawnEmbeddedExcalibur(ServerLevel level, BlockPos stonePos, Direction facing) {
        AABB search = new AABB(stonePos).inflate(1.5, 2.0, 1.5);
        if (!level.getEntitiesOfClass(EmbeddedExcaliburEntity.class, search).isEmpty()) {
            return;
        }
        EmbeddedExcaliburEntity sword = ModEntities.EMBEDDED_EXCALIBUR.get().create(level, EntitySpawnReason.EVENT);
        if (sword == null) {
            return;
        }
        sword.snapTo(
                stonePos.getX() + 0.5,
                stonePos.getY() + 0.65,
                stonePos.getZ() + 0.5,
                facing.toYRot(),
                0.0F
        );
        level.addFreshEntity(sword);
    }

    private void resolveArenaAnchor(ServerLevel level) {
        if (this.arenaOrigin != null && this.arenaFacing != null) {
            return;
        }
        BlockPos center = this.blockPosition();
        BlockPos nearestController = null;
        double nearestDistance = Double.MAX_VALUE;
        for (int dy = -6; dy <= 4; dy++) {
            for (int dx = -36; dx <= 36; dx++) {
                for (int dz = -36; dz <= 36; dz++) {
                    BlockPos candidate = center.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(candidate);
                    if (state.is(ModBlocks.ARENA_CONTROLLER.get())) {
                        double distance = candidate.distSqr(center);
                        if (distance < nearestDistance) {
                            nearestDistance = distance;
                            nearestController = candidate.immutable();
                        }
                    }
                }
            }
        }
        if (nearestController != null) {
            this.arenaOrigin = nearestController;
            this.arenaFacing = detectArenaFacing(level, nearestController, level.getBlockState(nearestController));
        }
    }

    private static Direction detectArenaFacing(ServerLevel level, BlockPos origin, BlockState controllerState) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(origin.relative(direction, 7).above(6)).is(Blocks.GOLD_BLOCK)) {
                return direction;
            }
        }
        return controllerState.getValue(ArenaControllerBlock.FACING);
    }

    private @Nullable BlockPos findFinaleStone(ServerLevel level) {
        if (this.arenaOrigin == null || this.arenaFacing == null) {
            return null;
        }
        // The controller is at aisle z=22 and the requested middle stone is at
        // z=20. Prefer this exact structural coordinate so nearby decorative
        // gilded blocks can never redirect the finale.
        BlockPos structuralMiddle = this.arenaOrigin.relative(this.arenaFacing, -2);
        if (level.getBlockState(structuralMiddle).is(Blocks.GILDED_BLACKSTONE)) {
            return structuralMiddle;
        }
        List<BlockPos> centerlineStones = new ArrayList<>();
        for (int offset = -20; offset <= 5; offset++) {
            BlockPos candidate = this.arenaOrigin.relative(this.arenaFacing, offset);
            if (level.getBlockState(candidate).is(Blocks.GILDED_BLACKSTONE)) {
                centerlineStones.add(candidate.immutable());
            }
        }
        if (centerlineStones.size() >= 3) {
            return centerlineStones.get(centerlineStones.size() - 2);
        }
        return this.arenaOrigin.relative(this.arenaFacing, -2);
    }

    private void faceFinaleDirection(float yaw) {
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.setYBodyRot(yaw);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.bossEvent.setProgress(this.finaleActive ? 0.0F : this.getHealth() / this.getMaxHealth());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (this.arenaOrigin != null) {
            output.putBoolean("has_arena_origin", true);
            output.putInt("arena_x", this.arenaOrigin.getX());
            output.putInt("arena_y", this.arenaOrigin.getY());
            output.putInt("arena_z", this.arenaOrigin.getZ());
        }
        if (this.arenaFacing != null) {
            output.putString("arena_facing", this.arenaFacing.getName());
        }
        output.putBoolean("finale_active", this.finaleActive);
        output.putInt("finale_ticks", this.finaleTicks);
        if (this.finaleStonePos != null) {
            output.putBoolean("has_finale_stone", true);
            output.putInt("finale_stone_x", this.finaleStonePos.getX());
            output.putInt("finale_stone_y", this.finaleStonePos.getY());
            output.putInt("finale_stone_z", this.finaleStonePos.getZ());
        }
        if (this.finaleStart != null) {
            output.putBoolean("has_finale_start", true);
            output.putDouble("finale_start_x", this.finaleStart.x);
            output.putDouble("finale_start_y", this.finaleStart.y);
            output.putDouble("finale_start_z", this.finaleStart.z);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (input.getBooleanOr("has_arena_origin", false)) {
            this.arenaOrigin = new BlockPos(
                    input.getIntOr("arena_x", 0),
                    input.getIntOr("arena_y", 0),
                    input.getIntOr("arena_z", 0)
            );
        }
        this.arenaFacing = Direction.byName(input.getStringOr("arena_facing", ""));
        this.finaleActive = input.getBooleanOr("finale_active", false);
        this.finaleTicks = input.getIntOr("finale_ticks", 0);
        if (input.getBooleanOr("has_finale_stone", false)) {
            this.finaleStonePos = new BlockPos(
                    input.getIntOr("finale_stone_x", 0),
                    input.getIntOr("finale_stone_y", 0),
                    input.getIntOr("finale_stone_z", 0)
            );
        }
        if (input.getBooleanOr("has_finale_start", false)) {
            this.finaleStart = new Vec3(
                    input.getDoubleOr("finale_start_x", this.getX()),
                    input.getDoubleOr("finale_start_y", this.getY()),
                    input.getDoubleOr("finale_start_z", this.getZ())
            );
        }
        if (this.finaleActive) {
            this.setHealth(Math.max(1.0F, this.getHealth()));
            this.setInvulnerable(true);
            this.setNoAi(true);
            this.setNoGravity(true);
            this.noPhysics = true;
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState blockState) {
        this.playSound(SoundEvents.NETHERITE_BLOCK_STEP, 0.25F, 0.72F);
    }
}
