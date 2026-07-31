package com.wardanger.relicsofthefallen.registry;

import com.mojang.serialization.Codec;
import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.map.AncientMapTarget;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    private static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RelicsOfTheFallen.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AncientMapTarget>> ANCIENT_MAP_TARGET =
            DATA_COMPONENTS.registerComponentType(
                    "ancient_map_target",
                    builder -> builder
                            .persistent(AncientMapTarget.CODEC)
                            .networkSynchronized(AncientMapTarget.STREAM_CODEC)
                            .cacheEncoding()
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ANCIENT_MAP_AUTO_REVEAL_ATTEMPTED =
            DATA_COMPONENTS.registerComponentType(
                    "ancient_map_auto_reveal_attempted",
                    builder -> builder
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
            );

    private ModDataComponents() {
    }

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
