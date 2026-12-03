package com.fakie.wildcard.client;

import com.fakie.wildcard.task.GlobalTask;
import com.fakie.wildcard.task.PendingGlobalTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Hand-drawn global task selector on the world creation screen. */
public final class TaskSelector {
    private static final int X = 12;
    private static final int WIDTH = 240;
    private static final int HEIGHT = 20;
    private static final int ROW_HEIGHT = 18;
    private static final int BOTTOM_MARGIN = 32;

    private static boolean open;

    private TaskSelector() {
    }

    private static int buttonY(Screen screen) {
        return screen.height - BOTTOM_MARGIN;
    }

    private static int listY(Screen screen) {
        return buttonY(screen) - ROW_HEIGHT * GlobalTask.selectable().size() - 6;
    }

    public static void render(GuiGraphicsExtractor graphics, Screen screen, int mouseX, int mouseY) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        int x = X;
        int y = buttonY(screen);
        boolean hovered = inside(mouseX, mouseY, x, y, WIDTH, HEIGHT);

        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, hovered ? 0xFF4B4B60 : 0xFF3A3A4A);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + 2, 0xFFFF4FA3);

        String label = "ГЛОБАЛЬНОЕ ЗАДАНИЕ: " + PendingGlobalTask.get().displayName();
        graphics.text(font, Component.literal(font.plainSubstrByWidth(label, WIDTH - 26)), x + 6, y + 6, 0xFFFFFFFF);
        graphics.text(font, Component.literal(open ? "^" : "v"), x + WIDTH - 12, y + 6, 0xFFAAAAAA);

        if (!open) {
            return;
        }

        List<GlobalTask> tasks = GlobalTask.selectable();
        int listTop = listY(screen);
        graphics.fill(x, listTop - 2, x + WIDTH, listTop + tasks.size() * ROW_HEIGHT + 2, 0xFF000000);
        graphics.fill(x + 1, listTop - 1, x + WIDTH - 1, listTop + tasks.size() * ROW_HEIGHT + 1, 0xFF16161C);

        for (int i = 0; i < tasks.size(); i++) {
            GlobalTask task = tasks.get(i);
            int rowY = listTop + i * ROW_HEIGHT;
            boolean rowHover = inside(mouseX, mouseY, x, rowY, WIDTH, ROW_HEIGHT);
            boolean selected = task == PendingGlobalTask.get();

            if (rowHover) {
                graphics.fill(x + 1, rowY, x + WIDTH - 1, rowY + ROW_HEIGHT, 0xFF4B4B60);
            } else if (selected) {
                graphics.fill(x + 1, rowY, x + WIDTH - 1, rowY + ROW_HEIGHT, 0xFF2A2A36);
            }

            String row = (selected ? "> " : "  ") + task.displayName();
            graphics.text(font, Component.literal(row), x + 6, rowY + 5, selected ? 0xFFFF77CC : 0xFFE0E0E0);
        }
    }

    /** Returns true when the click was consumed by the selector. */
    public static boolean click(double mouseX, double mouseY, int button, Screen screen) {
        if (button != 0) {
            return false;
        }

        int x = X;
        int y = buttonY(screen);
        if (inside(mouseX, mouseY, x, y, WIDTH, HEIGHT)) {
            open = !open;
            return true;
        }
        if (!open) {
            return false;
        }

        List<GlobalTask> tasks = GlobalTask.selectable();
        int listTop = listY(screen);
        for (int i = 0; i < tasks.size(); i++) {
            int rowY = listTop + i * ROW_HEIGHT;
            if (inside(mouseX, mouseY, x, rowY, WIDTH, ROW_HEIGHT)) {
                PendingGlobalTask.set(tasks.get(i));
                open = false;
                return true;
            }
        }

        // Click outside the dropdown: close it, but let the click reach the screen.
        open = false;
        return false;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
