package com.kve.common.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * KVE's packets each have a hand-written {@code encode(T, FriendlyByteBuf)} / {@code decode(FriendlyByteBuf): T}
 * pair with validations and edge cases (size caps, IOException fallback) that can't be expressed as a
 * {@link StreamCodec#composite} chain. This adapter turns each packet into a {@code CustomPacketPayload}
 * reusing that pair as is, without rewriting their framing/compression.
 * <p>
 * Usage:
 * <pre>{@code
 * public static final StreamCodec<FriendlyByteBuf, MyPacket> STREAM_CODEC =
 *         KvePayloadCodecs.of(MyPacket::encode, MyPacket::decode);
 * }</pre>
 */
public final class KvePayloadCodecs {

    private KvePayloadCodecs() {}

    /** Same signature as the static {@code encode} methods: (value, buffer). */
    @FunctionalInterface
    public interface LegacyEncoder<T> {
        void encode(T value, FriendlyByteBuf buf);
    }

    /** Same signature as the static {@code decode} methods: (buffer) -> value. */
    @FunctionalInterface
    public interface LegacyDecoder<T> {
        T decode(FriendlyByteBuf buf);
    }

    /** Adapts an encode/decode pair with (value, buffer) order, the one the packets use, to {@link StreamCodec}, which expects (buffer, value). A one-line wrapper that doesn't change behavior. */
    public static <T> StreamCodec<FriendlyByteBuf, T> of(LegacyEncoder<T> encoder, LegacyDecoder<T> decoder) {
        return StreamCodec.of(
                (buf, value) -> encoder.encode(value, buf),
                decoder::decode);
    }
}
