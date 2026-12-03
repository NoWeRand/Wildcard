package com.fakie.wildcard.task;

/**
 * Client-side selection made on the world creation screen. The integrated server
 * reads it once when the world is first initialized.
 */
public final class PendingGlobalTask {
    private static volatile GlobalTask selected = GlobalTask.RANDOM;

    private PendingGlobalTask() {
    }

    public static void set(GlobalTask task) {
        selected = task == null ? GlobalTask.RANDOM : task;
    }

    public static GlobalTask get() {
        return selected;
    }

    public static GlobalTask consume() {
        GlobalTask value = selected;
        selected = GlobalTask.RANDOM;
        return value;
    }

    public static void reset() {
        selected = GlobalTask.RANDOM;
    }
}
