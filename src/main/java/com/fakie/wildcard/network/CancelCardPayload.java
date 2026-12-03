package com.fakie.wildcard.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record CancelCardPayload(String cardId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<CancelCardPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("wildcard", "cancel_card"));

    public static final StreamCodec<FriendlyByteBuf, CancelCardPayload> STREAM_CODEC =
            CustomPacketPayload.codec(CancelCardPayload::write, CancelCardPayload::new);

    private CancelCardPayload(FriendlyByteBuf input) {
        this(input.readUtf());
    }

    private void write(FriendlyByteBuf output) {
        output.writeUtf(this.cardId);
    }

    @Override
    public CustomPacketPayload.Type<CancelCardPayload> type() {
        return TYPE;
    }
}
