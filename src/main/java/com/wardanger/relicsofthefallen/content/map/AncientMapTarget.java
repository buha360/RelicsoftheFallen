package com.wardanger.relicsofthefallen.content.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record AncientMapTarget(Identifier legend, Identifier dimension, BlockPos position) {
    public static final Codec<AncientMapTarget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("legend").forGetter(AncientMapTarget::legend),
            Identifier.CODEC.fieldOf("dimension").forGetter(AncientMapTarget::dimension),
            BlockPos.CODEC.fieldOf("position").forGetter(AncientMapTarget::position)
    ).apply(instance, AncientMapTarget::new));

    public static final StreamCodec<ByteBuf, AncientMapTarget> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC,
            AncientMapTarget::legend,
            Identifier.STREAM_CODEC,
            AncientMapTarget::dimension,
            BlockPos.STREAM_CODEC,
            AncientMapTarget::position,
            AncientMapTarget::new
    );
}
