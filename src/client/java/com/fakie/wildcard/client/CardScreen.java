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
 * <p>The world behind the screen stays visible and blurred. At rest the cards
 * sit in a tight horizontal stack along the bottom edge, each showing only its
 * top third like a hand of cards peeking out of a sleeve. Hovering a card (or
 * walking the deck with the arrow keys) pulls it out: it animates to the exact
 * centre of the screen and is shown in full, while the rest stay tucked away.
 * Enter/right-click cancels the pulled-out card, I/Escape closes the screen.</p>
 */
public class CardScreen extends Screen {
    private static final int CARD_WIDTH = 134;
    private static final int CARD_HEIGHT = 190;
    private static final int CARD_STEP = 14;

    /** How much of a resting card pokes above the bottom edge. */
    private static final float PEEK_FRACTION = 1.0F / 3.0F;

    private static final float TITLE_SCALE = 1.35F;
    private static final int TITLE_LINE_HEIGHT = 11;
    private static final int TITLE_MAX_LINES = 3;
    private static final int TITLE_Y = 51;

    private static final int BODY_TOP = 0xFF1A1B22;
    private static final int BODY_BOTTOM = 0xFF0C0D12;
    private static final int BADGE_BG = 0xFF14151B;
    private static final int MUTED = 0xFFB4B7C2;
    private static final int DIM = 0xFF717584;

    private final Map<String, Float> liftByCard = new HashMap<>();
    private final List<CardView> views = new ArrayList<>();

    private String selectedId;
    private String hoveredId;
    private float deckLeft;
    private boolean deckPlaced;
    private float uiScale = 1.0F;
    private long lastFrameMs;
    private int lastMouseX = Integer.MIN_VALUE;
    private int lastMouseY = Integer.MIN_VALUE;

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
        this.lastMouseX = Integer.MIN_VALUE;
        this.lastMouseY = Integer.MIN_VALUE;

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

        // Hovering a resting card pulls it out. Because the deck slides until
        // the pulled-out card is centred, re-testing every frame would let the
        // deck chase a stationary pointer; only test when the mouse actually
        // moves, so the pulled-out card stays put.
        boolean mouseMoved = (int) mouseX != this.lastMouseX || (int) mouseY != this.lastMouseY;
        this.lastMouseX = (int) mouseX;
        this.lastMouseY = (int) mouseY;

        if (mouseMoved) {
            String hit = this.hitTest(mouseX, mouseY);
            if (hit != null) {
                this.selectedId = hit;
            }
            this.hoveredId = hit;
        }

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
        // The deck opens completely at rest: a card is only pulled out when
        // the player hovers it or walks through the deck with the arrows.
        if (this.selectedId != null && indexOf(cards, this.selectedId) < 0) {
            this.selectedId = null;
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
            index = direction >= 0 ? 0 : cards.size() - 1;
        } else {
            index = Math.floorMod(index + direction, cards.size());
        }
        this.selectedId = cards.get(index).id();
        this.hoveredId = this.selectedId;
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
        // Leave room at the top for the header and at the bottom for the
        // resting deck, then cap the card so the pulled-out card fits the
        // screen with a little breathing room around it.
        float availableHeight = Math.max(120.0F, this.height - 96.0F);
        float scale = Math.min(1.35F, availableHeight / CARD_HEIGHT);
        scale = Math.max(0.55F, scale);
        scale = Math.min(scale, (this.width - 24.0F) / CARD_WIDTH);

        float cardWidth = CARD_WIDTH * scale;
        float cardHeight = CARD_HEIGHT * scale;
        float step = CARD_STEP * scale;
        float restTop = this.height - cardHeight * PEEK_FRACTION;
        float deckWidth = cardWidth + step * Math.max(0, count - 1);

