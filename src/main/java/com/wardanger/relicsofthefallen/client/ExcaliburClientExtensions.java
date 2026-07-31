package com.wardanger.relicsofthefallen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Keeps the custom motion scoped to Excalibur's own first-person render pass. */
public final class ExcaliburClientExtensions implements IClientItemExtensions {
    @Override
    public boolean applyForgeHandTransform(
            PoseStack poseStack,
            LocalPlayer player,
            HumanoidArm arm,
            ItemStack itemInHand,
            float partialTick,
            float equipProcess,
            float swingProcess
    ) {
        if (!ExcaliburSweepAnimation.isPlaying()) {
            return false;
        }

        // Recreate the vanilla held-item anchor, but deliberately skip its swing transform.
        // Otherwise the vanilla swing and our horizontal cut rotate the sword twice.
        float mirror = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        poseStack.translate(mirror * 0.56F, -0.52F + equipProcess * -0.6F, -0.72F);
        ExcaliburSweepAnimation.apply(poseStack, arm, partialTick);
        return true;
    }
}
