package com.fakie.wildcard.client;

import com.fakie.wildcard.task.GlobalTask;
import com.fakie.wildcard.task.PendingGlobalTask;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The global-task selector on the world creation screen. It is a real
 * {@link CycleButton} — the same widget vanilla uses for difficulty and game
 * mode — placed directly below the "Allow Commands" toggle.
 */
public final class TaskSelector {
    private TaskSelector() {
    }

    public static CycleButton<GlobalTask> createButton() {
        return CycleButton.<GlobalTask>builder(
                        task -> Component.literal(task.displayName()),
                        () -> PendingGlobalTask.get())
                .withValues(GlobalTask.selectable())
                .create(0, 0, 150, 20, Component.translatable("wildcard.task.button"),
                        (button, value) -> PendingGlobalTask.set(value));
    }

    /** Keeps the widget directly below the vanilla "Allow Commands" toggle. */
    public static void positionUnder(Screen screen, AbstractWidget widget) {
        AbstractWidget anchor = findAllowCommands(screen);
        if (anchor == null) {
            widget.visible = false;
            return;
        }
        widget.visible = true;
        widget.setX(anchor.getX());
        widget.setY(anchor.getY() + anchor.getHeight() + 4);
        widget.setWidth(anchor.getWidth());
    }

    private static AbstractWidget findAllowCommands(Screen screen) {
        String label = Component.translatable("selectWorld.allowCommands").getString();
        String labelNew = Component.translatable("selectWorld.allowCommands.new").getString();
        for (var child : screen.children()) {
            if (child instanceof AbstractWidget widget) {
                String message = widget.getMessage().getString();
                if (!message.isEmpty() && (message.startsWith(label) || message.startsWith(labelNew))) {
                    return widget;
                }
            }
        }
        return null;
    }
}
