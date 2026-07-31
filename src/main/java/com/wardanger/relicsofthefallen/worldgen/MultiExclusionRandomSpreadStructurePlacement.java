package com.wardanger.relicsofthefallen.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wardanger.relicsofthefallen.registry.ModStructurePlacementTypes;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.List;
import java.util.Optional;

/**
 * Random-spread placement with several vanilla-style exclusion zones.
 *
 * <p>Vanilla's random-spread codec accepts only one {@code exclusion_zone}.
 * A hall has a much larger footprint than most structures, so it needs to keep
 * away from several kinds of surface structure without duplicating its entire
 * structure set.</p>
 */
public final class MultiExclusionRandomSpreadStructurePlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<MultiExclusionRandomSpreadStructurePlacement> CODEC =
            RecordCodecBuilder.<MultiExclusionRandomSpreadStructurePlacement>mapCodec(instance ->
                    placementCodec(instance)
                            .and(instance.group(
                                    Codec.intRange(0, 4096).fieldOf("spacing")
                                            .forGetter(RandomSpreadStructurePlacement::spacing),
                                    Codec.intRange(0, 4096).fieldOf("separation")
                                            .forGetter(RandomSpreadStructurePlacement::separation),
                                    InteractionSettings.CODEC.forGetter(placement -> new InteractionSettings(
                                            placement.spreadType(),
                                            placement.exclusionZones()
                                    ))
                            ))
                            .apply(instance, (offset, reductionMethod, frequency, salt, vanillaExclusion,
                                    spacing, separation, interactions) -> new MultiExclusionRandomSpreadStructurePlacement(
                                    offset,
                                    reductionMethod,
                                    frequency,
                                    salt,
                                    vanillaExclusion,
                                    spacing,
                                    separation,
                                    interactions.spreadType(),
                                    interactions.exclusionZones()
                            ))
            ).validate(MultiExclusionRandomSpreadStructurePlacement::validate);

    private final List<StructurePlacement.ExclusionZone> exclusionZones;

    private MultiExclusionRandomSpreadStructurePlacement(
            Vec3i locateOffset,
            StructurePlacement.FrequencyReductionMethod frequencyReductionMethod,
            float frequency,
            int salt,
            Optional<StructurePlacement.ExclusionZone> exclusionZone,
            int spacing,
            int separation,
            RandomSpreadType spreadType,
            List<StructurePlacement.ExclusionZone> exclusionZones
    ) {
        super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone, spacing, separation, spreadType);
        this.exclusionZones = List.copyOf(exclusionZones);
    }

    private static DataResult<MultiExclusionRandomSpreadStructurePlacement> validate(
            MultiExclusionRandomSpreadStructurePlacement placement
    ) {
        return placement.spacing() <= placement.separation()
                ? DataResult.error(() -> "Spacing has to be larger than separation")
                : DataResult.success(placement);
    }

    public List<StructurePlacement.ExclusionZone> exclusionZones() {
        return exclusionZones;
    }

    @Override
    public boolean applyInteractionsWithOtherStructures(
            ChunkGeneratorStructureState state,
            int sourceX,
            int sourceZ
    ) {
        if (!super.applyInteractionsWithOtherStructures(state, sourceX, sourceZ)) {
            return false;
        }
        return exclusionZones.stream().noneMatch(zone ->
                state.hasStructureChunkInRange(zone.otherSet(), sourceX, sourceZ, zone.chunkCount())
        );
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModStructurePlacementTypes.MULTI_EXCLUSION_RANDOM_SPREAD.get();
    }

    private record InteractionSettings(
            RandomSpreadType spreadType,
            List<StructurePlacement.ExclusionZone> exclusionZones
    ) {
        private static final MapCodec<InteractionSettings> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR)
                                .forGetter(InteractionSettings::spreadType),
                        StructurePlacement.ExclusionZone.CODEC.listOf().fieldOf("exclusion_zones")
                                .forGetter(InteractionSettings::exclusionZones)
                ).apply(instance, InteractionSettings::new)
        );
    }
}
