package com.fakie.wildcard.logic;

import com.fakie.wildcard.card.Card;
import com.fakie.wildcard.card.Cards;
import com.fakie.wildcard.card.Conflicts;
import com.fakie.wildcard.card.Rarity;
import com.fakie.wildcard.WildCard;
import com.fakie.wildcard.network.WildCardNetworking;
import com.fakie.wildcard.state.WildcardState;
import com.fakie.wildcard.task.GlobalTask;
import com.fakie.wildcard.task.PendingGlobalTask;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.FluidTags;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CardEngine {
    public static final String GUARDIAN_TAG = "wildcard_powered_guardian";

    private static final Identifier R24_SCALE = Identifier.fromNamespaceAndPath("wildcard", "r24_scale");
    private static final Identifier R25_SCALE = Identifier.fromNamespaceAndPath("wildcard", "r25_scale");
    private static final Identifier R26_SPEED = Identifier.fromNamespaceAndPath("wildcard", "r26_speed");
    private static final Identifier R26_HEALTH = Identifier.fromNamespaceAndPath("wildcard", "r26_health");
    private static final Identifier R27_DAMAGE = Identifier.fromNamespaceAndPath("wildcard", "r27_damage");
    private static final Identifier R17_SPEED = Identifier.fromNamespaceAndPath("wildcard", "r17_speed");
    private static final Identifier R21_SPEED = Identifier.fromNamespaceAndPath("wildcard", "r21_speed");

    private static final Rarity[] NON_ARCANA_RARITIES = {
            Rarity.SIMPLE, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY
    };

    private static final List<EntityType<? extends Mob>> RAIN_MOBS = List.of(
            EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.CREEPER, EntityTypes.SPIDER,
            EntityTypes.COW, EntityTypes.PIG, EntityTypes.SHEEP, EntityTypes.CHICKEN
    );

    private static final Map<UUID, PlayerTrack> PLAYER_TRACKS = new HashMap<>();

    /** E2 — set once per tick; read by {@code ServerExplosionMixin}. */
    private static volatile boolean explosionBoost;

    public static boolean isExplosionBoostActive() {
        return explosionBoost;
    }

    /** Items that the "Midas' hand" card turns into their golden equivalent. */
    private static final Map<Item, Item> MIDAS_MAP = Map.ofEntries(
            Map.entry(Items.IRON_INGOT, Items.GOLD_INGOT),
            Map.entry(Items.IRON_NUGGET, Items.GOLD_NUGGET),
            Map.entry(Items.IRON_BLOCK, Items.GOLD_BLOCK),
            Map.entry(Items.IRON_ORE, Items.GOLD_ORE),
            Map.entry(Items.DEEPSLATE_IRON_ORE, Items.DEEPSLATE_GOLD_ORE),
            Map.entry(Items.RAW_IRON, Items.RAW_GOLD),
            Map.entry(Items.RAW_IRON_BLOCK, Items.RAW_GOLD_BLOCK),
            Map.entry(Items.COPPER_INGOT, Items.GOLD_INGOT),
            Map.entry(Items.IRON_SWORD, Items.GOLDEN_SWORD),
            Map.entry(Items.IRON_PICKAXE, Items.GOLDEN_PICKAXE),
            Map.entry(Items.IRON_AXE, Items.GOLDEN_AXE),
            Map.entry(Items.IRON_SHOVEL, Items.GOLDEN_SHOVEL),
            Map.entry(Items.IRON_HOE, Items.GOLDEN_HOE),
            Map.entry(Items.IRON_HELMET, Items.GOLDEN_HELMET),
            Map.entry(Items.IRON_CHESTPLATE, Items.GOLDEN_CHESTPLATE),
            Map.entry(Items.IRON_LEGGINGS, Items.GOLDEN_LEGGINGS),
            Map.entry(Items.IRON_BOOTS, Items.GOLDEN_BOOTS),
            Map.entry(Items.DIAMOND_SWORD, Items.GOLDEN_SWORD),
            Map.entry(Items.DIAMOND_PICKAXE, Items.GOLDEN_PICKAXE),
            Map.entry(Items.DIAMOND_AXE, Items.GOLDEN_AXE),
            Map.entry(Items.DIAMOND_SHOVEL, Items.GOLDEN_SHOVEL),
            Map.entry(Items.DIAMOND_HOE, Items.GOLDEN_HOE),
            Map.entry(Items.DIAMOND_HELMET, Items.GOLDEN_HELMET),
            Map.entry(Items.DIAMOND_CHESTPLATE, Items.GOLDEN_CHESTPLATE),
            Map.entry(Items.DIAMOND_LEGGINGS, Items.GOLDEN_LEGGINGS),
            Map.entry(Items.DIAMOND_BOOTS, Items.GOLDEN_BOOTS)
    );

    private CardEngine() {
    }

    // ---------------------------------------------------------------------
    // World initialization / cards
    // ---------------------------------------------------------------------

    /** Convenience check used by mixins. */
    public static boolean hasCard(ServerLevel level, String cardId) {
        MinecraftServer server = level.getServer();
        if (server == null) {
            return false;
        }
        WildcardState state = WildcardState.get(server);
        return state != null && state.isInitialized() && state.hasCard(cardId);
    }

    public static void onServerStarted(MinecraftServer server) {
        WildcardState state = WildcardState.get(server);
        if (!state.isInitialized()) {
            initializeWorld(server, state);
        }
    }

    public static void initializeWorld(MinecraftServer server, WildcardState state) {
        GlobalTask pending = PendingGlobalTask.consume();
        GlobalTask task = pending == GlobalTask.RANDOM ? GlobalTask.resolveRandom(server.overworld().getRandom()) : pending;
        state.setTask(task);

        // One guaranteed Arcana card, then two cards rolled by rarity weight.
        List<Card> initial = new ArrayList<>();
        Card arcana = drawRandom(state, Rarity.ARCANA);
        if (arcana != null) {
            initial.add(arcana);
        }

        RandomSource random = server.overworld().getRandom();
        int guard = 0;
        while (state.activeCards().size() < 3 && guard++ < 200) {
            Card card = drawRandom(state, rollNonArcana(random));
            if (card == null) {
                // Every card of that rarity is taken or blocked by a conflict.
                card = drawAnyNonArcana(state);
            }
            if (card == null) {
                break;
            }
            initial.add(card);
        }

        state.setInitialized(true);
        WildCard.LOGGER.info("Wildcard task '{}', initial cards: {}", task.displayName(), state.activeCards());
    }

    public static Card drawRandom(WildcardState state, Rarity rarity) {
        List<Card> candidates = new ArrayList<>();
        for (Card card : Cards.byRarity(rarity)) {
            // Only hand out cards whose effect actually works, so nobody is
            // stuck with a dead modifier. Unimplemented cards stay reachable
            // through /givecard for testing.
            if (card.isImplemented() && !state.hasCard(card.id())
                    && !Conflicts.conflictsWithAny(card.id(), state.activeCards())) {
                candidates.add(card);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        Card chosen = candidates.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(candidates.size()));
        state.addCard(chosen.id());
        return chosen;
    }

    /** Draws a random implemented card of any rarity (used by {@code /givecard ... random}). */
    public static Card drawRandomAny(WildcardState state) {
        List<Card> candidates = new ArrayList<>();
        for (Card card : Cards.all()) {
            if (card.isImplemented() && !state.hasCard(card.id())
                    && !Conflicts.conflictsWithAny(card.id(), state.activeCards())) {
                candidates.add(card);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        Card chosen = candidates.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(candidates.size()));
        state.addCard(chosen.id());
        return chosen;
    }

    private static Card drawAnyNonArcana(WildcardState state) {
        List<Card> candidates = new ArrayList<>();
        for (Card card : Cards.all()) {
            if (card.rarity() == Rarity.ARCANA || !card.isImplemented()) {
                continue;
            }
            if (!state.hasCard(card.id()) && !Conflicts.conflictsWithAny(card.id(), state.activeCards())) {
                candidates.add(card);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        Card chosen = candidates.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(candidates.size()));
        state.addCard(chosen.id());
        return chosen;
    }

    public static Rarity rollRarity(RandomSource random) {
        int roll = random.nextInt(100);
        int cursor = 0;
        for (Rarity rarity : Rarity.values()) {
            cursor += rarity.weight();
            if (roll < cursor) {
                return rarity;
            }
        }
        return Rarity.SIMPLE;
    }

    /** Rarity for the two extra starting cards: the guaranteed Arcana is drawn separately. */
    private static Rarity rollNonArcana(RandomSource random) {
        return NON_ARCANA_RARITIES[random.nextInt(NON_ARCANA_RARITIES.length)];
    }

    public static void grantCard(ServerPlayer player, WildcardState state, Card card) {
        if (state.hasCard(card.id())) {
            state.addCancelTokens(card.rarity(), 1);
            message(player, Component.literal("Дубликат карты " + card.id() + " — получена отмена " + card.rarity().displayName() + ".")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        state.addCard(card.id());
        message(player, Component.literal("Получена карта [" + card.id() + "] " + card.name() + " (" + card.rarity().displayName() + ")")
                .withStyle(ChatFormatting.GOLD));
    }

    public static void cancelCard(ServerPlayer player, String cardId) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        WildcardState state = WildcardState.get(server);
        Card card = Cards.byId(cardId);
        if (card == null || !state.hasCard(cardId)) {
            message(player, Component.literal("Эта карта не активна.").withStyle(ChatFormatting.RED));
            return;
        }
        if (!state.consumeCancelToken(card.rarity())) {
            message(player, Component.literal("Нет отмены редкости " + card.rarity().displayName() + ".")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        state.removeCard(cardId);
        message(player, Component.literal("Карта отменена: [" + card.id() + "] " + card.name())
                .withStyle(ChatFormatting.YELLOW));
        WildCardNetworking.broadcast(server);
    }

    // ---------------------------------------------------------------------
    // Advancements / tasks
    // ---------------------------------------------------------------------

    public static void onAdvancement(ServerPlayer player, AdvancementHolder holder) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        String path = holder.id().getPath();
        if (path.startsWith("recipes/")) {
            return;
        }

        WildcardState state = WildcardState.get(server);
        if (!state.isInitialized()) {
            initializeWorld(server, state);
        }
        if (!state.markAdvancementRewarded(holder.id().toString())) {
            return;
        }

        checkTaskAdvancement(player, state, holder);

        Rarity rarity = rollRarity(server.overworld().getRandom());
        if (server.overworld().getRandom().nextInt(100) < 25) {
            state.addCancelTokens(rarity, 1);
            message(player, Component.literal("Получена отмена карты редкости " + rarity.displayName() + ".")
                    .withStyle(ChatFormatting.AQUA));
        } else {
            Card card = drawRandom(state, rarity);
            if (card == null) {
                // All cards of this rarity are taken or conflict: fall back to a cancellation token.
                state.addCancelTokens(rarity, 1);
                message(player, Component.literal("Подходящих карт редкости " + rarity.displayName()
                        + " нет — получена отмена.").withStyle(ChatFormatting.AQUA));
            } else {
                message(player, Component.literal("Получена карта [" + card.id() + "] " + card.name()
                        + " (" + card.rarity().displayName() + ")").withStyle(ChatFormatting.GOLD));
            }
        }

        WildCardNetworking.broadcast(server);
    }

    private static void checkTaskAdvancement(ServerPlayer player, WildcardState state, AdvancementHolder holder) {
        if (state.isCompleted()) {
            return;
        }
        GlobalTask task = state.task();
        String expected = task.advancementId();
        if (expected != null && expected.equals(holder.id().toString())) {
            completeTask(player.level().getServer(), state);
            return;
        }
        if (task == GlobalTask.ACHIEVEMENTS) {
            checkAchievementTask(player, state);
        }
    }

    private static void checkAchievementTask(ServerPlayer player, WildcardState state) {
        MinecraftServer server = player.level().getServer();
        if (server == null || state.isCompleted()) {
            return;
        }
        int done = 0;
        for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
            if (holder.id().getPath().startsWith("recipes/")) {
                continue;
            }
            if (player.getAdvancements().getOrStartProgress(holder).isDone()) {
                done++;
            }
        }
        if (done >= 100) {
            completeTask(server, state);
        }
    }

    public static void completeTask(MinecraftServer server, WildcardState state) {
        if (server == null || state.isCompleted()) {
            return;
        }
        // E29 — Agent 47: the task cannot finish while marked targets live.
        if (state.hasCard("E29") && state.agentTargetCount() > 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                message(player, Component.literal("АГЕНТ 47: осталось устранить целей: " + state.agentTargetCount())
                        .withStyle(ChatFormatting.DARK_RED));
            }
            return;
        }
        state.setCompleted(true);
        Component message = Component.literal("ГЛОБАЛЬНОЕ ЗАДАНИЕ ВЫПОЛНЕНО: " + state.task().displayName())
                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(message);
        }
        WildCardNetworking.broadcast(server);
    }

    public static void onEntityDeath(LivingEntity entity, DamageSource source) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return;
        }
        WildcardState state = WildcardState.get(server);
        PROVOKED.remove(entity.getUUID());
        state.clearAgentTarget(entity.getStringUUID());

        // E32 — bats drop valuables (2% chance of catching the coronavirus).
        if (state.hasCard("E32") && entity instanceof Bat) {
            RandomSource random = level.getRandom();
            ItemStack loot = random.nextInt(100) < 2
                    ? new ItemStack(Items.ROTTEN_FLESH, 1)
                    : new ItemStack(GOOD_DONATIONS[random.nextInt(GOOD_DONATIONS.length)], 1);
            entity.spawnAtLocation(level, loot);
        }
        // R35 — PRANK: creepers drop random peaceful mob loot instead of gunpowder.
        if (state.hasCard("R35") && entity instanceof Creeper) {
            RandomSource random = level.getRandom();
            ItemStack loot = new ItemStack(PRANK_LOOT[random.nextInt(PRANK_LOOT.length)], 1 + random.nextInt(2));
            entity.spawnAtLocation(level, loot);
        }

        if (state.task() != GlobalTask.POWERED_GUARDIAN || state.isCompleted()) {
            return;
        }
        if (entity.entityTags().contains(GUARDIAN_TAG)) {
            completeTask(server, state);
            return;
        }
        // Killing a regular Elder Guardian wakes the powered boss at the monument.
        if (!state.isGuardianSpawned() && entity instanceof ElderGuardian) {
            summonPoweredGuardian(level, entity.blockPosition().above(2), state);
        }
    }

    // ---------------------------------------------------------------------
    // Server tick
    // ---------------------------------------------------------------------

    public static void onServerTick(MinecraftServer server) {
        WildcardState state = WildcardState.get(server);
        if (!state.isInitialized()) {
            return;
        }

        long ticks = state.effectTicks();
        state.setEffectTicks(ticks + 1);

        if (!state.isCompleted() && state.task() == GlobalTask.ACHIEVEMENTS && ticks % 20 == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                checkAchievementTask(player, state);
                if (state.isCompleted()) {
                    break;
                }
            }
        }

        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        explosionBoost = false;
        for (ServerPlayer player : players) {
            if (state.hasCard("E2")) {
                explosionBoost = true;
                break;
            }
        }
        for (ServerPlayer player : players) {
            applyPlayerTick(player, state);
        }
    }

    public static void onPlayerJoin(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        WildcardState state = WildcardState.get(server);
        if (!state.isInitialized()) {
            initializeWorld(server, state);
        }
        WildCardNetworking.sendState(player, server);

        if (state.isCompleted()) {
            message(player, Component.literal("Глобальное задание уже выполнено: " + state.task().displayName())
                    .withStyle(ChatFormatting.GREEN));
        } else {
            message(player, Component.literal("Глобальное задание: " + state.task().displayName())
                    .withStyle(ChatFormatting.YELLOW));
            if (state.task() == GlobalTask.POWERED_GUARDIAN && !state.isGuardianSpawned()) {
                message(player, Component.literal("Убейте Древнего стража в океанском монументе — он вернётся в усиленной форме.")
                        .withStyle(ChatFormatting.DARK_AQUA));
            }
        }
        StringBuilder cards = new StringBuilder();
        for (String id : state.activeCards()) {
            Card card = Cards.byId(id);
            if (card != null) {
                if (!cards.isEmpty()) {
                    cards.append(", ");
                }
                cards.append('[').append(card.id()).append("] ").append(card.name());
            }
        }
        if (!cards.isEmpty()) {
            message(player, Component.literal("Активные карты: " + cards).withStyle(ChatFormatting.GRAY));
        }
        message(player, Component.literal("Нажмите I, чтобы открыть меню карт.").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        PLAYER_TRACKS.remove(player.getUUID());
    }

    private static void applyPlayerTick(ServerPlayer player, WildcardState state) {
        PlayerTrack track = PLAYER_TRACKS.computeIfAbsent(player.getUUID(), uuid -> new PlayerTrack(player.getFoodData().getFoodLevel()));
        track.ticks++;
        applyAttributes(player, state);
        applyMountSpeed(player, state);

        ServerLevel level = player.level();
        RandomSource random = level.getRandom();

        // S13 — light aura (night vision approximation).
        if (state.hasCard("S13")) {
            effect(player, MobEffects.NIGHT_VISION, 80, 0);
        }

        // R1 — drowning twice as fast.
        if (state.hasCard("R1") && player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)) {
            player.setAirSupply(Math.max(-20, player.getAirSupply() - 1));
        }

        // R3 — claustrophobia.
        if (state.hasCard("R3") && !level.canSeeSky(player.blockPosition())) {
            effect(player, MobEffects.MINING_FATIGUE, 40, 0);
        }

        // R8 — eternal engine.
        if (state.hasCard("R8")) {
            if (player.isSprinting()) {
                track.idleTicks = 0;
                effect(player, MobEffects.HASTE, 40, 1);
            } else {
                track.idleTicks++;
                if (track.idleTicks > 60) {
                    effect(player, MobEffects.MINING_FATIGUE, 40, 1);
                }
            }
        }

        // R7 — higher jump.
        if (state.hasCard("R7")) {
            effect(player, MobEffects.JUMP_BOOST, 40, 0);
        }

        // R30 — heal in water.
        if (state.hasCard("R30") && player.isInWater()) {
            effect(player, MobEffects.REGENERATION, 40, 0);
        }

        // R31 — grass gives strength.
        if (state.hasCard("R31") && level.getBlockState(player.blockPosition().below()).is(Blocks.GRASS_BLOCK)) {
            effect(player, MobEffects.STRENGTH, 40, 0);
        }

        // L12 — TikToker.
        if (state.hasCard("L12")) {
            effect(player, MobEffects.SPEED, 40, 2);
            effect(player, MobEffects.HASTE, 40, 4);
            long chunkKey = player.chunkPosition().pack();
            if (track.chunkKey != chunkKey) {
                track.chunkKey = chunkKey;
                track.chunkTicks = 0;
            } else {
                track.chunkTicks++;
                if (track.chunkTicks > 100) {
                    effect(player, MobEffects.NAUSEA, 80, 19);
                }
            }
        }

        // L6 — keep sprinting while moving.
        if (state.hasCard("L6") && !player.isShiftKeyDown()
                && player.getDeltaMovement().horizontalDistanceSqr() > 0.0015) {
            player.setSprinting(true);
        }

        // E8 — vampire burns in daylight.
        if (state.hasCard("E8") && level.isBrightOutside() && level.canSeeSky(player.blockPosition())
                && track.ticks % 20 == 0) {
            player.igniteForSeconds(3.0F);
        }

        // A4 — cremation: no hunger, food heals directly, fire trail behind.
        if (state.hasCard("A4")) {
            player.getFoodData().setFoodLevel(20);
            if (track.ticks % 10 == 0 && !player.isInWater()) {
                Vec3 look = player.getLookAngle();
                BlockPos firePos = player.blockPosition().offset((int) -look.x * 2, 0, (int) -look.z * 2);
                if (level.getBlockState(firePos).isAir() && level.getBlockState(firePos.below()).isSolidRender()) {
                    level.setBlockAndUpdate(firePos, Blocks.FIRE.defaultBlockState());
                }
            }
        }

        // Food detection: eating.
        int food = player.getFoodData().getFoodLevel();
        int foodGain = food - track.lastFood;
        if (foodGain > 0) {
            if (state.hasCard("S14")) {
                player.getFoodData().setFoodLevel(Math.max(0, food - 1));
                effect(player, MobEffects.SPEED, 100, 0);
                foodGain = Math.max(0, foodGain - 1);
                track.lastFood = Math.max(0, food - 1);
            } else {
                track.lastFood = food;
            }
            if (state.hasCard("E16")) {
                effect(player, MobEffects.HUNGER, 200, 0);
                effect(player, MobEffects.NAUSEA, 100, 0);
            }
            if (state.hasCard("A4")) {
                player.heal(Math.max(1.0F, foodGain * 2.0F));
            }
        } else {
            track.lastFood = food;
        }

        // R5 — goats appear everywhere.
        if (state.hasCard("R5") && track.ticks % 600 == 0) {
            BlockPos pos = player.blockPosition().offset(random.nextInt(17) - 8, 1, random.nextInt(17) - 8);
            EntityTypes.GOAT.spawn(level, pos, EntitySpawnReason.EVENT);
        }

        // R18 — copper golem defenders.
        if (state.hasCard("R18") && track.ticks % 400 == 0) {
            long near = level.getEntitiesOfClass(CopperGolem.class, player.getBoundingBox().inflate(16)).size();
            if (near < 3) {
                BlockPos pos = player.blockPosition().offset(random.nextInt(9) - 4, 1, random.nextInt(9) - 4);
                EntityTypes.COPPER_GOLEM.spawn(level, pos, EntitySpawnReason.EVENT);
            }
        }

        // L4 — must stay in water.
        if (state.hasCard("L4") && !player.isInWater() && track.ticks % 40 == 0) {
            player.hurtServer(level, player.damageSources().drown(), 1.0F);
        }

        // L13 — one random inventory stack disappears per minute.
        if (state.hasCard("L13") && track.ticks % 1200 == 0) {
            loseRandomItem(player);
        }

        // A1 — vibecoder teleports and breaks blocks under the player.
        if (state.hasCard("A1")) {
            if (track.ticks % 300 == 0) {
                player.teleportTo(
                        player.getX() + random.nextInt(11) - 5,
                        player.getY() + random.nextInt(9) - 3,
                        player.getZ() + random.nextInt(11) - 5
                );
            }
            if (track.ticks % 200 == 0) {
                BlockPos below = player.blockPosition().below();
                BlockState belowState = level.getBlockState(below);
                if (!belowState.isAir() && belowState.getBlock() != Blocks.BEDROCK) {
                    level.removeBlock(below, false);
                }
            }
        }

        // A3 — mob rain.
        if (state.hasCard("A3") && (level.isRaining() || level.isThundering()) && track.ticks % 120 == 0) {
            EntityType<? extends Mob> type = RAIN_MOBS.get(random.nextInt(RAIN_MOBS.size()));
            type.spawn(level, player.blockPosition().above(12), EntitySpawnReason.EVENT);
        }

        // R4 / R29 — peaceful mobs are repelled from or attracted to the player.
        if (state.hasCard("R4") || state.hasCard("R29")) {
            boolean flee = state.hasCard("R4");
            List<Animal> animals = level.getEntitiesOfClass(Animal.class, player.getBoundingBox().inflate(10), Animal::isAlive);
            for (Animal animal : animals) {
                Vec3 away = animal.position().subtract(player.position());
                if (away.horizontalDistanceSqr() < 0.01) {
                    away = new Vec3(1.0, 0.0, 0.0);
                }
                Vec3 direction = away.normalize().scale(flee ? 0.16 : -0.12);
                animal.push(direction.x, 0.02, direction.z);
            }
        }

        applyExtraTickEffects(player, state, level, random, track);
    }

    // ---------------------------------------------------------------------
    // Extra modifier-card effects (second batch)
    // ---------------------------------------------------------------------

    private static final java.util.Set<UUID> PROVOKED = new java.util.HashSet<>();

    private static final Item[] ORE_RAIN = {
            Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND,
            Items.EMERALD, Items.REDSTONE, Items.LAPIS_LAZULI, Items.COPPER_INGOT
    };

    private static final Item[] GOOD_DONATIONS = {
            Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.NETHERITE_INGOT, Items.GOLDEN_APPLE
    };

    private static final Item[] BAD_DONATIONS = {
            Items.ROTTEN_FLESH, Items.DIRT, Items.STICK, Items.COBBLESTONE, Items.GRAVEL
    };

    private static final BlockState[] NEW_BLOCK_POOL = {
            Blocks.STONE.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState(),
            Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState(),
            Blocks.OAK_PLANKS.defaultBlockState(), Blocks.SAND.defaultBlockState()
    };

    /** Items the L2 "hat" can spawn (a taste of the creative-inventory chaos). */
    private static final Item[] HAT_ITEMS = {
            Items.DIAMOND, Items.EMERALD, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
            Items.GOLD_INGOT, Items.IRON_INGOT, Items.NETHERITE_SCRAP, Items.ELYTRA,
            Items.TNT, Items.CAKE, Items.ENDER_PEARL, Items.WRITABLE_BOOK
    };

    /** Random peaceful-mob loot that R35 creepers drop instead of gunpowder. */
    private static final Item[] PRANK_LOOT = {
            Items.LEATHER, Items.FEATHER, Items.PORKCHOP, Items.BEEF, Items.CHICKEN_SPAWN_EGG,
            Items.MUTTON, Items.EGG, Items.MILK_BUCKET, Items.HONEYCOMB
    };

    private static void applyExtraTickEffects(ServerPlayer player, WildcardState state,
                                              ServerLevel level, RandomSource random, PlayerTrack track) {
        // R23 — energizer: sprint at any hunger level.
        if (state.hasCard("R23") && !player.isShiftKeyDown()
                && player.getDeltaMovement().horizontalDistanceSqr() > 0.0015) {
            player.setSprinting(true);
        }

        // R32 — piglins spawn riding hoglins.
        if (state.hasCard("R32") && track.ticks % 600 == 0) {
            BlockPos pos = player.blockPosition().offset(random.nextInt(25) - 12, 0, random.nextInt(25) - 12);
            Hoglin hoglin = EntityTypes.HOGLIN.spawn(level, pos, EntitySpawnReason.EVENT);
            if (hoglin != null) {
                Piglin piglin = EntityTypes.PIGLIN.spawn(level, pos, EntitySpawnReason.EVENT);
                if (piglin != null) {
                    piglin.startRiding(hoglin);
                }
            }
        }

        // R34 — amputation: the off hand cannot hold anything.
        if (state.hasCard("R34")) {
            ItemStack off = player.getItemBySlot(EquipmentSlot.OFFHAND);
            if (!off.isEmpty()) {
                player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                giveOrDrop(player, off);
                player.containerMenu.broadcastChanges();
            }
        }

        // E4 — manhunt: invisible while sneaking.
        if (state.hasCard("E4") && player.isShiftKeyDown()) {
            effect(player, MobEffects.INVISIBILITY, 20, 0);
        }

        // E6 — P2P arbitration: diamonds and emeralds fluctuate every minute.
        if (state.hasCard("E6") && track.ticks % 1200 == 0) {
            fluctuateValuables(player);
        }

        // E7 — every golem becomes hostile.
        if (state.hasCard("E7")) {
            for (IronGolem golem : level.getEntitiesOfClass(IronGolem.class, player.getBoundingBox().inflate(24))) {
                golem.setTarget(player);
            }
            for (CopperGolem golem : level.getEntitiesOfClass(CopperGolem.class, player.getBoundingBox().inflate(24))) {
                golem.setTarget(player);
            }
        }

        // E9 — ore rain while looking at the sky.
        if (state.hasCard("E9") && track.ticks % 100 == 0 && player.getXRot() < -55.0F) {
            Item ore = ORE_RAIN[random.nextInt(ORE_RAIN.length)];
            ItemStack stack = new ItemStack(ore, 1 + random.nextInt(8));
            BlockPos pos = player.blockPosition().above(10).offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, stack));
        }

        // E11 — boss painting: books until signed, with debuffs.
        if (state.hasCard("E11")) {
            if (track.ticks % 6000 == 0) {
                for (int i = 0; i < 10; i++) {
                    player.addItem(new ItemStack(Items.WRITABLE_BOOK));
                }
                message(player, Component.literal("БОСС, РОСПИСЬ: подпишите книги!").withStyle(ChatFormatting.RED));
            }
            if (hasUnsignedBook(player)) {
                effect(player, MobEffects.WEAKNESS, 40, 0);
                effect(player, MobEffects.NAUSEA, 40, 0);
                effect(player, MobEffects.POISON, 40, 0);
                effect(player, MobEffects.HUNGER, 40, 0);
            }
        }

        // E12 — Midas' hand.
        if (state.hasCard("E12") && track.ticks % 20 == 0) {
            applyMidas(player);
        }

        // E13 — pillagers consider you one of their own.
        if (state.hasCard("E13")) {
            for (Pillager pillager : level.getEntitiesOfClass(Pillager.class, player.getBoundingBox().inflate(32))) {
                if (pillager.getTarget() == player) {
                    pillager.setTarget(null);
                }
            }
        }

        // E15 / E21 — pacify mobs that have not been provoked.
        if (state.hasCard("E15") || state.hasCard("E21")) {
            for (Monster monster : level.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(32))) {
                if (monster.getTarget() == player
                        && (state.hasCard("E21") || !PROVOKED.contains(monster.getUUID()))) {
                    monster.setTarget(null);
                }
            }
        }

        // E22 — every baby mob becomes your pet.
        if (state.hasCard("E22")) {
            for (Animal animal : level.getEntitiesOfClass(Animal.class, player.getBoundingBox().inflate(24))) {
                if (animal.isBaby()) {
                    Vec3 dir = player.position().subtract(animal.position());
                    if (dir.lengthSqr() > 4.0) {
                        dir = dir.normalize().scale(0.12);
                        animal.push(dir.x, 0.02, dir.z);
                    }
                }
            }
        }

        // E23 — manipulator: a pumpkin makes mobs ignore you.
        if (state.hasCard("E23") && player.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN)) {
            for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24))) {
                if (mob.getTarget() == player) {
                    mob.setTarget(null);
                }
            }
        }

        // E27 — Russia: it keeps snowing.
        if (state.hasCard("E27") && track.ticks % 200 == 0) {
            WeatherData weather = level.getWeatherData();
            weather.setRaining(true);
            weather.setRainTime(6000);
            weather.setThundering(false);
        }

        // E29 — Agent 47: mark everyone who enters the 15 block radius.
        if (state.hasCard("E29") && track.ticks % 20 == 0) {
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(15), e -> e != player && e.isAlive())) {
                state.markAgentTarget(entity.getStringUUID());
            }
        }

        // E31 — moneyphobia: precious ores fall out of your hands.
        if (state.hasCard("E31") && track.ticks % 100 == 0) {
            dropValuables(player, level);
        }

        // E34 — Afghan: use a poppy every five minutes.
        if (state.hasCard("E34") && track.ticks % 6000 == 0) {
            track.poppyUsed = false;
            message(player, Component.literal("АФГАН: используйте мак в руке!").withStyle(ChatFormatting.RED));
        }
        if (state.hasCard("E34") && !track.poppyUsed && track.ticks % 6000 == 1200) {
            effect(player, MobEffects.NAUSEA, 200, 1);
            effect(player, MobEffects.WITHER, 200, 1);
        }

        // L1 — creative powers for 5 seconds every 3 minutes.
        if (state.hasCard("L1") && !player.isCreative() && !player.isSpectator()) {
            if (track.creativeActive > 0) {
                track.creativeActive--;
                player.getAbilities().instabuild = true;
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
            } else if (track.creativeCooldown <= 0) {
                track.creativeActive = 100;
                track.creativeCooldown = 3600;
            } else {
                track.creativeCooldown--;
                if (player.getAbilities().instabuild) {
                    player.getAbilities().instabuild = false;
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    player.onUpdateAbilities();
                }
            }
        }

        // L5 — "where am I?": a random dimension every five minutes.
        if (state.hasCard("L5") && track.ticks % 6000 == 0) {
            teleportRandomDimension(player, level.getServer());
        }

        // L7 — stream donations every 30 seconds.
        if (state.hasCard("L7") && track.ticks % 600 == 0) {
            if (track.lastDonationPos == null) {
                track.lastDonationPos = player.position();
            } else {
                double moved = player.position().distanceTo(track.lastDonationPos);
                track.lastDonationPos = player.position();
                donate(player, random, moved > 24.0);
            }
        }

        // A2 — every new chunk is a new block.
        if (state.hasCard("A2")) {
            long key = player.chunkPosition().pack();
            if (key != track.lastChunk2) {
                track.lastChunk2 = key;
                BlockPos feet = player.blockPosition();
                if (level.getBlockState(feet).isAir()) {
                    level.setBlockAndUpdate(feet, NEW_BLOCK_POOL[random.nextInt(NEW_BLOCK_POOL.length)]);
                }
            }
        }

        // A6 — New York: mob towers.
        if (state.hasCard("A6") && track.ticks % 500 == 0) {
            BlockPos pos = player.blockPosition().offset(random.nextInt(17) - 8, 1, random.nextInt(17) - 8);
            Mob base = null;
            int height = 2 + random.nextInt(4);
            for (int i = 0; i < height; i++) {
                EntityType<? extends Mob> type = RAIN_MOBS.get(random.nextInt(RAIN_MOBS.size()));
                Mob mob = type.spawn(level, pos.above(i), EntitySpawnReason.EVENT);
                if (mob == null) {
                    break;
                }
                if (base != null) {
                    mob.startRiding(base);
                }
                base = mob;
            }
        }

        // L8 — blue screen: once a minute nearby mobs turn into random mobs.
        if (state.hasCard("L8") && track.ticks % 1200 == 120) {
            int swapped = 0;
            for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32))) {
                if (swapped >= 12) {
                    break;
                }
                if (isBoss(mob)) {
                    continue;
                }
                EntityType<? extends Mob> type = RAIN_MOBS.get(random.nextInt(RAIN_MOBS.size()));
                BlockPos pos = mob.blockPosition();
                mob.discard();
                if (type.spawn(level, pos, EntitySpawnReason.EVENT) != null) {
                    swapped++;
                }
            }
        }

        // E19 — 1st of September: every new day begins with a pillager raid.
        if (state.hasCard("E19")) {
            long day = level.getOverworldClockTime() / 24000L;
            if (day != track.lastRaidDay) {
                track.lastRaidDay = day;
                for (int i = 0; i < 5; i++) {
                    BlockPos pos = player.blockPosition().offset(random.nextInt(31) - 15, 0, random.nextInt(31) - 15);
                    Mob raider;
                    if (i % 3 == 0) {
                        raider = EntityTypes.VINDICATOR.spawn(level, pos, EntitySpawnReason.EVENT);
                    } else {
                        raider = EntityTypes.PILLAGER.spawn(level, pos, EntitySpawnReason.EVENT);
                    }
                    if (raider != null) {
                        raider.setTarget(player);
                    }
                }
                message(player, Component.literal("1 СЕНТЯБРЯ: начинается рейд пилладжеров!")
                        .withStyle(ChatFormatting.RED));
            }
        }

        applyLateTickEffects(player, state, level, random, track);
    }

    private static void applyLateTickEffects(ServerPlayer player, WildcardState state,
                                             ServerLevel level, RandomSource random, PlayerTrack track) {
        // S2 — golden rain FM is driven entirely client-side by WildcardMusic, so
        // the chart tracks loop back-to-back instead of overlapping.

        // R19 — Jesus: walk on water unless crouching.
        if (state.hasCard("R19") && !player.isShiftKeyDown() && !player.isPassenger()) {
            BlockPos feet = player.blockPosition();
            boolean waterBelow = level.getBlockState(feet.below()).getFluidState().getType().is(FluidTags.WATER)
                    && !level.getBlockState(feet).getFluidState().getType().is(FluidTags.WATER);
            if (waterBelow) {
                Vec3 motion = player.getDeltaMovement();
                if (motion.y < 0.0) {
                    player.setDeltaMovement(motion.x, 0.0, motion.z);
                }
                player.setOnGround(true);
                player.resetFallDistance();
            }
        }

        // E20 — diabetic: eat sugar, melon, beetroot, cake or borscht every 2 minutes.
        if (state.hasCard("E20")) {
            if (track.ticks % 2400 == 0) {
                track.sugarUsed = false;
                message(player, Component.literal("ДИАБЕТИК: съешьте сладкое в ближайшие 2 минуты!")
                        .withStyle(ChatFormatting.RED));
            } else if (!track.sugarUsed && track.ticks % 2400 == 1200) {
                effect(player, MobEffects.WEAKNESS, 200, 1);
                effect(player, MobEffects.HUNGER, 400, 2);
                effect(player, MobEffects.SLOWNESS, 200, 0);
            }
        }

        // L2 — hat: a floating block rains random items.
        if (state.hasCard("L2")) {
            if (track.hatPos == null) {
                track.hatPos = player.blockPosition().above(4);
                level.setBlockAndUpdate(track.hatPos, Blocks.CARVED_PUMPKIN.defaultBlockState());
            }
            if (track.ticks % (300 + random.nextInt(300)) == 0) {
                ItemStack gift = new ItemStack(HAT_ITEMS[random.nextInt(HAT_ITEMS.length)], 1);
                level.addFreshEntity(new ItemEntity(level, track.hatPos.getX() + 0.5, track.hatPos.getY(),
                        track.hatPos.getZ() + 0.5, gift));
            }
        }

        // L3 — shop: one persistent merchant appears in the world.
        if (state.hasCard("L3") && !state.isShopSpawned()) {
            Villager merchant = EntityTypes.VILLAGER.spawn(level,
                    player.blockPosition().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4),
                    EntitySpawnReason.EVENT);
            if (merchant != null) {
                merchant.setPersistenceRequired();
                state.setShopSpawned(true);
                message(player, Component.literal("МАГАЗИНЧИК: рядом открылся магазин!").withStyle(ChatFormatting.GOLD));
            }
        }
    }

    private static void fluctuateValuables(ServerPlayer player) {
        RandomSource random = player.getRandom();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !(stack.is(Items.DIAMOND) || stack.is(Items.EMERALD))) {
                continue;
            }
            int newCount = Math.round(stack.getCount() * (random.nextInt(201) / 100.0F));
            if (newCount <= 0) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            } else {
                stack.setCount(Math.min(newCount, 64));
            }
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }

    private static boolean hasUnsignedBook(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(Items.WRITABLE_BOOK)) {
                return true;
            }
        }
        return false;
    }

    private static void applyMidas(ServerPlayer player) {
        boolean changed = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            Item replacement = MIDAS_MAP.get(stack.getItem());
            if (replacement != null) {
                ItemStack gold = new ItemStack(replacement, stack.getCount());
                player.getInventory().setItem(i, gold);
                changed = true;
            }
        }
        if (changed) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        }
    }

    private static void dropValuables(ServerPlayer player, ServerLevel level) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !isValuable(stack)) {
                continue;
            }
            player.getInventory().setItem(i, ItemStack.EMPTY);
            ItemEntity drop = new ItemEntity(level, player.getX(), player.getY() + 1.2, player.getZ(), stack.copy());
            drop.setPickUpDelay(40);
            level.addFreshEntity(drop);
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }

    private static boolean isDiabeticFood(ItemStack stack) {
        return stack.is(Items.SUGAR) || stack.is(Items.MELON_SLICE) || stack.is(Items.GLISTERING_MELON_SLICE)
                || stack.is(Items.BEETROOT) || stack.is(Items.BEETROOT_SOUP) || stack.is(Items.CAKE)
                || stack.is(Items.COOKIE);
    }

    private static boolean isValuable(ItemStack stack) {
        return stack.is(Items.DIAMOND) || stack.is(Items.EMERALD) || stack.is(Items.GOLD_INGOT)
                || stack.is(Items.RAW_GOLD) || stack.is(Items.GOLD_ORE) || stack.is(Items.DEEPSLATE_GOLD_ORE)
                || stack.is(Items.NETHERITE_INGOT) || stack.is(Items.NETHERITE_SCRAP)
                || stack.is(Items.DIAMOND_ORE) || stack.is(Items.DEEPSLATE_DIAMOND_ORE);
    }

    private static void donate(ServerPlayer player, RandomSource random, boolean active) {
        Item[] pool = active ? GOOD_DONATIONS : BAD_DONATIONS;
        Item item = pool[random.nextInt(pool.length)];
        int amount = 1 + random.nextInt(active ? 3 : 4);
        ItemStack stack = new ItemStack(item, amount);
        giveOrDrop(player, stack);
        message(player, Component.literal("Донат: " + stack.getHoverName().getString())
                .withStyle(active ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
    }

    private static void teleportRandomDimension(ServerPlayer player, MinecraftServer server) {
        if (server == null) {
            return;
        }
        net.minecraft.resources.ResourceKey<Level>[] keys = new net.minecraft.resources.ResourceKey[]{
                Level.OVERWORLD, Level.NETHER, Level.END
        };
        net.minecraft.resources.ResourceKey<Level> key = keys[player.getRandom().nextInt(keys.length)];
        ServerLevel target = server.getLevel(key);
        if (target == null) {
            return;
        }
        double y = key == Level.NETHER ? 70.0 : key == Level.END ? 90.0 : 120.0;
        player.teleportTo(target, player.getX(), y, player.getZ(), java.util.Set.of(),
                player.getYRot(), player.getXRot(), true);
        message(player, Component.literal("ГДЕ Я? Вас занесло в другое измерение.").withStyle(ChatFormatting.DARK_PURPLE));
    }

    private static void applyAttributes(ServerPlayer player, WildcardState state) {
        removeModifier(player, Attributes.SCALE, R24_SCALE);
        removeModifier(player, Attributes.SCALE, R25_SCALE);
        removeModifier(player, Attributes.MOVEMENT_SPEED, R26_SPEED);
        removeModifier(player, Attributes.MAX_HEALTH, R26_HEALTH);
        removeModifier(player, Attributes.ATTACK_DAMAGE, R27_DAMAGE);

        if (state.hasCard("R24")) {
            addModifier(player, Attributes.SCALE, R24_SCALE, 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        if (state.hasCard("R25")) {
            addModifier(player, Attributes.SCALE, R25_SCALE, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        if (state.hasCard("R26")) {
            addModifier(player, Attributes.MOVEMENT_SPEED, R26_SPEED, -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
            addModifier(player, Attributes.MAX_HEALTH, R26_HEALTH, 6.0, AttributeModifier.Operation.ADD_VALUE);
        }
        if (state.hasCard("R27")) {
            addModifier(player, Attributes.ATTACK_DAMAGE, R27_DAMAGE, -2.0, AttributeModifier.Operation.ADD_VALUE);
        }
    }

    /** R17 / R21 — the horse/camel/pig the player is riding becomes much faster. */
    private static void applyMountSpeed(ServerPlayer player, WildcardState state) {
        if (!(player.getVehicle() instanceof LivingEntity mount)) {
            return;
        }
        if (state.hasCard("R17") && (mount instanceof AbstractHorse || mount instanceof Camel)) {
            addEntityModifier(mount, Attributes.MOVEMENT_SPEED, R17_SPEED, 1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        } else {
            removeEntityModifier(mount, Attributes.MOVEMENT_SPEED, R17_SPEED);
        }
        if (state.hasCard("R21") && mount instanceof Pig) {
            addEntityModifier(mount, Attributes.MOVEMENT_SPEED, R21_SPEED, 3.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        } else {
            removeEntityModifier(mount, Attributes.MOVEMENT_SPEED, R21_SPEED);
        }
    }

    private static void addEntityModifier(LivingEntity entity,
                                          net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                          Identifier id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static void removeEntityModifier(LivingEntity entity,
                                             net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                             Identifier id) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private static void addModifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                    Identifier id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
        }
    }

    private static void removeModifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                       Identifier id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private static void effect(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect,
                               int duration, int amplifier) {
        entity.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, true));
    }

    private static void loseRandomItem(ServerPlayer player) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (!player.getInventory().getItem(i).isEmpty()) {
                slots.add(i);
            }
        }
        if (slots.isEmpty()) {
            return;
        }
        int slot = slots.get(player.getRandom().nextInt(slots.size()));
        ItemStack lost = player.getInventory().getItem(slot);
        player.getInventory().setItem(slot, ItemStack.EMPTY);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        message(player, Component.literal("Деменция забрала: " + lost.getHoverName().getString())
                .withStyle(ChatFormatting.DARK_RED));
    }

    private static void summonPoweredGuardian(ServerLevel level, BlockPos pos, WildcardState state) {
        ElderGuardian guardian = EntityTypes.ELDER_GUARDIAN.spawn(level, pos, EntitySpawnReason.EVENT);
        if (guardian == null) {
            return;
        }
        guardian.setCustomName(Component.literal("Прокаченный древний страж"));
        guardian.setCustomNameVisible(true);
        guardian.setPersistenceRequired();
        guardian.addTag(GUARDIAN_TAG);
        AttributeInstance health = guardian.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(200.0);
            guardian.setHealth(200.0F);
        }
        AttributeInstance damage = guardian.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.setBaseValue(12.0);
        }
        guardian.addEffect(new MobEffectInstance(MobEffects.GLOWING, -1, 0, false, false, true));
        state.setGuardianSpawned(true);

        MinecraftServer server = level.getServer();
        if (server != null) {
            Component message = Component.literal("Прокаченный древний страж пробудился!")
                    .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                player.sendSystemMessage(message);
            }
        }
        WildCardNetworking.broadcast(server);
    }

    // ---------------------------------------------------------------------
    // Damage / interaction hooks
    // ---------------------------------------------------------------------

    public static float modifyIncomingDamage(LivingEntity victim, DamageSource source, float damage) {
        if (!(victim.level() instanceof ServerLevel level) || level.getServer() == null) {
            return damage;
        }
        WildcardState state = WildcardState.get(level.getServer());
        if (!state.isInitialized()) {
            return damage;
        }

        if (victim instanceof ServerPlayer player) {
            if (state.hasCard("E17")) {
                return Math.min(damage, 1.0F);
            }
            if (state.hasCard("R7") && source.is(DamageTypes.FALL)) {
                return damage * 2.0F;
            }
            if (state.hasCard("A4") && (source.is(DamageTypes.IN_FIRE)
                    || source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.LAVA))) {
                return damage * 2.0F;
            }
            if (state.hasCard("L10")) {
                return Math.max(damage, player.getMaxHealth() * 0.75F);
            }
        }

        if (source.getEntity() instanceof ServerPlayer attacker && attacker != victim && state.hasCard("L10")) {
            return damage * 10.0F;
        }
        return damage;
    }

    public static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        WildcardState state = WildcardState.get(serverPlayer.level().getServer());
        if (!state.isInitialized()) {
            return InteractionResult.PASS;
        }

        BlockState clicked = level.getBlockState(hit.getBlockPos());
        if (state.hasCard("E18") && (clicked.is(Blocks.FURNACE) || clicked.is(Blocks.SMOKER)
                || clicked.is(Blocks.BLAST_FURNACE) || clicked.is(Blocks.BREWING_STAND))) {
            BlockPos pos = hit.getBlockPos();
            level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    2.0F, Level.ExplosionInteraction.BLOCK);
            return InteractionResult.SUCCESS;
        }

        // E5 — chests must be broken open, burning 30% of the loot.
        if (state.hasCard("E5") && (clicked.is(Blocks.CHEST) || clicked.is(Blocks.TRAPPED_CHEST)
                || clicked.is(Blocks.BARREL))) {
            breakChest(serverPlayer.level(), hit.getBlockPos());
            return InteractionResult.SUCCESS;
        }

        // L11 — Wildcard Premium: using a workstation or bed costs one emerald.
        if (state.hasCard("L11") && (clicked.is(Blocks.CRAFTING_TABLE) || clicked.is(Blocks.FURNACE)
                || clicked.is(net.minecraft.tags.BlockTags.BEDS))) {
            if (!consumeEmerald(serverPlayer)) {
                message(serverPlayer, Component.literal("WILDCARD PREMIUM: нужен изумруд для абонплаты.")
                        .withStyle(ChatFormatting.RED));
                return InteractionResult.SUCCESS;
            }
        }

        if (state.hasCard("R20") && player.getMainHandItem().isEmpty()) {
            if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, hit.getBlockPos())) {
                level.levelEvent(1505, hit.getBlockPos(), 15);
                return InteractionResult.SUCCESS;
            }
            if (BoneMealItem.growWaterPlant(new ItemStack(Items.BONE_MEAL), level, hit.getBlockPos(), hit.getDirection())) {
                level.levelEvent(1505, hit.getBlockPos(), 15);
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    private static void message(ServerPlayer player, Component component) {
        player.sendSystemMessage(component);
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.addItem(stack)) {
            ItemEntity drop = new ItemEntity(player.level(), player.getX(), player.getY() + 1.0, player.getZ(), stack);
            drop.setPickUpDelay(40);
            player.level().addFreshEntity(drop);
        }
    }

    // ---------------------------------------------------------------------
    // Fabric event hooks
    // ---------------------------------------------------------------------

    public static void onBlockBreak(Level level, Player player, BlockPos pos, BlockState state,
                                    net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        WildcardState ws = WildcardState.get(serverLevel.getServer());
        if (ws == null || !ws.isInitialized()) {
            return;
        }
        // S15 — two extra planks for every log.
        if (ws.hasCard("S15") && state.is(net.minecraft.tags.BlockTags.LOGS)) {
            giveOrDrop(serverPlayer, new ItemStack(planksFor(state.getBlock()), 2));
        }
        // L9 — jackpot: ores drop as their block.
        if (ws.hasCard("L9") && isOre(state.getBlock())) {
            ItemStack blockItem = new ItemStack(state.getBlock().asItem());
            if (!blockItem.isEmpty() && !blockItem.is(Items.AIR)) {
                giveOrDrop(serverPlayer, blockItem);
            }
        }
    }

    private static Item planksFor(net.minecraft.world.level.block.Block block) {
        Identifier id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
        if (id != null) {
            String path = id.getPath().replace("stripped_", "");
            if (path.endsWith("_wood")) {
                path = path.substring(0, path.length() - 5) + "_log";
            }
            if (path.endsWith("_log")) {
                String wood = path.substring(0, path.length() - 4);
                Item planks = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(
                        Identifier.fromNamespaceAndPath("minecraft", wood + "_planks")).orElse(Items.AIR);
                if (planks != Items.AIR) {
                    return planks;
                }
            }
        }
        return Items.OAK_PLANKS;
    }

    private static boolean isOre(net.minecraft.world.level.block.Block block) {
        Identifier id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block);
        return id != null && id.getPath().contains("_ore");
    }

    public static InteractionResult onUseItem(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return null;
        }
        WildcardState ws = WildcardState.get(serverLevel.getServer());
        if (ws == null || !ws.isInitialized()) {
            return null;
        }
        ItemStack stack = player.getItemInHand(hand);

        // E14 — Andrew Burim Flow: only raw potatoes can be eaten.
        if (ws.hasCard("E14") && stack.get(DataComponents.FOOD) != null && !stack.is(Items.POTATO)) {
            message(serverPlayer, Component.literal("АНДРЕЙ БУРИМ FLOW: можно есть только сырую картошку!")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }

        // E20 — diabetic: allowed sweets satisfy the timer.
        if (ws.hasCard("E20") && isDiabeticFood(stack)) {
            PlayerTrack track = PLAYER_TRACKS.get(player.getUUID());
            if (track != null) {
                track.sugarUsed = true;
            }
        }

        // R16 — goat horn knocks mobs back.
        if (ws.hasCard("R16") && stack.is(Items.GOAT_HORN)) {
            Vec3 look = player.getLookAngle();
            for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(12), e -> e != player)) {
                target.push(look.x * 2.5, 0.6, look.z * 2.5);
                target.hurtServer(serverLevel, player.damageSources().playerAttack(serverPlayer), 5.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // R22 — throw bricks for 10 damage.
        if (ws.hasCard("R22") && stack.is(Items.BRICK)) {
            LivingEntity victim = findLookTarget(serverPlayer, serverLevel, 16.0);
            if (victim != null) {
                victim.hurtServer(serverLevel, player.damageSources().playerAttack(serverPlayer), 10.0F);
            }
            stack.shrink(1);
            return InteractionResult.SUCCESS;
        }

        // E34 — Afghan: using a poppy satisfies the timer, with side effects.
        if (ws.hasCard("E34") && stack.is(Items.POPPY)) {
            PlayerTrack track = PLAYER_TRACKS.get(player.getUUID());
            if (track != null) {
                track.poppyUsed = true;
            }
            effect(serverPlayer, MobEffects.NAUSEA, 200, 1);
            effect(serverPlayer, MobEffects.WITHER, 200, 1);
            stack.shrink(1);
            return InteractionResult.SUCCESS;
        }

        // E33 — pufferfish becomes a legendary feast.
        if (ws.hasCard("E33") && stack.is(Items.PUFFERFISH)) {
            effect(serverPlayer, MobEffects.REGENERATION, 200, 3);
            effect(serverPlayer, MobEffects.ABSORPTION, 400, 3);
            effect(serverPlayer, MobEffects.RESISTANCE, 400, 2);
            effect(serverPlayer, MobEffects.FIRE_RESISTANCE, 600, 1);
            return null;
        }
        return null;
    }

    private static LivingEntity findLookTarget(ServerPlayer player, ServerLevel level, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 dir = player.getLookAngle();
        LivingEntity best = null;
        double bestDistance = 0.0;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(range), e -> e != player)) {
            Vec3 to = entity.getEyePosition().subtract(eye);
            double distance = to.length();
            if (distance < 0.1 || distance > range) {
                continue;
            }
            if (to.normalize().dot(dir) > 0.85 && distance > bestDistance) {
                bestDistance = distance;
                best = entity;
            }
        }
        return best;
    }

    public static InteractionResult onUseEntity(Player player, Level level, InteractionHand hand,
                                                Entity entity, EntityHitResult hitResult) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }
        WildcardState ws = WildcardState.get(serverLevel.getServer());
        if (ws == null || !ws.isInitialized()) {
            return InteractionResult.PASS;
        }
        // E28 — trading school is closed.
        if (ws.hasCard("E28") && entity instanceof Villager) {
            message(serverPlayer, Component.literal("УЧЕБКА ЗАКРЫТА: торговля недоступна.")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        // E3 — catch a mob in a chicken egg (except bosses).
        if (ws.hasCard("E3") && player.getItemInHand(hand).is(Items.EGG)
                && entity instanceof Mob mob && !isBoss(mob)) {
            var egg = SpawnEggItem.byId(mob.getType());
            if (egg.isPresent()) {
                player.getItemInHand(hand).shrink(1);
                ItemStack spawnEgg = new ItemStack(egg.get().value());
                mob.discard();
                giveOrDrop(serverPlayer, spawnEgg);
                message(serverPlayer, Component.literal("ЛОВЛЮ В ПОКЕБОЛ: " + spawnEgg.getHoverName().getString())
                        .withStyle(ChatFormatting.AQUA));
                return InteractionResult.SUCCESS;
            }
        }
        // E1 — feed a mob and yourself the same food to get its offspring.
        if (ws.hasCard("E1") && entity instanceof Animal animal && !animal.isBaby()
                && player.getItemInHand(hand).get(DataComponents.FOOD) != null) {
            AgeableMob baby = animal.getBreedOffspring(serverLevel, animal);
            if (baby != null) {
                player.getItemInHand(hand).shrink(1);
                baby.setBaby(true);
                baby.snapTo(animal.getX(), animal.getY(), animal.getZ(), animal.getYRot(), 0.0F);
                serverLevel.addFreshEntity(baby);
                animal.setInLove(serverPlayer);
                serverPlayer.getFoodData().eat(1, 0.5F);
                message(serverPlayer, Component.literal("Я ###ФИЛ: " + baby.getName().getString()
                        + " появился на свет!").withStyle(ChatFormatting.GREEN));
                return InteractionResult.SUCCESS;
            }
        }
        // R17 / R21 — ride horses, camels and pigs without a saddle.
        if ((ws.hasCard("R17") || ws.hasCard("R21")) && !player.isPassenger() && entity.getPassengers().isEmpty()) {
            if (ws.hasCard("R17") && entity instanceof AbstractHorse horse) {
                horse.setTamed(true);
                if (horse.canUseSlot(EquipmentSlot.SADDLE) && horse.getItemBySlot(EquipmentSlot.SADDLE).isEmpty()) {
                    horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
                }
                if (player.startRiding(horse)) {
                    return InteractionResult.SUCCESS;
                }
            } else if (ws.hasCard("R21") && entity instanceof Pig pig) {
                if (pig.canUseSlot(EquipmentSlot.SADDLE) && pig.getItemBySlot(EquipmentSlot.SADDLE).isEmpty()) {
                    pig.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
                }
                if (player.startRiding(pig)) {
                    return InteractionResult.SUCCESS;
                }
            }
        }
        return InteractionResult.PASS;
    }

    private static boolean isBoss(Mob mob) {
        return mob.getType() == EntityTypes.ENDER_DRAGON || mob.getType() == EntityTypes.WITHER;
    }

    public static void onEntityLoad(Entity entity, ServerLevel level) {
        WildcardState ws = WildcardState.get(level.getServer());
        if (ws == null || !ws.isInitialized()) {
            return;
        }
        // E24 — falcon eye: arrows ignore gravity and fly much faster.
        if (ws.hasCard("E24") && entity instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
            arrow.setNoGravity(true);
            arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.6));
        }
        // R33 — the Warden becomes dog-sized.
        if (ws.hasCard("R33") && entity instanceof Warden warden) {
            AttributeInstance scale = warden.getAttribute(Attributes.SCALE);
            if (scale != null) {
                scale.setBaseValue(0.4);
            }
            AttributeInstance health = warden.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) {
                health.setBaseValue(20.0);
                warden.setHealth(20.0F);
            }
        }
    }

    public static void onLivingDamage(LivingEntity entity, DamageSource source, float baseDamage,
                                      float damage, boolean blocked) {
        // E15 — a mob only fights back after you hit it first.
        if (source.getEntity() instanceof ServerPlayer) {
            PROVOKED.add(entity.getUUID());
        }
    }

    private static void breakChest(ServerLevel level, BlockPos pos) {
        List<ItemStack> contents = new ArrayList<>();
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty()) {
                    contents.add(stack.copy());
                }
            }
            container.clearContent();
        }
        level.removeBlock(pos, false);
        RandomSource random = level.getRandom();
        for (ItemStack stack : contents) {
            if (random.nextInt(100) < 70) {
                net.minecraft.world.level.block.Block.popResource(level, pos, stack);
            }
        }
    }

    private static boolean consumeEmerald(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.EMERALD)) {
                stack.shrink(1);
                player.getInventory().setChanged();
                player.containerMenu.broadcastChanges();
                return true;
            }
        }
        return false;
    }

    private static final class PlayerTrack {
        private int lastFood;
        private int ticks;
        private int idleTicks;
        private long chunkKey = Long.MIN_VALUE;
        private int chunkTicks;
        private boolean poppyUsed = true;
        private boolean sugarUsed = true;
        private int creativeActive;
        private int creativeCooldown;
        private long lastChunk2 = Long.MIN_VALUE;
        private long lastRaidDay = -1L;
        private Vec3 lastDonationPos;
        private BlockPos hatPos;

        private PlayerTrack(int lastFood) {
            this.lastFood = lastFood;
        }
    }
}
