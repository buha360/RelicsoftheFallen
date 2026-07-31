package com.wardanger.relicsofthefallen.client;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.boss.FallenKingBoss;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

public final class FallenKingBossRenderer extends HumanoidMobRenderer<
        FallenKingBoss,
        FallenKingRenderState,
        FallenKingModel
> {
    private static final Identifier TEXTURE = RelicsOfTheFallen.id("textures/entity/fallen_king.png");

    public FallenKingBossRenderer(EntityRendererProvider.Context context) {
        // Bake the complete wide-arm player geometry (including hat, jacket,
        // sleeves and trouser overlays), but deliberately avoid AvatarRenderState:
        // that state owns a default Steve PlayerSkin and is unnecessary for a
        // fixed-texture non-player entity.
        super(context, new FallenKingModel(context.bakeLayer(ModelLayers.PLAYER)), 0.62F);
    }

    @Override
    public FallenKingRenderState createRenderState() {
        return new FallenKingRenderState();
    }

    @Override
    public void extractRenderState(FallenKingBoss entity, FallenKingRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.combatAnimation = entity.getCombatAnimation();
        state.combatAnimationTick = entity.getCombatAnimationTick(partialTick);
    }

    @Override
    public Identifier getTextureLocation(FallenKingRenderState state) {
        return TEXTURE;
    }
}
