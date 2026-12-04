package com.fakie.wildcard.command;

import com.fakie.wildcard.card.Card;
import com.fakie.wildcard.card.Cards;
import com.fakie.wildcard.card.Rarity;
import com.fakie.wildcard.logic.CardEngine;
import com.fakie.wildcard.network.WildCardNetworking;
import com.fakie.wildcard.state.WildcardState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Debug / administration commands for the Wildcard card system.
 *
 * <pre>
 *   /givecard &lt;target&gt; &lt;card&gt;        - grant a card by id or name, e.g. /givecard @s E33 or /givecard @s Golden_Rain_FM
 *   /givecard &lt;target&gt; &lt;rarity&gt;      - grant a random card of that rarity, e.g. /givecard @a S
 *   /givecard &lt;target&gt; random        - grant any random card
 *   /givecard &lt;target&gt; all           - grant every card in the game
 *   /givecard &lt;target&gt; del&lt;rarity&gt;   - grant a cancellation of that rarity, e.g. /givecard @s delA
 *   /givecard cancel &lt;rarity&gt;         - add one cancellation token, e.g. /givecard cancel E
 *   /givecard cancel &lt;rarity&gt; &lt;n&gt;     - add n cancellation tokens
 * </pre>
 *
 * <p>{@code <target>} uses the vanilla selector syntax: {@code @a}, {@code @p},
 * {@code @r}, {@code @s} or a plain player name.</p>
 */
