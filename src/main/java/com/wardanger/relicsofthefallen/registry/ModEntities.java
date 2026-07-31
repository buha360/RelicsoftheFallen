package com.wardanger.relicsofthefallen.registry;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.boss.FallenKingBoss;
import com.wardanger.relicsofthefallen.content.boss.FallenSubject;
import com.wardanger.relicsofthefallen.content.boss.EmbeddedExcaliburEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, RelicsOfTheFallen.MOD_ID);

    private static final ResourceKey<EntityType<?>> FALLEN_KING_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE,
            RelicsOfTheFallen.id("fallen_king")
    );
    private static final ResourceKey<EntityType<?>> FALLEN_SUBJECT_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE,
            RelicsOfTheFallen.id("fallen_subject")
    );
    private static final ResourceKey<EntityType<?>> EMBEDDED_EXCALIBUR_KEY = ResourceKey.create(
            Registries.ENTITY_TYPE,
            RelicsOfTheFallen.id("embedded_excalibur")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<FallenKingBoss>> FALLEN_KING = ENTITY_TYPES.register(
            "fallen_king",
            () -> EntityType.Builder.of(FallenKingBoss::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.15F)
                    .eyeHeight(1.91F)
                    .clientTrackingRange(10)
                    .notInPeaceful()
                    .noLootTable()
                    .build(FALLEN_KING_KEY)
    );

    public static final DeferredHolder<EntityType<?>, EntityType<FallenSubject>> FALLEN_SUBJECT = ENTITY_TYPES.register(
            "fallen_subject",
            () -> EntityType.Builder.of(FallenSubject::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.74F)
                    .clientTrackingRange(8)
                    .notInPeaceful()
                    .noLootTable()
                    .build(FALLEN_SUBJECT_KEY)
    );

    public static final DeferredHolder<EntityType<?>, EntityType<EmbeddedExcaliburEntity>> EMBEDDED_EXCALIBUR =
            ENTITY_TYPES.register(
                    "embedded_excalibur",
                    () -> EntityType.Builder.of(EmbeddedExcaliburEntity::new, MobCategory.MISC)
                            .sized(0.8F, 1.5F)
                            .clientTrackingRange(8)
                            .updateInterval(20)
                            .build(EMBEDDED_EXCALIBUR_KEY)
            );

    private ModEntities() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(ModEntities::registerAttributes);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(FALLEN_KING.get(), FallenKingBoss.createAttributes().build());
        event.put(FALLEN_SUBJECT.get(), FallenSubject.createAttributes().build());
    }
}
