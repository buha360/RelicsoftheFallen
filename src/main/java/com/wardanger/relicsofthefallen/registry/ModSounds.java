package com.wardanger.relicsofthefallen.registry;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(
            Registries.SOUND_EVENT,
            RelicsOfTheFallen.MOD_ID
    );

    public static final DeferredHolder<SoundEvent, SoundEvent> FALLEN_KING_HALL_MUSIC = SOUNDS.register(
            "music.fallen_king_hall",
            () -> SoundEvent.createVariableRangeEvent(RelicsOfTheFallen.id("music.fallen_king_hall"))
    );

    private ModSounds() {
    }

    public static void register(IEventBus modEventBus) {
        SOUNDS.register(modEventBus);
    }
}
