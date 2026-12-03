package com.fakie.wildcard.card;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/** All conflicting pairs from the prompt file, encoded symmetrically. */
public final class Conflicts {
    private static final String[][] PAIRS = {
            {"S4", "S5"},
            {"S3", "S8"},
            {"S10", "R34"},
            {"R10", "R36"},
            {"R9", "R10"},
            {"R9", "R36"},
            {"R4", "R29"},
            {"R18", "E7"},
            {"R24", "R25"},
            {"R2", "E18"},
            {"R3", "E26"},
            {"R6", "L6"},
            {"R6", "L12"},
            {"R19", "L4"},
            {"L4", "A4"},
            {"E8", "E14"},
            {"E8", "E20"},
            {"E14", "E20"},
            {"E15", "E17"},
            {"E17", "E21"},
            {"E17", "E23"},
            {"E17", "E4"},
            {"E7", "E21"},
            {"E7", "E23"},
            {"E23", "R4"},
            {"E22", "R4"},
            {"E10", "E12"},
            {"E12", "E31"},
            {"E28", "L3"},
            {"E28", "E34"},
            {"E18", "L11"},
            {"E16", "E20"},
            {"R1", "L4"},
            {"S5", "S4"},
            {"S5", "A4"},
            {"S12", "A7"},
            {"L8", "A7"},
            {"L5", "A5"},
            {"R35", "R4"},
            {"R35", "R29"},
            {"R35", "E7"},
            {"R35", "E21"},
            {"R35", "E22"},
            {"R35", "E23"},
            {"A6", "E7"},
            {"A6", "E22"},
            {"A6", "R33"},
            {"A6", "R4"},
            {"A6", "R29"}
    };

    private static final Set<String> KEYS = new HashSet<>();

    static {
        for (String[] pair : PAIRS) {
            KEYS.add(key(pair[0], pair[1]));
        }
    }

    private Conflicts() {
    }

    private static String key(String a, String b) {
        Set<String> sorted = new TreeSet<>();
        sorted.add(a);
        sorted.add(b);
        return String.join("|", sorted);
    }

    public static boolean conflicts(String a, String b) {
        if (a == null || b == null || a.equals(b)) {
            return false;
        }
        return KEYS.contains(key(a, b));
    }

    public static boolean conflictsWithAny(String cardId, Collection<String> activeCards) {
        for (String active : activeCards) {
            if (conflicts(cardId, active)) {
                return true;
            }
        }
        return false;
    }
}