        return new Layout(scale, cardWidth, cardHeight, step, restTop, deckWidth);
    }

    private float targetDeckLeft(List<Card> cards, Layout layout) {
        int index = indexOf(cards, this.selectedId);
        if (index < 0) {
            // Nothing is pulled out: keep the whole resting hand centred.
            return (this.width - layout.deckWidth()) * 0.5F;
        }

        // The pulled-out card is what the eye follows, so the deck slides until
        // that card sits exactly in the middle of the screen.
        float slotCenter = index * layout.step() + layout.cardWidth() * 0.5F;
        return this.width * 0.5F - slotCenter;
    }

    private void buildViews(List<Card> cards, Layout layout) {
        this.views.clear();

        float liftedLeft = (this.width - layout.cardWidth()) * 0.5F;
        float liftedTop = (this.height - layout.cardHeight()) * 0.5F;

        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            float restX = this.deckLeft + i * layout.step();
            float lift = this.liftByCard.getOrDefault(card.id(), 0.0F);
            float x = Mth.lerp(lift, restX, liftedLeft);
            float y = Mth.lerp(lift, layout.restTop(), liftedTop);

            if (x + layout.cardWidth() < -12.0F || x > this.width + 12.0F) {
                continue;
            }

            this.views.add(new CardView(
                    card,
                    Math.round(x),
                    Math.round(y),
                    Math.round(layout.cardWidth()),
                    Math.round(layout.cardHeight()),
                    Math.round(restX),
                    Math.round(layout.restTop())
            ));
        }

        // Resting cards keep their left-to-right stacking; the pulled-out card
        // is drawn last so it sits on top of the whole deck.
        this.views.sort(Comparator.comparingDouble(
                view -> this.liftByCard.getOrDefault(view.card().id(), 0.0F)));
    }

    private String hitTest(double mouseX, double mouseY) {
        // Keep the pulled-out card alive while the pointer stays on it.
        if (this.selectedId != null) {
            for (CardView view : this.views) {
                if (view.card().id().equals(this.selectedId) && contains(view, mouseX, mouseY)) {
                    return this.selectedId;
                }
            }
        }

        // Otherwise the pointer picks the topmost resting strip it is over.
        for (int i = this.views.size() - 1; i >= 0; i--) {
            CardView view = this.views.get(i);
            if (containsRest(view, mouseX, mouseY)) {
                return view.card().id();
            }
        }
        return null;
    }

    private static boolean contains(CardView view, double x, double y) {
        return x >= view.x() && x < view.x() + view.width()
                && y >= view.y() && y < view.y() + view.height();
    }

    private static boolean containsRest(CardView view, double x, double y) {
        return x >= view.restX() && x < view.restX() + view.width()
                && y >= view.restTop();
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

        // Description. The pulled-out card is shown in full, so it can use the
        // whole card face.
        int descriptionY = dividerY + 21;
        int safeBottom = CARD_HEIGHT - 24;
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
        this.drawNav(graphics, cards);
        this.drawNotice(graphics, now);
    }

    /** The only persistent chrome is a pair of arrows at the bottom. */
    private void drawNav(GuiGraphicsExtractor graphics, List<Card> cards) {
        if (cards.size() <= 1) {
            return;
        }

        int y = this.height - 15;
        float center = this.width / 2.0F;
        this.drawCenteredText(graphics, "←", center - 34.0F, y, 1.6F, MUTED, true);
        this.drawCenteredText(graphics, "→", center + 34.0F, y, 1.6F, MUTED, true);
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
        int y = 14;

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

    private void drawCenteredText(GuiGraphicsExtractor graphics, String text, float centerX, float y,
                                  float scale, int color, boolean shadow) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, y);
        graphics.pose().scale(scale, scale);
        graphics.text(this.font, text, -this.font.width(text) / 2, 0, color, shadow);
        graphics.pose().popMatrix();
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

    private record CardView(Card card, int x, int y, int width, int height,
                            int restX, int restTop) {
    }

    private record Layout(float scale, float cardWidth, float cardHeight,
                          float step, float restTop, float deckWidth) {
    }
}
