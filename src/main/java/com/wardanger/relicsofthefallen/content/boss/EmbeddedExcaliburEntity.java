package com.wardanger.relicsofthefallen.content.boss;

import com.wardanger.relicsofthefallen.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** A persistent, non-bobbing Excalibur planted in the throne-room floor. */
public final class EmbeddedExcaliburEntity extends Entity implements ItemSupplier {
    private final ItemStack renderedSword = new ItemStack(ModItems.EXCALIBUR.get());

    public EmbeddedExcaliburEntity(EntityType<? extends EmbeddedExcaliburEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public ItemStack getItem() {
        return this.renderedSword;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) {
            return InteractionResult.CONSUME;
        }

        ItemStack reward = new ItemStack(ModItems.EXCALIBUR.get());
        if (!player.addItem(reward)) {
            player.drop(reward, false);
        }
        player.swing(hand, true);
        player.sendOverlayMessage(Component.translatable("message.relicsofthefallen.excalibur.drawn"));
        level.playSound(null, this.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0F, 0.72F);
        level.playSound(null, this.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.8F, 0.92F);
        level.sendParticles(
                ParticleTypes.END_ROD,
                this.getX(), this.getY() + 0.65, this.getZ(),
                28, 0.28, 0.6, 0.28, 0.035
        );
        this.discard();
        return InteractionResult.SUCCESS;
    }
}
