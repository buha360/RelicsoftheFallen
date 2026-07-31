package com.wardanger.relicsofthefallen.registry;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.worldgen.MultiExclusionRandomSpreadStructurePlacement;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStructurePlacementTypes {
    private static final DeferredRegister<StructurePlacementType<?>> STRUCTURE_PLACEMENT_TYPES =
            DeferredRegister.create(BuiltInRegistries.STRUCTURE_PLACEMENT, RelicsOfTheFallen.MOD_ID);

    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<MultiExclusionRandomSpreadStructurePlacement>>
            MULTI_EXCLUSION_RANDOM_SPREAD = STRUCTURE_PLACEMENT_TYPES.register(
                    "multi_exclusion_random_spread",
                    () -> () -> MultiExclusionRandomSpreadStructurePlacement.CODEC
            );

    private ModStructurePlacementTypes() {
    }

    public static void register(IEventBus modEventBus) {
        STRUCTURE_PLACEMENT_TYPES.register(modEventBus);
    }
}
