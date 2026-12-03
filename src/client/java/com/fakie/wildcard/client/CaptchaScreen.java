package com.fakie.wildcard.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Random;

/**
 * R6 — "КАПЧА": a blocking verification screen. While it is open the player
 * cannot move; solving it (typing the shown code) closes the screen.
 */
public class CaptchaScreen extends Screen {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final Random random = new Random();

    private String code = "";
    private EditBox input;
    private boolean solved;

    public CaptchaScreen() {
        super(Component.literal("Капча"));
        regenerate();
    }

    private void regenerate() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            builder.append(ALPHABET.charAt(this.random.nextInt(ALPHABET.length())));
        }
        this.code = builder.toString();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.input = new EditBox(this.font, cx - 80, cy + 8, 160, 20, Component.literal("Код"));
        this.input.setMaxLength(8);
        this.addRenderableWidget(this.input);
        this.setInitialFocus(this.input);
        this.addRenderableWidget(Button.builder(Component.literal("Проверить"), button -> submit())
                .bounds(cx - 50, cy + 36, 100, 20)
                .build());
    }

    private void submit() {
        if (this.input != null && this.input.getValue().trim().equalsIgnoreCase(this.code)) {
            this.solved = true;
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(null);
            }
        } else {
            regenerate();
            if (this.input != null) {
                this.input.setValue("");
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, this.width, this.height, 0xE0000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        String title = "ПРОВЕРКА: ВЫ НЕ РОБОТ?";
        String hint = "Введите код, чтобы вернуть управление:";
        int cx = this.width / 2;
        int cy = this.height / 2;
        graphics.text(this.font, Component.literal(title), cx - this.font.width(title) / 2, cy - 64, 0xFFFFFFFF);
        graphics.text(this.font, Component.literal(hint), cx - this.font.width(hint) / 2, cy - 46, 0xFFAAAAAA);
        graphics.text(this.font, Component.literal(this.code), cx - this.font.width(this.code) / 2, cy - 22, 0xFF55FF88);
        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    public boolean isSolved() {
        return this.solved;
    }
}
