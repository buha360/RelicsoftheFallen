package com.wardanger.relicsofthefallen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/** Short, client-only first-person arc layered onto the server-authoritative ability. */
public final class ExcaliburSweepAnimation {
    private static final int DURATION_TICKS = 14;
    private static int ticksRemaining;

    private ExcaliburSweepAnimation() {
    }

    public static boolean isPlaying() {
        return ticksRemaining > 0;
    }

    public static void start() {
        ticksRemaining = DURATION_TICKS;
    }

    public static void tick() {
        if (ticksRemaining > 0) {
            ticksRemaining--;
        }
    }

    public static void apply(PoseStack poseStack, HumanoidArm arm, float partialTick) {
        if (!isPlaying()) {
            return;
        }

        float progress = Mth.clamp(
                (DURATION_TICKS - ticksRemaining + partialTick) / DURATION_TICKS,
                0.0F,
                1.0F
        );
        float windup = smooth((progress + 0.10F) / 0.22F);
        float cut = smooth((progress - 0.14F) / 0.48F);
        float recover = smooth((progress - 0.72F) / 0.28F);
        float mirror = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;

        // Hold the blade horizontally on the left, then sweep it out and across to the right.
        float horizontal = Mth.lerp(windup, 0.0F, -0.82F);
        horizontal = Mth.lerp(cut, horizontal, 0.62F);
        horizontal = Mth.lerp(recover, horizontal, 0.0F);
        float vertical = Mth.lerp(windup, 0.0F, 0.10F);
        vertical = Mth.lerp(cut, vertical, -0.04F);
        vertical = Mth.lerp(recover, vertical, 0.0F);
        float forward = Mth.lerp(windup, 0.0F, 0.12F);
        forward = Mth.lerp(cut, forward, -0.78F);
        forward = Mth.lerp(recover, forward, 0.0F);
        poseStack.translate(horizontal * mirror, vertical, forward);

        // The large roll lays the blade flat; yaw turns its edge from left toward right.
        float yaw = Mth.lerp(windup, 0.0F, -42.0F);
        yaw = Mth.lerp(cut, yaw, 46.0F);
        yaw = Mth.lerp(recover, yaw, 0.0F);
        float roll = Mth.lerp(windup, 0.0F, 66.0F);
        roll = Mth.lerp(cut, roll, 78.0F);
        roll = Mth.lerp(recover, roll, 0.0F);
        float pitch = Mth.lerp(windup, 0.0F, -8.0F);
        pitch = Mth.lerp(cut, pitch, 4.0F);
        pitch = Mth.lerp(recover, pitch, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw * mirror));
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll * mirror));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
    }

    private static float smooth(float value) {
        float clamped = Mth.clamp(value, 0.0F, 1.0F);
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }
}
