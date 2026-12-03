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
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.List;
import java.util.Locale;

/**
 * Debug / administration commands for the Wildcard card system.
 *
 * <pre>
 *   /givecard &lt;card&gt;             - grant a card, e.g. /givecard E33
 *   /givecard cancel &lt;rarity&gt;     - add one cancellation token, e.g. /givecard cancel E
 *   /givecard cancel &lt;rarity&gt; &lt;n&gt; - add n cancellation tokens
 * </pre>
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
                .then(Commands.argument("card", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(cardSuggestions(), builder))
                        .executes(context -> giveCard(context.getSource(),
                                StringArgumentType.getString(context, "card")))));
    }

    private static List<String> cardSuggestions() {
        return Cards.all().stream().map(Card::id).toList();
    }

    private static List<String> raritySuggestions() {
        return List.of("S", "R", "E", "L", "A");
    }

    private static int giveCard(CommandSourceStack source, String rawId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return 0;
        }
        Card card = Cards.byId(rawId.toUpperCase(Locale.ROOT));
        if (card == null) {
            source.sendFailure(Component.literal("Неизвестная карта: " + rawId));
            return 0;
        }
        WildcardState state = WildcardState.get(server);
        if (!state.isInitialized()) {
            CardEngine.initializeWorld(server, state);
        }
        CardEngine.grantCard(player, state, card);
        WildCardNetworking.broadcast(server);
        return 1;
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
