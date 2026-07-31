package com.wardanger.relicsofthefallen.network;

import com.wardanger.relicsofthefallen.RelicsOfTheFallen;
import com.wardanger.relicsofthefallen.content.item.ExcaliburAbility;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Empty serverbound request; every gameplay-relevant condition is verified server-side. */
public record ExcaliburSweepPayload() implements CustomPacketPayload {
    public static final ExcaliburSweepPayload INSTANCE = new ExcaliburSweepPayload();
    public static final Type<ExcaliburSweepPayload> TYPE =
            new Type<>(RelicsOfTheFallen.id("excalibur_sweep"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ExcaliburSweepPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    public static void handle(ExcaliburSweepPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            ExcaliburAbility.tryUse(player);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
