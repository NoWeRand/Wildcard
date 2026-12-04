package com.fakie.wildcard.client;

import com.fakie.wildcard.card.Card;
import com.fakie.wildcard.card.Rarity;
import com.fakie.wildcard.network.CancelCardPayload;
import com.fakie.wildcard.network.RequestStatePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * In-game card deck.
 *
 * <p>The world behind the screen stays visible and blurred, while the cards
 * are laid out as one tight horizontal stack — exactly like the HTML mock-up
 * the design was based on. Arrow keys walk through the deck, the selected
 * card lifts above the rest, Enter cancels it, I/Escape closes the screen.</p>
 */
public class CardScreen extends Screen {
    private static final int CARD_WIDTH = 134;
    private static final int CARD_HEIGHT = 190;
    private static final float CARD_LIFT = 0.75F;
    private static final int CARD_STEP = 14;

    private static final float TITLE_SCALE = 1.35F;
    private static final int TITLE_LINE_HEIGHT = 11;
    private static final int TITLE_MAX_LINES = 3;
    private static final int TITLE_Y = 51;

    private static final int BODY_TOP = 0xFF1A1B22;
    private static final int BODY_BOTTOM = 0xFF0C0D12;
    private static final int BADGE_BG = 0xFF14151B;
    private static final int TEXT = 0xFFF1F2F6;
    private static final int MUTED = 0xFFB4B7C2;
    private static final int DIM = 0xFF717584;
    private static final int GREEN = 0xFF55D66B;

    private final Map<String, Float> liftByCard = new HashMap<>();
    private final List<CardView> views = new ArrayList<>();

    private String selectedId;
    private String hoveredId;
    private float deckLeft;
    private boolean deckPlaced;
    private float uiScale = 1.0F;
    private long lastFrameMs;

    private String notice = "";
    private int noticeColor = 0xFFFF7A7A;
    private long noticeUntil;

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

        // The menu must never work with a stale mirror.
        if (ClientPlayNetworking.canSend(RequestStatePayload.TYPE)) {
            ClientPlayNetworking.send(new RequestStatePayload());
        }

        this.lastFrameMs = 0L;
        this.deckPlaced = false;
        this.views.clear();
        this.liftByCard.clear();
        this.selectedId = null;
        this.hoveredId = null;

