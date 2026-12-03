package com.fakie.wildcard;

import com.fakie.wildcard.logic.CardEngine;
import com.fakie.wildcard.network.WildCardNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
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
		com.fakie.wildcard.sound.WildcardSounds.init();
		com.fakie.wildcard.command.WildcardCommands.init();

		ServerLifecycleEvents.SERVER_STARTED.register(CardEngine::onServerStarted);
		ServerTickEvents.END_SERVER_TICK.register(CardEngine::onServerTick);

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CardEngine.onPlayerJoin(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CardEngine.onPlayerDisconnect(handler.player));

		ServerLivingEntityEvents.AFTER_DEATH.register(CardEngine::onEntityDeath);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(CardEngine::onLivingDamage);
		UseBlockCallback.EVENT.register(CardEngine::onUseBlock);
		UseEntityCallback.EVENT.register(CardEngine::onUseEntity);
		ItemEvents.USE.register(CardEngine::onUseItem);
		PlayerBlockBreakEvents.AFTER.register(CardEngine::onBlockBreak);
		ServerEntityEvents.ENTITY_LOAD.register(CardEngine::onEntityLoad);

		LOGGER.info("Wildcard initialized with {} cards.", com.fakie.wildcard.card.Cards.count());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
