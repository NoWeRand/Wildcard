package com.fakie.wildcard.network;

import com.fakie.wildcard.card.Rarity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record StateSyncPayload(String task, boolean initialized, boolean completed,
                               List<String> cards, List<Integer> cancelTokens, int collected) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StateSyncPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("wildcard", "state_sync"));

    public static final StreamCodec<FriendlyByteBuf, StateSyncPayload> STREAM_CODEC =
            CustomPacketPayload.codec(StateSyncPayload::write, StateSyncPayload::new);

    private StateSyncPayload(FriendlyByteBuf input) {
        this(
                input.readUtf(),
                input.readBoolean(),
                input.readBoolean(),
                readStrings(input),
                readInts(input, Rarity.values().length),
                input.readVarInt()
        );
    }

    private void write(FriendlyByteBuf output) {
        output.writeUtf(this.task);
        output.writeBoolean(this.initialized);
        output.writeBoolean(this.completed);
        writeStrings(output, this.cards);
        for (int i = 0; i < Rarity.values().length; i++) {
            int value = i < this.cancelTokens.size() ? this.cancelTokens.get(i) : 0;
            output.writeVarInt(value);
        }
        output.writeVarInt(this.collected);
    }

    private static List<String> readStrings(FriendlyByteBuf input) {
        int size = input.readVarInt();
        List<String> values = new ArrayList<>(Math.min(size, 512));
        for (int i = 0; i < size; i++) {
            values.add(input.readUtf());
        }
        return values;
    }

    private static List<Integer> readInts(FriendlyByteBuf input, int count) {
        List<Integer> values = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            values.add(input.readVarInt());
        }
        return values;
    }

    private static void writeStrings(FriendlyByteBuf output, List<String> values) {
        output.writeVarInt(values.size());
        for (String value : values) {
            output.writeUtf(value);
        }
    }

    @Override
    public CustomPacketPayload.Type<StateSyncPayload> type() {
        return TYPE;
    }
}
