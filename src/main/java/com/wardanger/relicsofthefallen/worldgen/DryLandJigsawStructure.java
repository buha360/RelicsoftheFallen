package com.wardanger.relicsofthefallen.worldgen;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.MapCodec;
import com.wardanger.relicsofthefallen.registry.ModStructureTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;

import java.util.Optional;

/**
 * A normal data-driven jigsaw structure with a dry, reasonably level ground gate.
 *
 * <p>The wrapped vanilla codec keeps all ordinary jigsaw JSON fields intact. The
 * generated piece layout is inspected before it is accepted, so the check follows
 * the actual random rotation and full three-room footprint.</p>
 */
public final class DryLandJigsawStructure extends Structure {
    public static final MapCodec<DryLandJigsawStructure> CODEC = JigsawStructure.CODEC.xmap(
            DryLandJigsawStructure::new,
            structure -> structure.delegate
    );

    private static final int SAMPLE_STEP = 4;
    private static final int MAX_TERRAIN_RELIEF = 10;

    private final JigsawStructure delegate;

    private DryLandJigsawStructure(JigsawStructure delegate) {
        super(delegate.getModifiedStructureSettings());
        this.delegate = delegate;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Optional<GenerationStub> candidate = delegate.findGenerationPoint(context);
        if (candidate.isEmpty()) {
            return Optional.empty();
        }

        GenerationStub stub = candidate.get();
        StructurePiecesBuilder pieces = stub.getPiecesBuilder();
        if (pieces.isEmpty() || !hasSuitableDryGround(context, pieces.getBoundingBox())) {
            return Optional.empty();
        }

        // Reuse the layout we just inspected instead of asking the captured jigsaw
        // generator to consume randomness and build a potentially different layout.
        return Optional.of(new GenerationStub(stub.position(), Either.right(pieces)));
    }

    private static boolean hasSuitableDryGround(GenerationContext context, BoundingBox footprint) {
        int minimumGround = Integer.MAX_VALUE;
        int maximumGround = Integer.MIN_VALUE;

        for (int x = footprint.minX(); ; x = Math.min(x + SAMPLE_STEP, footprint.maxX())) {
            for (int z = footprint.minZ(); ; z = Math.min(z + SAMPLE_STEP, footprint.maxZ())) {
                int surfaceY = context.chunkGenerator().getBaseHeight(
                        x,
                        z,
                        Heightmap.Types.WORLD_SURFACE_WG,
                        context.heightAccessor(),
                        context.randomState()
                ) - 1;
                NoiseColumn column = context.chunkGenerator().getBaseColumn(
                        x,
                        z,
                        context.heightAccessor(),
                        context.randomState()
                );
                BlockState surface = column.getBlock(surfaceY);
                if (surface.isAir() || !surface.getFluidState().isEmpty() || surface.is(BlockTags.ICE)) {
                    return false;
                }

                int groundY = context.chunkGenerator().getBaseHeight(
                        x,
                        z,
                        Heightmap.Types.OCEAN_FLOOR_WG,
                        context.heightAccessor(),
                        context.randomState()
                ) - 1;
                minimumGround = Math.min(minimumGround, groundY);
                maximumGround = Math.max(maximumGround, groundY);
                if (maximumGround - minimumGround > MAX_TERRAIN_RELIEF) {
                    return false;
                }

                if (z == footprint.maxZ()) {
                    break;
                }
            }
            if (x == footprint.maxX()) {
                break;
            }
        }

        return true;
    }

    @Override
    public StructureType<?> type() {
        return ModStructureTypes.DRY_LAND_JIGSAW.get();
    }
}
