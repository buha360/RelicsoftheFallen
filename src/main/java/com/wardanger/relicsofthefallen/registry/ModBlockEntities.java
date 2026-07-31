package com.wardanger.relicsofthefallen.registry;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.arena.ArenaControllerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RelicsOfTheFallen.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArenaControllerBlockEntity>> ARENA_CONTROLLER =
            BLOCK_ENTITIES.register(
                    "arena_controller",
                    () -> new BlockEntityType<>(ArenaControllerBlockEntity::new, ModBlocks.ARENA_CONTROLLER.get())
            );

    private ModBlockEntities() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITIES.register(modEventBus);
    }
}
