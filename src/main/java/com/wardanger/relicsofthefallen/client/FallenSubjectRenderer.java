package com.wardanger.relicsofthefallen.client;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.boss.FallenSubject;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.BabyZombieModel;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.resources.Identifier;

/** Vanilla zombie body plus its standard armor-and-trim render layers. */
public final class FallenSubjectRenderer extends AbstractZombieRenderer<
        FallenSubject,
        ZombieRenderState,
        ZombieModel<ZombieRenderState>> {
    private static final Identifier TEXTURE = RelicsOfTheFallen.id("textures/entity/fallen_subject.png");

    public FallenSubjectRenderer(EntityRendererProvider.Context context) {
        super(
                context,
                new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)),
                new BabyZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE_BABY)),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), ZombieModel::new),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_BABY_ARMOR, context.getModelSet(), BabyZombieModel::new)
        );
    }

    @Override
    public ZombieRenderState createRenderState() {
        return new ZombieRenderState();
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return TEXTURE;
    }
}
