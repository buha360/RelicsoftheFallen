package com.wardanger.relicsofthefallen.content.decor;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** A thin two-block-tall wall tapestry rendered by a normal cutout block model. */
public final class RoyalWallBannerBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<RoyalWallBannerBlock> CODEC = simpleCodec(RoyalWallBannerBlock::new);

    public RoyalWallBannerBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public MapCodec<RoyalWallBannerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
}