public final class WildcardCommands {
    private WildcardCommands() {
    }

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("givecard")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("cancel")
                        .then(Commands.argument("rarity", StringArgumentType.word())
                                .suggests((context, builder) ->
                                        SharedSuggestionProvider.suggest(raritySuggestions(), builder))
                                .executes(context -> giveCancelToken(context.getSource(),
                                        StringArgumentType.getString(context, "rarity"), 1))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                        .executes(context -> giveCancelToken(context.getSource(),
                                                StringArgumentType.getString(context, "rarity"),
                                                IntegerArgumentType.getInteger(context, "count"))))))
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("card", StringArgumentType.word())
                                .suggests((context, builder) ->
                                        SharedSuggestionProvider.suggest(cardSuggestions(), builder))
                                .executes(context -> giveCard(context.getSource(),
                                        EntityArgument.getPlayers(context, "targets"),
                                        StringArgumentType.getString(context, "card"))))));
    }

    private static List<String> cardSuggestions() {
        List<String> suggestions = new ArrayList<>();
        suggestions.add("random");
        suggestions.add("all");
        for (Rarity rarity : Rarity.values()) {
            suggestions.add(rarity.shortName());
            suggestions.add("del" + rarity.shortName());
        }
        for (Card card : Cards.all()) {
            suggestions.add(card.id());
        }
        suggestions.addAll(Cards.englishNames());
        return suggestions;
    }

    private static List<String> raritySuggestions() {
        return List.of("S", "R", "E", "L", "A");
    }

    /**
     * Grants a card to the world (the deck is shared world-wide) and tells the
     * selected players about it.
     *
     * <p>The {@code card} argument may be a concrete id ({@code S1}), an English
     * alias ({@code Golden_Rain_FM}) or the card name in any language; a rarity
     * letter or name ({@code S} / {@code simple}) for a random card of that
     * rarity; {@code random} for any random card; {@code all} for every card in
     * the game; or {@code del<rarity>} (e.g. {@code delA}) for a cancellation of
     * that rarity.</p>
     */
    private static int giveCard(CommandSourceStack source, Collection<ServerPlayer> targets, String rawCard)
            throws CommandSyntaxException {
        if (targets.isEmpty()) {
            source.sendFailure(Component.literal("Не найдено игроков-получателей."));
            return 0;
        }

        MinecraftServer server = source.getServer();
        WildcardState state = WildcardState.get(server);
        if (!state.isInitialized()) {
            CardEngine.initializeWorld(server, state);
        }

        String token = rawCard.trim();
        String upper = token.toUpperCase(Locale.ROOT);
        String who = String.join(", ", targetNames(targets));

        // /givecard <target> delA — a cancellation token for that rarity.
        if (upper.startsWith("DEL") && upper.length() > 3) {
            Rarity rarity = Rarity.byId(token.substring(3));
            if (rarity == null) {
                source.sendFailure(Component.literal("Неизвестная редкость после 'del': " + rawCard
                        + " (delS / delR / delE / delL / delA)"));
                return 0;
            }
            state.addCancelTokens(rarity, 1);
            WildCardNetworking.broadcast(server);
            Component notice = Component.literal("Получена отмена редкости " + rarity.displayName())
                    .withStyle(ChatFormatting.GOLD);
            for (ServerPlayer target : targets) {
                target.sendSystemMessage(notice);
            }
            source.sendSuccess(() -> Component.literal("Отмена редкости " + rarity.displayName()
                    + " выдана: " + who), true);
            return targets.size();
        }

        // /givecard <target> all — every card in the game.
        if (upper.equals("ALL")) {
            for (Card card : Cards.all()) {
                state.addCard(card.id());
            }
            WildCardNetworking.broadcast(server);
            Component notice = Component.literal("Получены все карты (" + Cards.count() + ")")
                    .withStyle(ChatFormatting.GOLD);
            for (ServerPlayer target : targets) {
                target.sendSystemMessage(notice);
            }
            source.sendSuccess(() -> Component.literal("Выданы все карты (" + Cards.count()
                    + ") игрокам: " + who), true);
            return targets.size();
        }

        boolean randomAny = upper.equals("RANDOM") || upper.equals("*");
        boolean randomOfRarity = false;
        boolean duplicate = false;

        Card card;
        if (randomAny) {
            card = CardEngine.drawRandomAny(state);
        } else {
            Card exact = Cards.resolve(token);
            if (exact != null) {
                card = exact;
                if (state.hasCard(card.id())) {
                    duplicate = true;
                    state.addCancelTokens(card.rarity(), 1);
                } else {
                    state.addCard(card.id());
                }
            } else {
                Rarity rarity = Rarity.byId(token);
                if (rarity == null) {
                    source.sendFailure(Component.literal(
                            "Неизвестная карта, редкость или 'random': " + rawCard));
                    return 0;
                }
                randomOfRarity = true;
                card = CardEngine.drawRandom(state, rarity);
            }
        }

        if (card == null) {
            source.sendFailure(Component.literal(randomAny
                    ? "Не осталось доступных карт."
                    : "Не осталось доступных карт этой редкости."));
            return 0;
        }

        Component notice = Component.literal("Получена карта [" + card.id() + "] " + card.name()
                + " (" + card.rarity().displayName() + ")").withStyle(ChatFormatting.GOLD);
        for (ServerPlayer target : targets) {
            target.sendSystemMessage(notice);
        }
        WildCardNetworking.broadcast(server);

        String suffix = duplicate ? " (дубликат — начислена отмена)"
                : randomOfRarity ? " (случайная)" : "";
        source.sendSuccess(() -> Component.literal("Карта " + card.id() + " выдана: " + who + suffix), true);
        return targets.size();
    }

    private static List<String> targetNames(Collection<ServerPlayer> targets) {
        List<String> names = new ArrayList<>(targets.size());
        for (ServerPlayer target : targets) {
            names.add(target.getScoreboardName());
        }
        return names;
    }

    private static int giveCancelToken(CommandSourceStack source, String rawRarity, int count)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return 0;
        }
        Rarity rarity = Rarity.byId(rawRarity);
        if (rarity == null) {
            source.sendFailure(Component.literal("Неизвестная редкость: " + rawRarity + " (S/R/E/L/A)"));
            return 0;
        }
        WildcardState state = WildcardState.get(server);
        state.addCancelTokens(rarity, count);
        source.sendSuccess(() -> Component.literal("+" + count + " отмена редкости "
                + rarity.displayName() + " (теперь " + state.cancelTokens(rarity) + ")"), false);
        WildCardNetworking.broadcast(server);
        return 1;
    }
}
