package com.wardanger.relicsofthefallen.client;

import com.wardanger.relicsofthefallen.content.boss.FallenKingAnimation;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

public final class FallenKingRenderState extends HumanoidRenderState {
    public FallenKingAnimation combatAnimation = FallenKingAnimation.NONE;
    public float combatAnimationTick;
}
