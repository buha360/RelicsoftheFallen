package com.wardanger.relicsofthefallen.content.map;

import com.mojang.serialization.Codec;
import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class LegendProgressSavedData extends SavedData {
    private static final Codec<Map<String, List<Identifier>>> DISCOVERED_CODEC =
            Codec.unboundedMap(Codec.STRING, Identifier.CODEC.listOf());

    public static final Codec<LegendProgressSavedData> CODEC = DISCOVERED_CODEC.xmap(
            LegendProgressSavedData::new,
            data -> data.discoveredByPlayer
    );

    public static final SavedDataType<LegendProgressSavedData> TYPE = new SavedDataType<>(
            RelicsOfTheFallen.id("legend_progress"),
            LegendProgressSavedData::new,
            CODEC
    );

    private final Map<String, List<Identifier>> discoveredByPlayer = new HashMap<>();

    public LegendProgressSavedData() {
    }

    private LegendProgressSavedData(Map<String, List<Identifier>> discoveredByPlayer) {
        discoveredByPlayer.forEach((playerId, legends) ->
                this.discoveredByPlayer.put(playerId, new ArrayList<>(legends))
        );
    }

    public static LegendProgressSavedData get(ServerLevel level) {
        return level.getServer().getDataStorage().computeIfAbsent(TYPE);
    }

    public Set<Identifier> discoveredBy(UUID playerId) {
        return new HashSet<>(this.discoveredByPlayer.getOrDefault(playerId.toString(), List.of()));
    }

    public void markDiscovered(UUID playerId, Legend legend) {
        List<Identifier> discovered = this.discoveredByPlayer.computeIfAbsent(playerId.toString(), ignored -> new ArrayList<>());
        if (!discovered.contains(legend.id())) {
            discovered.add(legend.id());
            this.setDirty();
        }
    }
}
