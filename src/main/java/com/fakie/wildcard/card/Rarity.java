package com.fakie.wildcard.card;

public enum Rarity {
    SIMPLE("Simple", "S", 0xFFD7DBE3, 22),
    RARE("Rare", "R", 0xFF55D66B, 22),
    EPIC("Epic", "E", 0xFFB96BFF, 22),
    LEGENDARY("Legendary", "L", 0xFFFFD34E, 22),
    ARCANA("Arcana", "A", 0xFFFF5FC8, 12);

    private final String displayName;
    private final String shortName;
    private final int color;
    private final int weight;

    Rarity(String displayName, String shortName, int color, int weight) {
        this.displayName = displayName;
        this.shortName = shortName;
        this.color = color;
        this.weight = weight;
    }

    public String displayName() {
        return this.displayName;
    }

    public String shortName() {
        return this.shortName;
    }

    public int color() {
        return this.color;
    }

    public int weight() {
        return this.weight;
    }

    public static Rarity byId(String id) {
        for (Rarity rarity : values()) {
            if (rarity.name().equalsIgnoreCase(id) || rarity.shortName.equalsIgnoreCase(id)) {
                return rarity;
            }
        }
        return null;
    }
}
