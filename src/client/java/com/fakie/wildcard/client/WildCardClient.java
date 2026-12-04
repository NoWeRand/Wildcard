package com.fakie.wildcard.client;

import com.fakie.wildcard.WildCard;
import com.fakie.wildcard.network.StateSyncPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;

public class WildCardClient implements ClientModInitializer {
	public static final KeyMapping OPEN_MENU = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.wildcard.menu", InputConstants.KEY_I, KeyMapping.Category.MISC)
	);

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(StateSyncPayload.TYPE,
				(payload, context) -> context.client().execute(() -> ClientWildcardState.update(payload)));

		HudElementRegistry.addLast(WildCard.id("overlay"), new WildcardHud());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (OPEN_MENU.consumeClick() && client.player != null && client.gui.screen() == null) {
				client.gui.setScreen(new CardScreen());
			}
			ClientOptionsController.tick(client);
			WildcardMusic.tick(client);
		});
	}
}
