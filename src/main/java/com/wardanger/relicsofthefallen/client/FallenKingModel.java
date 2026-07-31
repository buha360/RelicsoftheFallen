package com.wardanger.relicsofthefallen.client;

import com.wardanger.relicsofthefallen.content.boss.FallenKingAnimation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Procedural combat poses layered over the normal humanoid walk animation. */
public final class FallenKingModel extends HumanoidModel<FallenKingRenderState> {
    private static final float EXCALIBUR_THIRD_PERSON_Y = 4.0F / 16.0F;
    private static final float EXCALIBUR_THIRD_PERSON_Z = 0.5F / 16.0F;
    private static final float GROUND_STAB_GRIP_FORWARD = 9.00F / 16.0F;
    private static final float GROUND_STAB_BLADE_PITCH = 165.0F;
    private static final float GROUND_STAB_OUTWARD_TILT = -10.0F;

    public FallenKingModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(FallenKingRenderState state) {
        super.setupAnim(state);
        FallenKingAnimation animation = state.combatAnimation;
        float duration = Math.max(1.0F, animation.duration());
        float progress = Mth.clamp(state.combatAnimationTick / duration, 0.0F, 1.0F);
        switch (animation) {
            case SLASH -> poseSlash(progress);
            case CRESCENT_SLASH -> poseCrescentSlash(progress);
            case GROUND_STAB -> poseGroundStab(progress);
            case DASH_WINDUP -> poseDashWindup(progress);
            case DASH -> poseDash(progress);
            case LEAP_WINDUP -> poseLeapWindup(progress);
            case LEAP -> poseLeap(progress);
            case SLAM -> poseSlam(progress);
            default -> {
            }
        }
    }

    private void poseSlash(float progress) {
        float windup = smooth(progress / 0.36F);
        float strike = smooth((progress - 0.36F) / 0.28F);
        float recover = smooth((progress - 0.68F) / 0.32F);
        this.body.yRot = blend(this.body.yRot, -0.48F, windup);
        this.body.yRot = blend(this.body.yRot, 0.58F, strike);
        this.body.yRot = blend(this.body.yRot, 0.0F, recover);
        this.body.xRot = blend(this.body.xRot, 0.16F, windup);

        this.rightArm.xRot = blend(this.rightArm.xRot, -2.35F, windup);
        this.rightArm.yRot = blend(this.rightArm.yRot, -0.82F, windup);
        this.rightArm.zRot = blend(this.rightArm.zRot, 0.34F, windup);
        this.rightArm.xRot = blend(this.rightArm.xRot, -0.28F, strike);
        this.rightArm.yRot = blend(this.rightArm.yRot, 0.82F, strike);
        this.rightArm.zRot = blend(this.rightArm.zRot, -0.26F, strike);
        this.rightArm.xRot = blend(this.rightArm.xRot, 0.0F, recover);
        this.rightArm.yRot = blend(this.rightArm.yRot, 0.0F, recover);
        this.rightArm.zRot = blend(this.rightArm.zRot, 0.0F, recover);
        this.leftArm.xRot = blend(this.leftArm.xRot, -0.72F, windup);
        this.leftArm.yRot = blend(this.leftArm.yRot, 0.34F, windup);
        this.leftArm.xRot = blend(this.leftArm.xRot, 0.0F, recover);
        this.leftArm.yRot = blend(this.leftArm.yRot, 0.0F, recover);
    }

    /** A wide right-to-left cut that finishes with Excalibur beside the left hip. */
    private void poseCrescentSlash(float progress) {
        float windup = smooth(progress / 0.34F);
        float strike = smooth((progress - 0.34F) / 0.22F);
        float recover = smooth((progress - 0.64F) / 0.36F);

        this.body.yRot = blend(this.body.yRot, -0.72F, windup);
        this.body.yRot = blend(this.body.yRot, 0.82F, strike);
        this.body.yRot = blend(this.body.yRot, 0.0F, recover);
        this.body.xRot = blend(this.body.xRot, 0.14F, windup);
        this.body.xRot = blend(this.body.xRot, 0.34F, strike);
        this.body.xRot = blend(this.body.xRot, 0.0F, recover);

        this.rightArm.xRot = blend(this.rightArm.xRot, -1.48F, windup);
        this.rightArm.yRot = blend(this.rightArm.yRot, -1.18F, windup);
        this.rightArm.zRot = blend(this.rightArm.zRot, 0.52F, windup);
        this.rightArm.xRot = blend(this.rightArm.xRot, 0.28F, strike);
        this.rightArm.yRot = blend(this.rightArm.yRot, 1.28F, strike);
        this.rightArm.zRot = blend(this.rightArm.zRot, -0.64F, strike);
        this.rightArm.xRot = blend(this.rightArm.xRot, 0.0F, recover);
        this.rightArm.yRot = blend(this.rightArm.yRot, 0.0F, recover);
        this.rightArm.zRot = blend(this.rightArm.zRot, 0.0F, recover);

        this.leftArm.xRot = blend(this.leftArm.xRot, -0.78F, windup);
        this.leftArm.yRot = blend(this.leftArm.yRot, 0.32F, windup);
        this.leftArm.xRot = blend(this.leftArm.xRot, -0.18F, strike);
        this.leftArm.yRot = blend(this.leftArm.yRot, -0.48F, strike);
        this.leftArm.xRot = blend(this.leftArm.xRot, 0.0F, recover);
        this.leftArm.yRot = blend(this.leftArm.yRot, 0.0F, recover);

        this.rightLeg.xRot = blend(this.rightLeg.xRot, 0.34F, strike);
        this.leftLeg.xRot = blend(this.leftLeg.xRot, -0.28F, strike);
        this.rightLeg.xRot = blend(this.rightLeg.xRot, 0.0F, recover);
        this.leftLeg.xRot = blend(this.leftLeg.xRot, 0.0F, recover);
    }

