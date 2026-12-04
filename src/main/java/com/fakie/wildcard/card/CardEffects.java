package com.fakie.wildcard.card;

import java.util.Set;

/**
 * The subset of cards which has a working (sometimes simplified) effect.
 * Everything else is still collectible and can be activated, but is shown as WIP in the menu.
 */
public final class CardEffects {
    public static final Set<String> IMPLEMENTED = Set.of(
            // Simple
            "S1", "S2", "S4", "S5", "S6", "S8", "S9", "S11", "S12", "S13", "S14", "S15",
            // Rare
            "R1", "R3", "R4", "R5", "R6", "R7", "R8", "R9", "R10", "R11", "R12", "R13", "R14",
            "R15", "R16", "R17", "R18", "R19", "R20", "R21", "R22", "R23", "R24", "R25", "R26",
            "R27", "R29", "R30", "R31", "R32", "R33", "R34", "R35", "R36",
            // Epic
            "E1", "E2", "E3", "E4", "E5", "E6", "E7", "E8", "E9", "E11", "E12", "E13", "E14",
            "E15", "E16", "E17", "E18", "E19", "E20", "E21", "E22", "E23", "E24", "E26", "E27",
            "E28", "E29", "E31", "E32", "E33", "E34",
            // Legendary
            "L1", "L2", "L3", "L4", "L5", "L6", "L7", "L8", "L9", "L10", "L11", "L12", "L13",
            // Arcana
            "A1", "A2", "A3", "A4", "A6", "A7"
    );

    private CardEffects() {
    }

    public static boolean isImplemented(String id) {
        return IMPLEMENTED.contains(id);
    }
}
