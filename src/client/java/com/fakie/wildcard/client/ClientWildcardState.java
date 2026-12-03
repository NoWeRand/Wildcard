package com.fakie.wildcard.client;

import com.fakie.wildcard.card.Card;
import com.fakie.wildcard.card.Cards;
import com.fakie.wildcard.card.Rarity;
import com.fakie.wildcard.network.StateSyncPayload;
import com.fakie.wildcard.task.GlobalTask;

import java.util.ArrayList;
import java.util.List;

/** Client-side mirror of the world card state. */
public final class ClientWildcardState {
    private static volatile StateSyncPayload state = new StateSyncPayload(
            GlobalTask.RANDOM.name(), false, false, List.of(), List.of(0, 0, 0, 0, 0), 0);

    private ClientWildcardState() {
    }

    public static void update(StateSyncPayload payload) {
        state = new StateSyncPayload(
                payload.task(),
                payload.initialized(),
                payload.completed(),
                List.copyOf(payload.cards()),
                List.copyOf(payload.cancelTokens()),
                payload.collected()
        );
    }

    public static int collected() {
        return state.collected();
    }

    public static boolean initialized() {
        return state.initialized();
    }

    public static boolean completed() {
        return state.completed();
    }

    public static String taskName() {
        return GlobalTask.byName(state.task()).displayName();
    }

    public static boolean active(String cardId) {
        return state.cards().contains(cardId);
    }

    public static List<Card> cards() {
        List<Card> result = new ArrayList<>();
        for (String id : state.cards()) {
            Card card = Cards.byId(id);
            if (card != null) {
                result.add(card);
            }
        }
        return result;
    }

    public static int cancelTokens(Rarity rarity) {
        int index = rarity.ordinal();
        if (index >= state.cancelTokens().size()) {
            return 0;
        }
        return state.cancelTokens().get(index);
    }
}
