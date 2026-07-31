package com.wardanger.relicsofthefallen;

import com.mojang.logging.LogUtils;
import com.wardanger.relicsofthefallen.data.ModDataGenerators;
import com.wardanger.relicsofthefallen.gametest.StructureGameTestValidator;
import com.wardanger.relicsofthefallen.network.ModNetworking;
import com.wardanger.relicsofthefallen.registry.ModCreativeTabs;
import com.wardanger.relicsofthefallen.registry.ModDataComponents;
import com.wardanger.relicsofthefallen.registry.ModEntities;
import com.wardanger.relicsofthefallen.registry.ModBlockEntities;
import com.wardanger.relicsofthefallen.registry.ModBlocks;
import com.wardanger.relicsofthefallen.registry.ModItems;
import com.wardanger.relicsofthefallen.registry.ModStructureTypes;
import com.wardanger.relicsofthefallen.registry.ModStructurePlacementTypes;
import com.wardanger.relicsofthefallen.registry.ModSounds;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(RelicsOfTheFallen.MOD_ID)
public final class RelicsOfTheFallen {
    public static final String MOD_ID = "relicsofthefallen";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RelicsOfTheFallen(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(StructureGameTestValidator::validate);
        modEventBus.addListener(ModDataGenerators::gatherClientData);
        modEventBus.addListener(ModDataGenerators::gatherServerData);
        modEventBus.addListener(ModNetworking::register);
        ModDataComponents.register(modEventBus);
        ModEntities.register(modEventBus);
        ModSounds.register(modEventBus);
        ModStructurePlacementTypes.register(modEventBus);
        ModStructureTypes.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