        this.ensureSelection(this.cards());
    }

    // ------------------------------------------------------------------
    // Background
    // ------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // This is the same blur the vanilla in-game menus use. It blurs
        // everything that was rendered before the screen opened, while the
        // dark wash + gradients keep the cards readable on any scene.
        this.extractBlurredBackground(graphics);
        graphics.fill(0, 0, this.width, this.height, 0xA6000000);
        graphics.fillGradient(0, 0, this.width, Math.max(56, this.height / 5), 0x66000000, 0x00000000);
        graphics.fillGradient(0, this.height - Math.max(72, this.height / 6), this.width, this.height, 0x00000000, 0x99000000);
    }

    // ------------------------------------------------------------------
    // Frame
    // ------------------------------------------------------------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        List<Card> cards = this.cards();
        this.ensureSelection(cards);

        long now = Util.getMillis();
        float delta = this.lastFrameMs == 0L ? 16.0F : Math.min(64.0F, now - this.lastFrameMs);
        this.lastFrameMs = now;
        float smoothing = 1.0F - (float) Math.exp(-delta / 75.0);

        this.updateLifts(cards, smoothing);

        Layout layout = this.layout(cards.size());
        this.uiScale = layout.scale();

        float targetLeft = this.targetDeckLeft(cards, layout);
        if (!this.deckPlaced) {
            this.deckLeft = targetLeft;
            this.deckPlaced = true;
        } else {
            this.deckLeft = Mth.lerp(smoothing, this.deckLeft, targetLeft);
        }

        this.buildViews(cards, layout);
        this.hoveredId = this.hitTest(mouseX, mouseY);

        this.drawDeckShadow(graphics, layout);

        for (CardView view : this.views) {
            boolean selected = view.card().id().equals(this.selectedId);
            boolean hovered = view.card().id().equals(this.hoveredId);
            this.drawCard(graphics, view, selected, hovered, now);
        }

        if (cards.isEmpty()) {
            this.drawEmptyDeck(graphics, now);
        }

        this.drawChrome(graphics, cards, now);
    }

    // ------------------------------------------------------------------
    // State helpers
    // ------------------------------------------------------------------

    private List<Card> cards() {
        List<Card> result = new ArrayList<>(ClientWildcardState.cards());
        result.sort(Comparator
                .comparingInt((Card card) -> card.rarity().ordinal())
                .thenComparingInt(card -> cardNumber(card.id()))
                .thenComparing(Card::id));
        return result;
    }

    private static int cardNumber(String id) {
        int index = 0;
        while (index < id.length() && !Character.isDigit(id.charAt(index))) {
            index++;
        }

        int number = 0;
        while (index < id.length() && Character.isDigit(id.charAt(index))) {
            number = number * 10 + (id.charAt(index) - '0');
            index++;
        }
        return number;
    }

    private void ensureSelection(List<Card> cards) {
        if (cards.isEmpty()) {
            this.selectedId = null;
            return;
        }
        if (this.selectedId == null || indexOf(cards, this.selectedId) < 0) {
            this.selectedId = cards.get(0).id();
        }
    }

    private static int indexOf(List<Card> cards, String id) {
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private Card selectedCard(List<Card> cards) {
        int index = indexOf(cards, this.selectedId);
        return index < 0 ? null : cards.get(index);
    }

    private void moveSelection(int direction) {
        List<Card> cards = this.cards();
        if (cards.isEmpty()) {
            return;
        }

        int index = indexOf(cards, this.selectedId);
        if (index < 0) {
            index = 0;
        }
        index = Math.floorMod(index + direction, cards.size());
        this.selectedId = cards.get(index).id();
    }

    private void updateLifts(List<Card> cards, float smoothing) {
        Set<String> present = new HashSet<>();
        for (Card card : cards) {
            present.add(card.id());
        }
        this.liftByCard.keySet().retainAll(present);

        for (Card card : cards) {
            float current = this.liftByCard.getOrDefault(card.id(), 0.0F);
            float target = card.id().equals(this.selectedId) ? 1.0F : 0.0F;
            this.liftByCard.put(card.id(), Mth.lerp(smoothing, current, target));
        }
    }

    // ------------------------------------------------------------------
    // Layout
    // ------------------------------------------------------------------

    private Layout layout(int count) {
        boolean compact = this.height < 330;
        float availableHeight = Math.max(120.0F, this.height - (compact ? 34.0F : 48.0F));
        float scale = Math.min(1.35F, availableHeight / (CARD_HEIGHT * (1.0F + CARD_LIFT)));
        scale = Math.max(0.55F, scale);
        scale = Math.min(scale, (this.width - 24.0F) / CARD_WIDTH);

        float cardWidth = CARD_WIDTH * scale;
        float cardHeight = CARD_HEIGHT * scale;
        float step = CARD_STEP * scale;
        float totalHeight = cardHeight * (1.0F + CARD_LIFT);
        float top = compact
                ? Math.max(14.0F, (this.height - totalHeight) * 0.5F + 2.0F)
                : Math.max(26.0F, (this.height - totalHeight) * 0.5F + 2.0F);
        float baseline = top + totalHeight;
        float deckWidth = cardWidth + step * Math.max(0, count - 1);

        return new Layout(scale, cardWidth, cardHeight, step, baseline, deckWidth);
    }

    private float targetDeckLeft(List<Card> cards, Layout layout) {
        float margin = 18.0F;
        if (layout.deckWidth() <= this.width - margin * 2.0F) {
            return (this.width - layout.deckWidth()) * 0.5F;
        }

        int index = Math.max(0, indexOf(cards, this.selectedId));
        float center = index * layout.step() + layout.cardWidth() * 0.5F;
        float target = this.width * 0.5F - center;
        float min = this.width - margin - layout.deckWidth();
        float max = margin;
        return Mth.clamp(target, min, max);
    }

    private void buildViews(List<Card> cards, Layout layout) {
        this.views.clear();

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            float baseX = this.deckLeft + i * layout.step();
            if (baseX + layout.cardWidth() < -12.0F || baseX > this.width + 12.0F) {
                continue;
            }

            float lift = this.liftByCard.getOrDefault(card.id(), 0.0F);
            float top = layout.baseline() - layout.cardHeight() * (1.0F + CARD_LIFT * lift);
            this.views.add(new CardView(
                    card,
                    Math.round(baseX),
                    Math.round(top),
                    Math.round(layout.cardWidth()),
                    Math.round(layout.cardHeight()),
                    i == cards.size() - 1
            ));
        }
    }

    private String hitTest(double mouseX, double mouseY) {
        for (int i = this.views.size() - 1; i >= 0; i--) {
            CardView view = this.views.get(i);
            if (mouseX >= view.x() && mouseX < view.x() + view.width()
                    && mouseY >= view.y() && mouseY < view.y() + view.height()) {
                return view.card().id();
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Card rendering
    // ------------------------------------------------------------------

    private void drawCard(GuiGraphicsExtractor graphics, CardView view, boolean selected, boolean hovered, long now) {
        Card card = view.card();
        int rarityColor = card.rarity().color();
        boolean rainbow = card.rarity() == Rarity.ARCANA;
        int frameColor = hovered ? 0xFFF0F2F8 : rarityColor;

        graphics.pose().pushMatrix();
        graphics.pose().translate(view.x(), view.y());
        graphics.pose().scale(this.uiScale, this.uiScale);

        // Soft shadow under the card.
        this.roundRect(graphics, 3, 6, CARD_WIDTH, CARD_HEIGHT, 10, 0x66000000);

        if (selected) {
            int glow = rainbow ? rainbow(now, 0.0F) : rarityColor;
            for (int i = 4; i >= 1; i--) {
                this.roundRect(graphics,
                        -i, -i,
                        CARD_WIDTH + i * 2, CARD_HEIGHT + i * 2,
                        10 + i,
                        withAlpha(glow, 8 + (4 - i) * 4));
            }
        }

        // Frame and body.
        this.roundRect(graphics, 0, 0, CARD_WIDTH, CARD_HEIGHT, 10, frameColor);
        this.roundRect(graphics, 2, 2, CARD_WIDTH - 4, CARD_HEIGHT - 4, 8, 0xFF0A0B10);
        this.roundRect(graphics, 5, 5, CARD_WIDTH - 10, CARD_HEIGHT - 10, 7,
                withAlpha(frameColor, selected ? 0x88 : 0x44));
        this.roundRect(graphics, 6, 6, CARD_WIDTH - 12, CARD_HEIGHT - 12, 7, BODY_BOTTOM);
        graphics.fillGradient(8, 8, CARD_WIDTH - 8, CARD_HEIGHT - 8, BODY_TOP, BODY_BOTTOM);
        graphics.fill(10, 7, CARD_WIDTH - 10, 8, 0x22FFFFFF);
        graphics.fill(10, CARD_HEIGHT - 8, CARD_WIDTH - 10, CARD_HEIGHT - 7, 0x44000000);

        int wash = rainbow ? rainbow(now, 0.12F) : rarityColor;
        graphics.fillGradient(8, 8, CARD_WIDTH - 8, 74,
                withAlpha(wash, selected ? 0x2A : 0x18), 0x00000000);

        if (rainbow) {
            this.drawRainbowFrame(graphics, now);
        }

        // Icon badge.
        int badgeWidth = 36;
        int badgeHeight = 36;
        int badgeX = (CARD_WIDTH - badgeWidth) / 2;
        int badgeY = 8;

        this.shield(graphics, badgeX, badgeY, badgeWidth, badgeHeight, withAlpha(frameColor, 0x99));
        this.shield(graphics, badgeX + 1, badgeY + 1, badgeWidth - 2, badgeHeight - 2, BADGE_BG);
        graphics.fillGradient(badgeX + 3, badgeY + 2, badgeX + badgeWidth - 3, badgeY + badgeHeight / 2,
                0x18FFFFFF, 0x00FFFFFF);

        graphics.pose().pushMatrix();
        graphics.pose().translate(badgeX + badgeWidth / 2.0F, badgeY + badgeHeight / 2.0F);
        graphics.pose().scale(1.4F, 1.4F);
        graphics.item(CardIcons.of(card), -8, -8);
        graphics.pose().popMatrix();

        // Title.
        String title = card.name().toUpperCase(Locale.ROOT);
        List<String> titleLines = this.wrap(title, TITLE_SCALE, CARD_WIDTH - 24, TITLE_MAX_LINES);
        this.drawCenteredLines(graphics, titleLines, CARD_WIDTH / 2.0F, TITLE_Y,
                TITLE_SCALE, TITLE_LINE_HEIGHT, rarityColor, true, rainbow, now, 0.0F);

        int dividerY = TITLE_Y + titleLines.size() * TITLE_LINE_HEIGHT + 4;
        this.drawDivider(graphics, dividerY, rarityColor, rainbow, now);

        int rarityY = dividerY + 7;
        String rarityLabel = card.rarity().displayName().toUpperCase(Locale.ROOT);
        this.drawSpacedCentered(graphics, rarityLabel, CARD_WIDTH / 2.0F, rarityY,
                1.0F, rarityColor, 1.5F, rainbow, now);

        // Description. Keep it above the 25% of the card that the rest of the
        // deck covers, otherwise the bottom lines would be hidden by the
        // following cards.
        int descriptionY = dividerY + 21;
        int safeBottom = view.last() ? CARD_HEIGHT - 24 : Math.round(CARD_HEIGHT * CARD_LIFT);
        int maxDescriptionLines = Math.max(2, (safeBottom - descriptionY - 2) / 9);
        List<String> descriptionLines = this.wrap(card.description(), 1.0F, CARD_WIDTH - 20, maxDescriptionLines);
        this.drawCenteredLines(graphics, descriptionLines, CARD_WIDTH / 2.0F, descriptionY,
                1.0F, 9, MUTED, false, false, now, 0.0F);

        // Card code at the bottom.
        String code = card.id() + (card.isImplemented() ? "" : " · WIP");
        int codeColor = card.isImplemented()
                ? (selected || hovered ? 0xFF8D91A0 : 0xFF505463)
                : 0xFFB07A48;
        this.drawCenteredText(graphics, code, CARD_WIDTH / 2.0F, CARD_HEIGHT - 14, 1.0F, codeColor, false);

        graphics.pose().popMatrix();
    }

    private void drawDeckShadow(GuiGraphicsExtractor graphics, Layout layout) {
        if (this.views.isEmpty()) {
            return;
        }

        int left = Math.round(this.deckLeft);
        int right = Math.round(this.deckLeft + layout.deckWidth());
        int baseline = Math.round(layout.baseline());
        graphics.fillGradient(left + 18, baseline - 2, right - 18, baseline + 22, 0x77000000, 0x00000000);
        graphics.fill(left + 30, baseline - 1, right - 30, baseline + 1, 0x55000000);
    }

    private void drawDivider(GuiGraphicsExtractor graphics, int y, int color, boolean rainbow, long now) {
        int x1 = 20;
        int x2 = CARD_WIDTH - 20;
        int lineColor = rainbow ? rainbow(now, 0.3F) : withAlpha(color, 0x66);
        graphics.fill(x1, y, x2, y + 1, lineColor);

        int center = CARD_WIDTH / 2;
        int diamond = rainbow ? rainbow(now, 0.42F) : color;
        for (int row = -2; row <= 2; row++) {
            int half = 2 - Math.abs(row);
            graphics.fill(center - half, y + row, center + half + 1, y + row + 1, diamond);
        }
    }

    private void drawRainbowFrame(GuiGraphicsExtractor graphics, long now) {
        // Six animated segments on each long edge, four on each short edge.
        for (int i = 0; i < 6; i++) {
            int x1 = 10 + (CARD_WIDTH - 20) * i / 6;
            int x2 = 10 + (CARD_WIDTH - 20) * (i + 1) / 6;
            graphics.fill(x1, 0, x2, 2, rainbow(now, i * 0.055F));
            graphics.fill(x1, CARD_HEIGHT - 2, x2, CARD_HEIGHT, rainbow(now, 0.5F + i * 0.055F));
        }
        for (int i = 0; i < 4; i++) {
            int y1 = 10 + (CARD_HEIGHT - 20) * i / 4;
            int y2 = 10 + (CARD_HEIGHT - 20) * (i + 1) / 4;
            graphics.fill(0, y1, 2, y2, rainbow(now, 0.25F + i * 0.08F));
            graphics.fill(CARD_WIDTH - 2, y1, CARD_WIDTH, y2, rainbow(now, 0.75F + i * 0.08F));
        }
    }

    private void drawEmptyDeck(GuiGraphicsExtractor graphics, long now) {
        boolean compact = this.height < 330;
        int width = compact ? 96 : 128;
        int height = compact ? 126 : 180;
        int x = (this.width - width) / 2;
        int y = (this.height - height) / 2 - (compact ? 4 : 8);

        this.roundRect(graphics, x, y, width, height, 10, 0x44FFFFFF);
        this.roundRect(graphics, x + 2, y + 2, width - 4, height - 4, 8, 0xCC0B0C10);
        this.roundRect(graphics, x + 5, y + 5, width - 10, height - 10, 7, 0x33FFFFFF);

        this.drawCenteredText(graphics, "?", x + width / 2.0F, y + height / 2.0F - 24,
                compact ? 3.0F : 4.0F, 0xFF555A69, false);
        this.drawCenteredText(graphics, "НЕТ АКТИВНЫХ КАРТ", this.width / 2.0F, y + height + 10,
                compact ? 1.0F : 1.2F, MUTED, false);
        this.drawCenteredText(graphics, "Карты выпадают по ходу игры", this.width / 2.0F, y + height + 24,
                0.9F, DIM, false);
    }

    // ------------------------------------------------------------------
    // Header / footer
    // ------------------------------------------------------------------

    private void drawChrome(GuiGraphicsExtractor graphics, List<Card> cards, long now) {
        if (this.height < 330) {
            // Keep the tiny window clean: the cards are the interface.
            this.drawSpacedCentered(graphics, "КОЛОДА", this.width / 2.0F, 4.0F,
                    1.0F, 0xFF8A8E9B, 1.5F, false, now);
            this.drawRightText(graphics, ClientWildcardState.collected() + " / 1000",
                    this.width - 10.0F, 6.0F, 0.9F, DIM, false);

            int selected = indexOf(cards, this.selectedId);
            if (cards.size() > 1 && selected >= 0) {
                this.drawText(graphics, (selected + 1) + " / " + cards.size(),
                        10.0F, 6.0F, 0.9F, DIM, false);
            }
        } else {
            String title = this.width >= 520 ? "WILDCARD · КОЛОДА" : "КОЛОДА";
            this.drawSpacedCentered(graphics, title, this.width / 2.0F, 10.0F,
                    1.5F, TEXT, 2.0F, false, now);

            String collected = ClientWildcardState.collected() + " / 1000";
            this.drawRightText(graphics, collected, this.width - 14.0F, 12.0F, 1.0F, DIM, false);

            if (this.width >= 600) {
                String task = ClientWildcardState.initialized()
                        ? ClientWildcardState.taskName()
                        : "ОЖИДАНИЕ...";
                boolean done = ClientWildcardState.completed();
                if (done) {
                    task += " · ГОТОВО";
                }

                String label = "ЗАДАНИЕ";
                int maximum = Math.max(40, this.width / 3 - 64);
                String shortened = this.font.plainSubstrByWidth(task, maximum);
                if (!shortened.equals(task)) {
                    shortened += "…";
                }

                this.drawText(graphics, label, 14.0F, 12.0F, 1.0F, DIM, false);
                this.drawText(graphics, shortened, 14.0F + this.font.width(label) + 6.0F, 12.0F,
                        1.0F, done ? GREEN : 0xFFFFD34E, false);
            }

            // Selected card counter is useful when the deck is longer than the screen.
            if (cards.size() > 1) {
                int selected = indexOf(cards, this.selectedId);
                if (selected >= 0) {
                    String counter = (selected + 1) + " / " + cards.size();
                    this.drawRightText(graphics, counter, this.width - 14.0F, 25.0F, 0.9F, DIM, false);
                }
            }
        }

        this.drawTokenLine(graphics, now);
        this.drawHint(graphics);
        this.drawNotice(graphics, now);
    }

    private void drawTokenLine(GuiGraphicsExtractor graphics, long now) {
        int x = 14;
        int y = this.height - 13;

        if (this.width >= 720) {
            this.drawText(graphics, "ОТМЕНА", x, y, 0.9F, DIM, false);
            x += this.font.width("ОТМЕНА") + 7;
        }

        for (Rarity rarity : Rarity.values()) {
            String value = rarity.shortName() + " " + ClientWildcardState.cancelTokens(rarity);
            int color = rarity == Rarity.ARCANA ? rainbow(now, 0.2F) : rarity.color();
            this.drawText(graphics, value, x, y, 0.9F, color, false);
            x += this.font.width(value) + 7;
        }
    }

    private void drawHint(GuiGraphicsExtractor graphics) {
        String hint;
        if (this.width >= 680) {
            hint = "← →  ВЫБРАТЬ   ·   ENTER  ОТМЕНА   ·   I / ESC  ЗАКРЫТЬ";
        } else if (this.width >= 470) {
            hint = "← →  ·  ENTER  ·  I / ESC";
        } else {
            hint = "← →  ·  ENTER  ·  ESC";
        }
        this.drawCenteredText(graphics, hint, this.width / 2.0F, this.height - 13.0F,
                0.9F, DIM, false);
    }

    private void drawNotice(GuiGraphicsExtractor graphics, long now) {
        if (this.notice.isEmpty() || now >= this.noticeUntil) {
            return;
        }

        float remaining = (this.noticeUntil - now) / 1000.0F;
        int alpha = (int) (255.0F * Math.min(1.0F, remaining / 0.35F));
        if (alpha <= 0) {
            return;
        }

        String text = this.font.plainSubstrByWidth(this.notice, this.width - 70);
        if (!text.equals(this.notice)) {
            text += "…";
        }

        int textWidth = (int) (this.font.width(text) * 1.05F);
        int backgroundWidth = textWidth + 26;
        int x = (this.width - backgroundWidth) / 2;
        int y = this.height - 44;

        this.roundRect(graphics, x, y, backgroundWidth, 19, 6,
                withAlpha(0x0B0C10, Math.min(225, alpha)));
        this.roundRect(graphics, x + 1, y + 1, backgroundWidth - 2, 17, 5,
                withAlpha(0x15161D, Math.min(235, alpha)));
        graphics.fill(x + 8, y + 18, x + backgroundWidth - 8, y + 19,
                withAlpha(this.noticeColor, Math.min(150, alpha)));
        this.drawCenteredText(graphics, text, this.width / 2.0F, y + 6, 1.05F,
                withAlpha(this.noticeColor, alpha), false);
    }

    private void showNotice(String text, int color) {
        this.notice = text;
        this.noticeColor = color;
        this.noticeUntil = Util.getMillis() + 3500L;
    }

    // ------------------------------------------------------------------
    // Input
    // ------------------------------------------------------------------

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isLeft() || event.isUp()) {
            this.moveSelection(-1);
            return true;
        }
        if (event.isRight() || event.isDown()) {
            this.moveSelection(1);
            return true;
        }
        if (event.keycode() == InputConstants.KEY_RETURN) {
            this.cancelSelected();
            return true;
        }
        if (event.keycode() == InputConstants.KEY_I) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        String id = this.hitTest(event.x(), event.y());
        if (id == null) {
            return false;
        }

        if (event.button() == 0) {
            if (id.equals(this.selectedId) && doubleClick) {
                this.cancelSelected();
            } else {
                this.selectedId = id;
            }
            return true;
        }

        if (event.button() == 1) {
            this.selectedId = id;
            this.cancelSelected();
            return true;
        }

        return false;
    }

    private void cancelSelected() {
        Card card = this.selectedCard(this.cards());
        if (card == null) {
            return;
        }

        if (ClientWildcardState.cancelTokens(card.rarity()) <= 0) {
            this.showNotice("Нет отмены редкости " + card.rarity().displayName() + ".", 0xFFFF7A7A);
            return;
        }

        if (!ClientPlayNetworking.canSend(CancelCardPayload.TYPE)) {
            this.showNotice("Сервер не принимает отмены.", 0xFFFF7A7A);
            return;
        }

        ClientPlayNetworking.send(new CancelCardPayload(card.id()));
        this.showNotice("Отмена [" + card.id() + "] отправлена…", 0xFFFFD34E);
    }

    // ------------------------------------------------------------------
    // Drawing primitives
    // ------------------------------------------------------------------

    private void roundRect(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int color) {
        if (width <= 0 || height <= 0) {
            return;
        }

        int r = Math.max(0, Math.min(radius, Math.min(width / 2, height / 2)));
        if (r == 0) {
            graphics.fill(x, y, x + width, y + height, color);
            return;
        }

        graphics.fill(x, y + r, x + width, y + height - r, color);

        for (int row = 0; row < r; row++) {
            int inset = cornerInset(r, row);
            graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, color);
            graphics.fill(x + inset, y + height - 1 - row, x + width - inset, y + height - row, color);
        }
    }

    private static int cornerInset(int radius, int row) {
        float dy = radius - row - 0.5F;
        return radius - (int) Math.round(Math.sqrt(Math.max(0.0F, radius * radius - dy * dy)));
    }

    private void shield(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        int taper = Math.max(4, height / 6);
        int body = height - taper;
        this.roundRect(graphics, x, y, width, body, Math.max(4, width / 5), color);

        for (int row = 0; row < taper; row++) {
            int inset = Math.round(row * (width / 2.0F) / Math.max(1, taper - 1));
            graphics.fill(x + inset, y + body + row, x + width - inset, y + body + row + 1, color);
        }
    }

    private void drawText(GuiGraphicsExtractor graphics, String text, float x, float y,
                          float scale, int color, boolean shadow) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.text(this.font, text, 0, 0, color, shadow);
        graphics.pose().popMatrix();
    }

    private void drawCenteredText(GuiGraphicsExtractor graphics, String text, float centerX, float y,
                                  float scale, int color, boolean shadow) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, y);
        graphics.pose().scale(scale, scale);
        graphics.text(this.font, text, -this.font.width(text) / 2, 0, color, shadow);
        graphics.pose().popMatrix();
    }

    private void drawRightText(GuiGraphicsExtractor graphics, String text, float right, float y,
                               float scale, int color, boolean shadow) {
        this.drawText(graphics, text, right - this.font.width(text) * scale, y, scale, color, shadow);
    }

    private void drawSpacedCentered(GuiGraphicsExtractor graphics, String text, float centerX, float y,
                                    float scale, int color, float spacing,
                                    boolean rainbow, long now) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, y);
        graphics.pose().scale(scale, scale);

        float total = 0.0F;
        for (int i = 0; i < text.length(); i++) {
            total += this.font.width(String.valueOf(text.charAt(i)));
            if (i < text.length() - 1) {
                total += spacing;
            }
        }

        float cursor = -total / 2.0F;
        for (int i = 0; i < text.length(); i++) {
            String character = String.valueOf(text.charAt(i));
            int characterColor = rainbow ? rainbow(now, i * 0.06F) : color;
            graphics.text(this.font, character, Math.round(cursor), 0, characterColor, false);
            cursor += this.font.width(character) + spacing;
        }

        graphics.pose().popMatrix();
    }

    private void drawCenteredLines(GuiGraphicsExtractor graphics, List<String> lines, float centerX, float y,
                                   float scale, float lineHeight, int color, boolean shadow,
                                   boolean rainbow, long now, float hueOffset) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, y);

        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            String line = lines.get(lineIndex);

            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, lineIndex * lineHeight);
            graphics.pose().scale(scale, scale);

            int width = this.font.width(line);
            if (rainbow) {
                float cursor = -width / 2.0F;
                for (int i = 0; i < line.length(); i++) {
                    String character = String.valueOf(line.charAt(i));
                    if (!character.isBlank()) {
                        int characterColor = rainbow(now, hueOffset + lineIndex * 0.07F + i * 0.035F);
                        graphics.text(this.font, character, Math.round(cursor), 0, characterColor, shadow);
                    }
                    cursor += this.font.width(character);
                }
            } else {
                graphics.text(this.font, line, -width / 2, 0, color, shadow);
            }

            graphics.pose().popMatrix();
        }

        graphics.pose().popMatrix();
    }

    private List<String> wrap(String text, float scale, int maximumWidth, int maximumLines) {
        int limit = Math.max(8, (int) (maximumWidth / scale));
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String word : text.trim().split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }

            String candidate = current.isEmpty() ? word : current + " " + word;
            if (this.font.width(candidate) <= limit) {
                if (!current.isEmpty()) {
                    current.append(' ');
                }
                current.append(word);
                continue;
            }

            if (!current.isEmpty()) {
                lines.add(current.toString());
                current.setLength(0);
            }

            String rest = word;
            while (this.font.width(rest) > limit) {
                String part = this.font.plainSubstrByWidth(rest, limit);
                if (part.isEmpty()) {
                    break;
                }
                lines.add(part);
                rest = rest.substring(part.length());
            }
            current.append(rest);
        }

        if (!current.isEmpty()) {
            lines.add(current.toString());
        }

        if (lines.size() > maximumLines) {
            lines = new ArrayList<>(lines.subList(0, maximumLines));
            String last = lines.get(maximumLines - 1);
            while (!last.isEmpty() && this.font.width(last + "…") > limit) {
                last = last.substring(0, last.length() - 1);
            }
            lines.set(maximumLines - 1, last + "…");
        }

        return lines;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private static int rainbow(long now, float offset) {
        float hue = ((now % 8000L) / 8000.0F + offset) % 1.0F;
        if (hue < 0.0F) {
            hue += 1.0F;
        }
        return Mth.hsvToArgb(hue, 0.78F, 1.0F, 255);
    }

    // ------------------------------------------------------------------
    // Data holders
    // ------------------------------------------------------------------

    private record CardView(Card card, int x, int y, int width, int height, boolean last) {
    }

    private record Layout(float scale, float cardWidth, float cardHeight,
                          float step, float baseline, float deckWidth) {
    }
}
