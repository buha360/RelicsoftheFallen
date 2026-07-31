package com.wardanger.relicsofthefallen.registry;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;

public final class ModStructureTags {
    public static final TagKey<Structure> FALLEN_KING_HALLS = create("fallen_king_halls");
    public static final TagKey<Structure> STORMBOUND_SANCTUMS = create("stormbound_sanctums");
    public static final TagKey<Structure> DROWNED_PALACES = create("drowned_palaces");

    private ModStructureTags() {
    }

    private static TagKey<Structure> create(String path) {
        return TagKey.create(Registries.STRUCTURE, RelicsOfTheFallen.id(path));
    }
}
