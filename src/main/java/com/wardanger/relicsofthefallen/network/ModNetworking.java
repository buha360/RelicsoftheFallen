package com.wardanger.relicsofthefallen.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetworking {
    private ModNetworking() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(
                        ExcaliburSweepPayload.TYPE,
                        ExcaliburSweepPayload.STREAM_CODEC,
                        ExcaliburSweepPayload::handle
                );
    }
}
