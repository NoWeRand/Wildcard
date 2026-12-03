package com.fakie.wildcard.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Simple visual effects for the implemented cards. */
public class WildcardHud implements HudElement {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !ClientWildcardState.initialized()) {
            return;
        }

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        if (ClientWildcardState.active("S12")) {
            int bannerWidth = 120;
            int x = width - bannerWidth - 8;
            int y = 8;
            graphics.fill(x, y, x + bannerWidth, y + 20, 0xCC000000);
            graphics.fill(x, y, x + bannerWidth, y + 1, 0xFFFF4FA3);
            String text = "SWINLINE";
            graphics.text(minecraft.font, Component.literal(text),
                    x + (bannerWidth - minecraft.font.width(text)) / 2, y + 6, 0xFFFF77CC);
        }

        if (ClientWildcardState.active("R12")) {
            int centerX = width / 2;
            int centerY = height / 2;
            graphics.fill(centerX - 70, centerY - 45, centerX + 70, centerY + 45, 0x22FFD800);
            graphics.fill(centerX - 48, centerY - 30, centerX + 48, centerY + 30, 0x44FFCC00);
            graphics.fill(centerX - 26, centerY - 16, centerX + 26, centerY + 16, 0x66FFC400);
        }

        if (ClientWildcardState.active("A7")) {
            long cycle = Util.getMillis() % 30000L;
            if (cycle < 5000L) {
                int bannerHeight = 70;
                int y = height / 2 - bannerHeight / 2;
                graphics.fill(0, y, width, y + bannerHeight, 0xDD220000);
                graphics.fill(0, y, width, y + 3, 0xFFFF2222);
                graphics.fill(0, y + bannerHeight - 3, width, y + bannerHeight, 0xFFFF2222);
                String text = "DELETE MOD";
                graphics.text(minecraft.font, Component.literal(text),
                        width / 2 - minecraft.font.width(text) / 2, y + 18, 0xFFFF4444);
                String sub = "игра скоро вернётся...";
                graphics.text(minecraft.font, Component.literal(sub),
                        width / 2 - minecraft.font.width(sub) / 2, y + 42, 0xFFAA8888);
            }
        }
    }
}
