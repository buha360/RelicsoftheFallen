package com.wardanger.relicsofthefallen.client;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.network.ExcaliburSweepPayload;
import com.wardanger.relicsofthefallen.registry.ModItems;
import net.minecraft.client.Minecraft;
import com.wardanger.relicsofthefallen.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = RelicsOfTheFallen.MOD_ID, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FALLEN_KING.get(), FallenKingBossRenderer::new);
        event.registerEntityRenderer(ModEntities.FALLEN_SUBJECT.get(), FallenSubjectRenderer::new);
        event.registerEntityRenderer(ModEntities.EMBEDDED_EXCALIBUR.get(), EmbeddedExcaliburRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(ModKeyMappings.CATEGORY);
        event.register(ModKeyMappings.EXCALIBUR_SWEEP);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new ExcaliburClientExtensions(), ModItems.EXCALIBUR.get());
    }

    @SubscribeEvent
    public static void clientTick(ClientTickEvent.Post event) {
        ExcaliburSweepAnimation.tick();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null || minecraft.screen != null) {
            return;
        }

        while (ModKeyMappings.EXCALIBUR_SWEEP.consumeClick()) {
            var mainHand = minecraft.player.getMainHandItem();
            var offHand = minecraft.player.getOffhandItem();
            var excalibur = mainHand.is(ModItems.EXCALIBUR.get()) ? mainHand
                    : offHand.is(ModItems.EXCALIBUR.get()) ? offHand
                    : null;
            if (excalibur != null
                    && !minecraft.player.getCooldowns().isOnCooldown(excalibur)
                    && !ExcaliburSweepAnimation.isPlaying()) {
                ExcaliburSweepAnimation.start();
                ClientPacketDistributor.sendToServer(ExcaliburSweepPayload.INSTANCE);
            }
        }
    }
}
