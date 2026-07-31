package com.wardanger.relicsofthefallen.content.map;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.registry.ModStructureTags;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;

public enum Legend {
    FALLEN_KING(
            "fallen_king",
            "legend.relicsofthefallen.fallen_king",
            ModStructureTags.FALLEN_KING_HALLS,
            MapDecorationTypes.WOODLAND_MANSION
    ),
    STORMBOUND_TITAN(
            "stormbound_titan",
            "legend.relicsofthefallen.stormbound_titan",
            ModStructureTags.STORMBOUND_SANCTUMS,
            MapDecorationTypes.TRIAL_CHAMBERS
    ),
    DROWNED_HERALD(
            "drowned_herald",
            "legend.relicsofthefallen.drowned_herald",
            ModStructureTags.DROWNED_PALACES,
            MapDecorationTypes.OCEAN_MONUMENT
    );

    private final Identifier id;
    private final String translationKey;
    private final TagKey<Structure> destination;
    private final Holder<MapDecorationType> decoration;

    Legend(String path, String translationKey, TagKey<Structure> destination, Holder<MapDecorationType> decoration) {
        this.id = RelicsOfTheFallen.id(path);
        this.translationKey = translationKey;
        this.destination = destination;
        this.decoration = decoration;
    }

    public Identifier id() {
        return this.id;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public TagKey<Structure> destination() {
        return this.destination;
    }

    public Holder<MapDecorationType> decoration() {
        return this.decoration;
    }

    public static Optional<Legend> byId(Identifier id) {
        return Arrays.stream(values()).filter(legend -> legend.id.equals(id)).findFirst();
    }

    public static List<Legend> shuffledCandidates(Set<Identifier> discovered, RandomSource random) {
        List<Legend> candidates = Arrays.stream(values())
                .filter(legend -> !discovered.contains(legend.id))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        shuffle(candidates, random);

        List<Legend> repeats = Arrays.stream(values())
                .filter(legend -> discovered.contains(legend.id))
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        shuffle(repeats, random);
        candidates.addAll(repeats);
        return candidates;
    }

    private static void shuffle(List<Legend> candidates, RandomSource random) {
        for (int index = candidates.size() - 1; index > 0; index--) {
            int swapWith = random.nextInt(index + 1);
            Legend previous = candidates.set(index, candidates.get(swapWith));
            candidates.set(swapWith, previous);
        }
    }
}
