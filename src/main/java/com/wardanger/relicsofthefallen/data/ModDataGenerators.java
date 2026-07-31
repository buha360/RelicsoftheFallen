package com.wardanger.relicsofthefallen.data;

import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class ModDataGenerators {
    private ModDataGenerators() {
    }

    public static void gatherServerData(GatherDataEvent.Server event) {
        event.addProvider(new FallenKingHallStructureProvider(event.getGenerator().getPackOutput()));
    }

    public static void gatherClientData(GatherDataEvent.Client event) {
        event.addProvider(new FallenKingHallStructureProvider(event.getGenerator().getPackOutput()));
    }
}
