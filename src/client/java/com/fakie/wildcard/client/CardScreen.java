package com.fakie.wildcard.client;

import com.fakie.wildcard.card.Card;
import com.fakie.wildcard.card.Rarity;
import com.fakie.wildcard.network.RequestStatePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Minimal in-game card list: shows active cards and spends cancellation tokens. */
public class CardScreen extends Screen {
    private static final int BOX_WIDTH = 168;
    private static final int BOX_HEIGHT = 36;
    private static final int GAP = 8;
    private static final int PANEL_MARGIN = 20;

    private int page;
    private String notice = "";

    public CardScreen() {
        super(Component.literal("Wildcard Cards"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        // Ask the server for the freshest card list / cancellation tokens so the
        // menu never works with a stale mirror.
        if (ClientPlayNetworking.canSend(RequestStatePayload.TYPE)) {
            ClientPlayNetworking.send(new RequestStatePayload());
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, this.width, this.height, 0xD0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        Font font = this.font;
        int panelWidth = Math.min(this.width - PANEL_MARGIN * 2, 920);
        int panelHeight = this.height - 40;
        int panelX = (this.width - panelWidth) / 2;
        int panelY = 20;

        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xFF121218);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + 2, 0xFFFF4FA3);

        String title = "WILDCARD — КАРТЫ";
        graphics.text(font, Component.literal(title), panelX + (panelWidth - font.width(title)) / 2, panelY + 9, 0xFFFFFFFF);

        String collected = ClientWildcardState.collected() + " / 1000";
        graphics.text(font, Component.literal(collected), panelX + panelWidth - font.width(collected) - 14, panelY + 9, 0xFFFFD700);

        String task = "Задание: " + ClientWildcardState.taskName()
                + (ClientWildcardState.completed() ? " — ВЫПОЛНЕНО" : "");
        graphics.text(font, Component.literal(task), panelX + 14, panelY + 26, ClientWildcardState.completed() ? 0xFF55FF55 : 0xFFFFFF55);

        // Cancellation tokens by rarity.
        int tokenX = panelX + 14;
        int tokenY = panelY + 40;
        for (Rarity rarity : Rarity.values()) {
            String token = rarity.shortName() + ": " + ClientWildcardState.cancelTokens(rarity);
            graphics.text(font, Component.literal(token), tokenX, tokenY, rarity.color());
            tokenX += font.width(token) + 18;
        }

        String hint = "ЛКМ по карте — отменить (нужна отмена той же редкости). I / Esc — закрыть.";
        graphics.text(font, Component.literal(hint), panelX + 14, panelY + 54, 0xFF909090);

        List<Card> cards = new ArrayList<>(ClientWildcardState.cards());
        cards.sort(Comparator.comparingInt((Card card) -> card.rarity().ordinal()).thenComparing(Card::id));

        Grid grid = this.grid(panelX, panelY, panelWidth, panelHeight);
        int pages = Math.max(1, (cards.size() + grid.perPage() - 1) / grid.perPage());
        if (this.page >= pages) {
            this.page = pages - 1;
        }
        if (this.page < 0) {
            this.page = 0;
        }

        int start = this.page * grid.perPage();
        int end = Math.min(cards.size(), start + grid.perPage());
        Card hovered = null;

        for (int index = start; index < end; index++) {
            Card card = cards.get(index);
            int local = index - start;
            int column = local % grid.columns();
            int row = local / grid.columns();
            int x = grid.contentX() + column * (BOX_WIDTH + GAP);
            int y = grid.contentY() + row * (BOX_HEIGHT + GAP);
            if (y + BOX_HEIGHT > panelY + panelHeight - 46) {
                break;
            }

            boolean isHovered = mouseX >= x && mouseX < x + BOX_WIDTH && mouseY >= y && mouseY < y + BOX_HEIGHT;
            if (isHovered) {
                hovered = card;
            }

            int border = isHovered ? 0xFFFFFFFF : card.rarity().color();
            graphics.fill(x, y, x + BOX_WIDTH, y + BOX_HEIGHT, border);
            graphics.fill(x + 1, y + 1, x + BOX_WIDTH - 1, y + BOX_HEIGHT - 1, isHovered ? 0xFF2A2A34 : 0xFF1E1E24);

            String name = font.plainSubstrByWidth(card.name(), BOX_WIDTH - 14);
            graphics.text(font, Component.literal(name), x + 7, y + 6, 0xFFFFFFFF);

            String meta = "[" + card.id() + "] " + card.rarity().displayName()
                    + (card.isImplemented() ? "" : "  WIP");
            graphics.text(font, Component.literal(meta), x + 7, y + 20, card.rarity().color());
        }

        if (cards.isEmpty()) {
            String empty = "Пока нет активных карт.";
            graphics.text(font, Component.literal(empty), panelX + panelWidth / 2 - font.width(empty) / 2,
                    panelY + panelHeight / 2, 0xFFAAAAAA);
        }

        // Footer: the result notice always gets a line of its own so feedback
        // (for example "not enough tokens") is never hidden by the hover text.
        int footerY = panelY + panelHeight - 42;
        int line = 0;
        if (!this.notice.isEmpty()) {
            List<net.minecraft.util.FormattedCharSequence> noticeLines =
                    font.split(Component.literal(this.notice), panelWidth - 30);
            graphics.text(font, noticeLines.get(0), panelX + 14, footerY, 0xFFFF7777);
            line = 1;
        }
        if (hovered != null) {
            List<net.minecraft.util.FormattedCharSequence> descLines = font.split(
                    Component.literal(hovered.id() + ": " + hovered.description()), panelWidth - 30);
            graphics.text(font, descLines.get(0), panelX + 14, footerY + line * 10, 0xFFE0E0E0);
        } else if (line == 0) {
            String info = "Карт на странице: " + (end - start) + " из " + cards.size()
                    + "  ·  ЛКМ по карте — отменить";
            graphics.text(font, Component.literal(info), panelX + 14, footerY, 0xFFB0B0B0);
        }

        // Pagination.
        if (pages > 1) {
            String pageText = (this.page + 1) + " / " + pages;
            int center = panelX + panelWidth / 2;
            graphics.text(font, Component.literal("<"), center - 70, panelY + panelHeight - 18, 0xFFFFFFFF);
            graphics.text(font, Component.literal(pageText), center - font.width(pageText) / 2, panelY + panelHeight - 18, 0xFFAAAAAA);
            graphics.text(font, Component.literal(">"), center + 66, panelY + panelHeight - 18, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return false;
        }

        int panelWidth = Math.min(this.width - PANEL_MARGIN * 2, 920);
        int panelHeight = this.height - 40;
        int panelX = (this.width - panelWidth) / 2;
        int panelY = 20;

        List<Card> cards = new ArrayList<>(ClientWildcardState.cards());
        cards.sort(Comparator.comparingInt((Card card) -> card.rarity().ordinal()).thenComparing(Card::id));

        Grid grid = this.grid(panelX, panelY, panelWidth, panelHeight);
        int pages = Math.max(1, (cards.size() + grid.perPage() - 1) / grid.perPage());

        // Pagination arrows.
        int center = panelX + panelWidth / 2;
        int pageY = panelY + panelHeight - 18;
        if (pages > 1 && event.y() >= pageY - 2 && event.y() <= pageY + 10) {
            if (event.x() >= center - 76 && event.x() <= center - 54) {
                this.page = Math.max(0, this.page - 1);
                return true;
            }
            if (event.x() >= center + 58 && event.x() <= center + 84) {
                this.page = Math.min(pages - 1, this.page + 1);
                return true;
            }
        }

        int start = this.page * grid.perPage();
        int end = Math.min(cards.size(), start + grid.perPage());
        for (int index = start; index < end; index++) {
            Card card = cards.get(index);
            int local = index - start;
            int x = grid.contentX() + (local % grid.columns()) * (BOX_WIDTH + GAP);
            int y = grid.contentY() + (local / grid.columns()) * (BOX_HEIGHT + GAP);
            if (y + BOX_HEIGHT > panelY + panelHeight - 46) {
                break;
            }
            if (event.x() >= x && event.x() < x + BOX_WIDTH && event.y() >= y && event.y() < y + BOX_HEIGHT) {
                if (ClientWildcardState.cancelTokens(card.rarity()) <= 0) {
                    this.notice = "Нет отмены редкости " + card.rarity().displayName() + ".";
                } else {
                    this.notice = "Отправлена отмена для [" + card.id() + "]...";
                    net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
                            new com.fakie.wildcard.network.CancelCardPayload(card.id()));
                }
                return true;
            }
        }

        return false;
    }

    private Grid grid(int panelX, int panelY, int panelWidth, int panelHeight) {
        int contentX = panelX + 14;
        int contentY = panelY + 70;
        int usableWidth = panelWidth - 28;
        int columns = Math.max(1, (usableWidth + GAP) / (BOX_WIDTH + GAP));
        int availableHeight = panelHeight - 70 - 46;
        int rows = Math.max(1, (availableHeight + GAP) / (BOX_HEIGHT + GAP));
        return new Grid(columns, rows, contentX, contentY);
    }

    private record Grid(int columns, int rows, int contentX, int contentY) {
        int perPage() {
            return this.columns * this.rows;
        }
    }
}
