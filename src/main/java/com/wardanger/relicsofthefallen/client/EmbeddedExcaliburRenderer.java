package com.wardanger.relicsofthefallen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.wardanger.relicsofthefallen.content.boss.EmbeddedExcaliburEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Renders the sword with its hilt up and blade buried into the gilded blackstone. */
public final class EmbeddedExcaliburRenderer extends EntityRenderer<
        EmbeddedExcaliburEntity,
        EmbeddedExcaliburRenderState
> {
    private final ItemModelResolver itemModelResolver;

    public EmbeddedExcaliburRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.0F;
    }

    @Override
    public EmbeddedExcaliburRenderState createRenderState() {
        return new EmbeddedExcaliburRenderState();
    }

    @Override
    public void extractRenderState(
            EmbeddedExcaliburEntity entity,
            EmbeddedExcaliburRenderState state,
            float partialTick
    ) {
        super.extractRenderState(entity, state, partialTick);
        state.yRot = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        this.itemModelResolver.updateForNonLiving(
                state.item,
                entity.getItem(),
                ItemDisplayContext.FIXED,
                entity
        );
    }

    @Override
    public void submit(
            EmbeddedExcaliburRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.72F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.yRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(8.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(135.0F));
        poseStack.scale(1.12F, 1.12F, 1.12F);
        state.item.submit(
                poseStack,
                submitNodeCollector,
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor
        );
        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }
}
