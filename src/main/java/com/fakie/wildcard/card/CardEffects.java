package com.fakie.wildcard.card;

import java.util.Set;

/**
 * The subset of cards which has a working (sometimes simplified) effect.
 * Everything else is still collectible and can be activated, but is shown as WIP in the menu.
 */
public final class CardEffects {
    public static final Set<String> IMPLEMENTED = Set.of(
            // Simple
            "S1", "S9", "S12", "S13", "S14",
            // Rare
            "R1", "R3", "R4", "R5", "R7", "R8", "R10", "R11", "R12", "R13", "R14",
            "R18", "R20", "R24", "R25", "R26", "R27", "R29", "R30", "R31", "R36",
            // Epic
            "E8", "E16", "E17", "E18",
            // Legendary
            "L4", "L6", "L10", "L12", "L13",
            // Arcana
            "A1", "A3", "A4", "A7"
    );

    private CardEffects() {
    }

    public static boolean isImplemented(String id) {
        return IMPLEMENTED.contains(id);
    }
}
