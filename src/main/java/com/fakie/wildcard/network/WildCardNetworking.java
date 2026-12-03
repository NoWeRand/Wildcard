package com.fakie.wildcard.network;

import com.fakie.wildcard.card.Card;
import com.fakie.wildcard.card.Cards;
import com.fakie.wildcard.card.Rarity;
import com.fakie.wildcard.logic.CardEngine;
import com.fakie.wildcard.state.WildcardState;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public final class WildCardNetworking {
    private WildCardNetworking() {
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(StateSyncPayload.TYPE, StateSyncPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(CancelCardPayload.TYPE, CancelCardPayload.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RequestStatePayload.TYPE, RequestStatePayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestStatePayload.TYPE, (payload, context) ->
                context.server().execute(() -> sendState(context.player(), context.server())));

        ServerPlayNetworking.registerGlobalReceiver(CancelCardPayload.TYPE, (payload, context) ->
                context.server().execute(() -> CardEngine.cancelCard(context.player(), payload.cardId())));
    }

    public static StateSyncPayload buildPayload(WildcardState state) {
        List<String> cards = new ArrayList<>(state.activeCards());
        List<Integer> tokens = new ArrayList<>(Rarity.values().length);
        for (Rarity rarity : Rarity.values()) {
            tokens.add(state.cancelTokens(rarity));
        }
        return new StateSyncPayload(state.task().name(), state.isInitialized(), state.isCompleted(), cards, tokens,
                state.collectedCount());
    }

    public static void sendState(ServerPlayer player, MinecraftServer server) {
        WildcardState state = WildcardState.get(server);
        ServerPlayNetworking.send(player, buildPayload(state));
    }

    public static void broadcast(MinecraftServer server) {
        if (server == null) {
            return;
        }
        StateSyncPayload payload = buildPayload(WildcardState.get(server));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static List<Card> resolveCards(List<String> ids) {
        List<Card> cards = new ArrayList<>(ids.size());
        for (String id : ids) {
            Card card = Cards.byId(id);
            if (card != null) {
                cards.add(card);
            }
        }
        return cards;
    }
}
