package com.fakie.wildcard.client;

import com.fakie.wildcard.WildCard;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Simple visual effects for the implemented cards. */
public class WildcardHud implements HudElement {
    /** PNG banners the player drops into assets/wildcard/textures/gui/. */
    private static final Identifier SWINLINE = WildCard.id("textures/gui/swinline.png");
    private static final Identifier DELETE_MOD = WildCard.id("textures/gui/deletemod.png");

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !ClientWildcardState.initialized()) {
            return;
        }

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        if (ClientWildcardState.active("S12")) {
            int bannerWidth = 160;
            int bannerHeight = 45;
            int x = width - bannerWidth - 8;
            int y = 8;
            if (textureExists(minecraft, SWINLINE)) {
                graphics.blit(SWINLINE, x, y, bannerWidth, bannerHeight, 0.0F, 0.0F, 1.0F, 1.0F);
            } else {
                int textBannerWidth = 120;
                graphics.fill(x, y, x + textBannerWidth, y + 20, 0xCC000000);
                graphics.fill(x, y, x + textBannerWidth, y + 1, 0xFFFF4FA3);
                String text = "SWINLINE";
                graphics.text(minecraft.font, Component.literal(text),
                        x + (textBannerWidth - minecraft.font.width(text)) / 2, y + 6, 0xFFFF77CC);
            }
        }

        if (ClientWildcardState.active("S6")) {
            // A single fake "hair" strand wavering on the screen.
            long time = Util.getMillis();
            int baseX = width / 2 + 30;
            int baseY = height / 2 - 70;
            for (int i = 0; i < 26; i++) {
                int x = baseX + (int) (Math.sin(time / 300.0 + i * 0.35) * 4.0);
                int y = baseY + i;
                graphics.fill(x, y, x + 1, y + 1, i % 3 == 0 ? 0xFF2E2016 : 0xFF1B120A);
            }
        }

        if (ClientWildcardState.active("R12")) {
            int centerX = width / 2;
            int centerY = height / 2;
            graphics.fill(centerX - 70, centerY - 45, centerX + 70, centerY + 45, 0x22FFD800);
            graphics.fill(centerX - 48, centerY - 30, centerX + 48, centerY + 30, 0x44FFCC00);
            graphics.fill(centerX - 26, centerY - 16, centerX + 26, centerY + 16, 0x66FFC400);
        }

        if (ClientWildcardState.active("L8")) {
            long cycle = Util.getMillis() % 60000L;
            if (cycle < 5000L) {
                graphics.fill(0, 0, width, height, 0xFF0000AA);
                String headline = ":( ПРОИЗОШЛА ОШИБКА СИСТЕМЫ WILDCARD";
                String line1 = "Каждую минуту здешние мобы превращаются в других.";
                String line2 = "Игра вернётся через 5 секунд...";
                graphics.text(minecraft.font, Component.literal(headline),
                        width / 2 - minecraft.font.width(headline) / 2, height / 2 - 30, 0xFFFFFFFF);
                graphics.text(minecraft.font, Component.literal(line1),
                        width / 2 - minecraft.font.width(line1) / 2, height / 2 - 10, 0xFFCCCCFF);
                graphics.text(minecraft.font, Component.literal(line2),
                        width / 2 - minecraft.font.width(line2) / 2, height / 2 + 6, 0xFFCCCCFF);
            }
        }

        if (ClientWildcardState.active("A7")) {
            long cycle = Util.getMillis() % 30000L;
            if (cycle < 5000L) {
                if (textureExists(minecraft, DELETE_MOD)) {
                    int bannerWidth = 320;
                    int bannerHeight = 120;
                    int x = width / 2 - bannerWidth / 2;
                    int y = height / 2 - bannerHeight / 2;
                    graphics.blit(DELETE_MOD, x, y, bannerWidth, bannerHeight, 0.0F, 0.0F, 1.0F, 1.0F);
                } else {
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

    private static boolean textureExists(Minecraft minecraft, Identifier id) {
        return !minecraft.getResourceManager().getResourceStack(id).isEmpty();
    }
}
