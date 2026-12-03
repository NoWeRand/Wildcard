package com.fakie.wildcard.task;

import net.minecraft.util.RandomSource;

import java.util.List;

public enum GlobalTask {
    RANDOM("Случайное"),
    KILL_DRAGON("Убить Дракона"),
    FULL_BEACON("Полный маяк"),
    POWERED_GUARDIAN("Древний страж (усиленный)"),
    ACHIEVEMENTS("100 достижений");

    private static final List<GlobalTask> CONCRETE = List.of(KILL_DRAGON, FULL_BEACON, POWERED_GUARDIAN, ACHIEVEMENTS);
    private final String displayName;

    GlobalTask(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return this.displayName;
    }

    public static List<GlobalTask> selectable() {
        return List.of(values());
    }

    public static GlobalTask resolveRandom(RandomSource random) {
        return CONCRETE.get(random.nextInt(CONCRETE.size()));
    }

    public String advancementId() {
        return switch (this) {
            case KILL_DRAGON -> "minecraft:end/kill_dragon";
            case FULL_BEACON -> "minecraft:nether/create_full_beacon";
            default -> null;
        };
    }

    public static GlobalTask byName(String name) {
        for (GlobalTask task : values()) {
            if (task.name().equalsIgnoreCase(name)) {
                return task;
            }
        }
        return RANDOM;
    }
}