    /** A simple forward arm, flipped blade and recovery for the ground stab. */
    private void poseGroundStab(float progress) {
        float extend = smooth(progress / 0.16F);
        float recover = smooth((progress - 0.80F) / 0.20F);
        float pose = extend * (1.0F - recover);
        float crouchIn = smooth((progress - 0.46F) / 0.08F);
        float crouchOut = smooth((progress - 0.70F) / 0.16F);
        float crouch = crouchIn * (1.0F - crouchOut);

        // Move both shoulder pivots towards the centre and extend both hands to
        // the same grip point. The item transform below flips only Excalibur.
        this.rightArm.x = blend(this.rightArm.x, -1.80F, pose);
        this.leftArm.x = blend(this.leftArm.x, 1.80F, pose);
        this.rightArm.xRot = blend(this.rightArm.xRot, -Mth.HALF_PI, pose);
        this.rightArm.yRot = blend(this.rightArm.yRot, -0.10F, pose);
        this.rightArm.zRot = blend(this.rightArm.zRot, 0.0F, pose);
        this.leftArm.xRot = blend(this.leftArm.xRot, -Mth.HALF_PI, pose);
        this.leftArm.yRot = blend(this.leftArm.yRot, 0.10F, pose);
        this.leftArm.zRot = blend(this.leftArm.zRot, 0.0F, pose);

        // Compress the silhouette on landing, then stand up before recovery.
        this.body.xRot = blend(this.body.xRot, 0.22F, crouch);
        this.head.xRot = blend(this.head.xRot, -0.12F, crouch);
        this.body.y = blend(this.body.y, 1.0F, crouch);
        this.rightArm.y = blend(this.rightArm.y, 3.0F, crouch);
        this.leftArm.y = blend(this.leftArm.y, 3.0F, crouch);
        this.rightLeg.xRot = blend(this.rightLeg.xRot, 0.0F, pose);
        this.leftLeg.xRot = blend(this.leftLeg.xRot, 0.0F, pose);
        this.rightLeg.xRot = blend(this.rightLeg.xRot, -0.24F, crouch);
        this.leftLeg.xRot = blend(this.leftLeg.xRot, -0.24F, crouch);
    }

    private void poseDashWindup(float progress) {
        float p = smooth(progress);
        this.body.xRot = blend(this.body.xRot, 0.52F, p);
        this.head.xRot = blend(this.head.xRot, -0.22F, p);
        this.rightArm.xRot = blend(this.rightArm.xRot, -1.28F, p);
        this.rightArm.yRot = blend(this.rightArm.yRot, -0.38F, p);
        this.leftArm.xRot = blend(this.leftArm.xRot, 0.64F, p);
        this.rightLeg.xRot = blend(this.rightLeg.xRot, 0.74F, p);
        this.leftLeg.xRot = blend(this.leftLeg.xRot, -0.88F, p);
    }

    private void poseDash(float progress) {
        float pulse = Mth.sin(progress * (float) Math.PI);
        this.body.xRot = 0.68F;
        this.head.xRot = -0.32F;
        // Excalibur leads the charge like a fencing thrust instead of trailing beside the body.
        this.rightArm.xRot = -1.56F + pulse * 0.04F;
        this.rightArm.yRot = -0.08F;
        this.rightArm.zRot = 0.02F;
        this.leftArm.xRot = 0.52F;
        this.leftArm.yRot = 0.20F;
        // Fencing stance: left foot leads while the right leg trails behind.
        this.leftLeg.xRot = -0.54F;
        this.leftLeg.yRot = -0.14F;
        this.rightLeg.xRot = 0.40F;
        this.rightLeg.yRot = 0.12F;
    }

