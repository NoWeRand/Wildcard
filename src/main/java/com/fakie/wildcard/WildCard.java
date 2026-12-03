package com.fakie.wildcard;

import com.fakie.wildcard.logic.CardEngine;
import com.fakie.wildcard.network.WildCardNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WildCard implements ModInitializer {
	public static final String MOD_ID = "wildcard";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		WildCardNetworking.init();

		ServerLifecycleEvents.SERVER_STARTED.register(CardEngine::onServerStarted);
		ServerTickEvents.END_SERVER_TICK.register(CardEngine::onServerTick);

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CardEngine.onPlayerJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CardEngine.onPlayerDisconnect(handler.player));

		ServerLivingEntityEvents.AFTER_DEATH.register(CardEngine::onEntityDeath);
		UseBlockCallback.EVENT.register(CardEngine::onUseBlock);

		LOGGER.info("Wildcard initialized with {} cards.", com.fakie.wildcard.card.Cards.count());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
