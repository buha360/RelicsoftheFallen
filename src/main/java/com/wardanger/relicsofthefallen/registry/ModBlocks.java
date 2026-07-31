package com.wardanger.relicsofthefallen.registry;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.arena.ArenaControllerBlock;
import com.wardanger.relicsofthefallen.content.decor.RoyalWallBannerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelicsOfTheFallen.MOD_ID);

    public static final DeferredBlock<ArenaControllerBlock> ARENA_CONTROLLER = BLOCKS.registerBlock(
            "arena_controller",
            ArenaControllerBlock::new,
            properties -> properties
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3_600_000.0F)
                    .sound(SoundType.DEEPSLATE)
                    .noLootTable()
    );

    public static final DeferredBlock<RoyalWallBannerBlock> FALLEN_KING_BANNER_PRISTINE = BLOCKS.registerBlock(
            "fallen_king_banner_pristine",
            RoyalWallBannerBlock::new,
            properties -> properties
                    .mapColor(MapColor.GOLD)
                    .strength(0.4F)
                    .sound(SoundType.WOOL)
                    .noCollision()
                    .noOcclusion()
                    .noLootTable()
    );

    public static final DeferredBlock<RoyalWallBannerBlock> FALLEN_KING_BANNER_RUINED = BLOCKS.registerBlock(
            "fallen_king_banner_ruined",
            RoyalWallBannerBlock::new,
            properties -> properties
                    .mapColor(MapColor.COLOR_BROWN)
                    .strength(0.25F)
                    .sound(SoundType.WOOL)
                    .noCollision()
                    .noOcclusion()
                    .noLootTable()
    );

    private ModBlocks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