    private void poseLeapWindup(float progress) {
        float p = smooth(progress);
        this.body.xRot = blend(this.body.xRot, 0.36F, p);
        this.head.xRot = blend(this.head.xRot, -0.30F, p);
        this.rightArm.xRot = blend(this.rightArm.xRot, -2.55F, p);
        this.rightArm.yRot = blend(this.rightArm.yRot, -0.24F, p);
        this.leftArm.xRot = blend(this.leftArm.xRot, -1.65F, p);
        this.leftArm.yRot = blend(this.leftArm.yRot, 0.34F, p);
        this.rightLeg.xRot = blend(this.rightLeg.xRot, 0.92F, p);
        this.leftLeg.xRot = blend(this.leftLeg.xRot, 0.92F, p);
    }

    private void poseLeap(float progress) {
        float arc = Mth.sin(progress * (float) Math.PI);
        this.body.xRot = -0.18F + arc * 0.22F;
        this.head.xRot = 0.18F;
        this.rightArm.xRot = -2.86F;
        this.rightArm.yRot = -0.18F;
        this.leftArm.xRot = -2.14F;
        this.leftArm.yRot = 0.28F;
        // Keep the jump silhouette without folding both legs into a seated pose.
        // This is over twenty degrees straighter than the previous -1.18 radian pose.
        this.rightLeg.xRot = -0.78F + arc * 0.12F;
        this.leftLeg.xRot = -0.74F + arc * 0.10F;
        this.rightLeg.yRot = 0.24F;
        this.leftLeg.yRot = -0.24F;
    }

    private void poseSlam(float progress) {
        float recovery = smooth((progress - 0.28F) / 0.72F);
        this.body.xRot = blend(0.72F, 0.0F, recovery);
        this.head.xRot = blend(-0.46F, this.head.xRot, recovery);
        this.rightArm.xRot = blend(-0.12F, 0.0F, recovery);
        this.rightArm.yRot = blend(0.34F, 0.0F, recovery);
        this.leftArm.xRot = blend(-0.82F, 0.0F, recovery);
        this.leftArm.yRot = blend(-0.24F, 0.0F, recovery);
        this.rightLeg.xRot = blend(0.58F, 0.0F, recovery);
        this.leftLeg.xRot = blend(0.58F, 0.0F, recovery);
    }

    @Override
    public void translateToHand(FallenKingRenderState state, HumanoidArm arm, PoseStack poseStack) {
        super.translateToHand(state, arm, poseStack);
        if (state.combatAnimation == FallenKingAnimation.DASH && arm == HumanoidArm.RIGHT) {
            // Excalibur's third-person item transform contains a 55 degree display tilt.
            // Compensate it during the dash so the blade follows the extended arm as a thrust.
            poseStack.mulPose(Axis.XP.rotationDegrees(55.0F));
        }
        if (state.combatAnimation == FallenKingAnimation.GROUND_STAB && arm == HumanoidArm.RIGHT) {
            float turn = smooth((state.combatAnimationTick - 2.0F) / 5.0F);
            float restore = smooth((state.combatAnimationTick - 38.0F) / 9.0F);
            float poseAmount = Mth.lerp(restore, turn, 0.0F);
            float xRotation = GROUND_STAB_BLADE_PITCH * poseAmount;
            float zRotation = GROUND_STAB_OUTWARD_TILT * poseAmount;

            /*
             * The item model adds a [0, 4, 0.5] pixel third-person translation
             * after this hook. Rotating first also rotates that offset, which was
             * why the hilt floated eight pixels below and beside the hand. Apply
             * the exact inverse displacement before the rotations so the grip
             * remains fixed for the entire flip and returns cleanly afterwards.
             */
            float xRadians = xRotation * Mth.DEG_TO_RAD;
            float zRadians = zRotation * Mth.DEG_TO_RAD;
            float sinX = Mth.sin(xRadians);
            float cosX = Mth.cos(xRadians);
            float sinZ = Mth.sin(zRadians);
            float cosZ = Mth.cos(zRadians);
            float rotatedX = -EXCALIBUR_THIRD_PERSON_Y * sinZ;
            float rotatedYBeforeX = EXCALIBUR_THIRD_PERSON_Y * cosZ;
            float rotatedY = rotatedYBeforeX * cosX - EXCALIBUR_THIRD_PERSON_Z * sinX;
            float rotatedZ = rotatedYBeforeX * sinX + EXCALIBUR_THIRD_PERSON_Z * cosX;
            poseStack.translate(
                    -rotatedX,
                    EXCALIBUR_THIRD_PERSON_Y - rotatedY + GROUND_STAB_GRIP_FORWARD * poseAmount,
                    EXCALIBUR_THIRD_PERSON_Z - rotatedZ
            );
            poseStack.mulPose(Axis.XP.rotationDegrees(xRotation));
            poseStack.mulPose(Axis.ZP.rotationDegrees(zRotation));
        }
    }

    private static float smooth(float value) {
        float clamped = Mth.clamp(value, 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    private static float blend(float from, float to, float amount) {
        return Mth.lerp(Mth.clamp(amount, 0.0F, 1.0F), from, to);
    }
}
