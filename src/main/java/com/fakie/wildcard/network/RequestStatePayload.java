package com.fakie.wildcard.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RequestStatePayload() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<RequestStatePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("wildcard", "request_state"));

    public static final StreamCodec<FriendlyByteBuf, RequestStatePayload> STREAM_CODEC =
            CustomPacketPayload.codec((payload, output) -> {
            }, input -> new RequestStatePayload());

    @Override
    public CustomPacketPayload.Type<RequestStatePayload> type() {
        return TYPE;
    }
}
