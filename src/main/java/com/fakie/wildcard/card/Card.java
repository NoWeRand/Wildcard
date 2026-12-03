package com.fakie.wildcard.card;

import java.util.Locale;

public record Card(String id, Rarity rarity, String name, String description) {
    public boolean isImplemented() {
        return CardEffects.IMPLEMENTED.contains(this.id);
    }

    public String shortName() {
        String value = this.name;
        if (value.length() > 22) {
            value = value.substring(0, 21) + "…";
        }
        return value;
    }

    public String rarityLabel() {
        return this.rarity.displayName().toUpperCase(Locale.ROOT);
    }
}
