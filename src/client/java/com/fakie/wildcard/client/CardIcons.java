package com.fakie.wildcard.client;

import com.fakie.wildcard.card.Card;
import com.fakie.wildcard.card.Rarity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Card artwork. Every icon is a regular vanilla item, so the menu renders the
 * same models the game already ships with and no extra files are needed.
 */
public final class CardIcons {
    private static final Map<String, String> ITEM_IDS = new HashMap<>();
    private static final Map<String, ItemStack> CACHE = new HashMap<>();

    static {
        // Simple
        put("S1", "note_block");
        put("S2", "jukebox");
        put("S3", "oak_sign");
        put("S4", "magenta_concrete");
        put("S5", "gray_concrete");
        put("S6", "brown_wool");
        put("S7", "written_book");
        put("S8", "cooked_beef");
        put("S9", "barrier");
        put("S10", "armor_stand");
        put("S11", "goat_horn");
        put("S12", "white_wool");
        put("S13", "glowstone");
        put("S14", "apple");
        put("S15", "oak_planks");

        // Rare
        put("R1", "water_bucket");
        put("R2", "furnace");
        put("R3", "stone");
        put("R4", "rabbit_foot");
        put("R5", "goat_horn");
        put("R6", "painting");
        put("R7", "slime_block");
        put("R8", "redstone_block");
        put("R9", "barrel");
        put("R10", "carved_pumpkin");
        put("R11", "spyglass");
        put("R12", "honey_bottle");
        put("R13", "redstone_lamp");
        put("R14", "oak_leaves");
        put("R15", "oak_sign");
        put("R16", "goat_horn");
        put("R17", "saddle");
        put("R18", "copper_block");
        put("R19", "water_bucket");
        put("R20", "bone_meal");
        put("R21", "carrot_on_a_stick");
        put("R22", "brick");
        put("R23", "golden_carrot");
        put("R24", "pumpkin");
        put("R25", "gold_nugget");
        put("R26", "cake");
        put("R27", "stick");
        put("R28", "ender_pearl");
        put("R29", "lead");
        put("R30", "heart_of_the_sea");
        put("R31", "short_grass");
        put("R32", "gold_ingot");
        put("R33", "sculk");
        put("R34", "iron_block");
        put("R35", "creeper_spawn_egg");
        put("R36", "ender_eye");

        // Epic
        put("E1", "wheat");
        put("E2", "tnt");
        put("E3", "egg");
        put("E4", "iron_sword");
        put("E5", "chest_minecart");
        put("E6", "diamond");
        put("E7", "iron_golem_spawn_egg");
        put("E8", "beef");
        put("E9", "iron_ore");
        put("E10", "copper_ingot");
        put("E11", "writable_book");
        put("E12", "gold_block");
        put("E13", "ominous_bottle");
        put("E14", "potato");
        put("E15", "totem_of_undying");
        put("E16", "sugar");
        put("E17", "wooden_sword");
        put("E18", "furnace");
        put("E19", "crossbow");
        put("E20", "beetroot");
        put("E21", "golden_apple");
        put("E22", "turtle_egg");
        put("E23", "carved_pumpkin");
        put("E24", "arrow");
        put("E25", "spyglass");
        put("E26", "oak_log");
        put("E27", "snow");
        put("E28", "emerald");
        put("E29", "target");
        put("E30", "name_tag");
        put("E31", "gold_ore");
        put("E32", "spider_eye");
        put("E33", "pufferfish");
        put("E34", "poppy");

        // Legendary
        put("L1", "command_block");
        put("L2", "leather_helmet");
        put("L3", "emerald_block");
        put("L4", "water_bucket");
        put("L5", "ender_pearl");
        put("L6", "leather_boots");
        put("L7", "bell");
        put("L8", "blue_concrete");
        put("L9", "diamond_block");
        put("L10", "bone_block");
        put("L11", "emerald");
        put("L12", "music_disc_cat");
        put("L13", "bundle");

        // Arcana
        put("A1", "observer");
        put("A2", "grass_block");
        put("A3", "feather");
        put("A4", "fire_charge");
        put("A5", "obsidian");
        put("A6", "scaffolding");
        put("A7", "structure_void");
    }

    private CardIcons() {
    }

    private static void put(String cardId, String itemId) {
        ITEM_IDS.put(cardId, itemId);
    }

    public static ItemStack of(Card card) {
        ItemStack cached = CACHE.get(card.id());
        if (cached != null) {
            return cached;
        }

        Item item = BuiltInRegistries.ITEM
                .getOptional(Identifier.withDefaultNamespace(ITEM_IDS.getOrDefault(card.id(), "")))
                .orElseGet(() -> fallback(card.rarity()));
        ItemStack stack = new ItemStack(item);
        CACHE.put(card.id(), stack);
        return stack;
    }

    private static Item fallback(Rarity rarity) {
        return switch (rarity) {
            case SIMPLE -> Items.PAPER;
            case RARE -> Items.IRON_INGOT;
            case EPIC -> Items.AMETHYST_SHARD;
            case LEGENDARY -> Items.NETHER_STAR;
            case ARCANA -> Items.END_CRYSTAL;
        };
    }
}
