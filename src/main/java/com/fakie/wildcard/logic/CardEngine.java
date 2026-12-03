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
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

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

    private static final Rarity[] NON_ARCANA_RARITIES = {
            Rarity.SIMPLE, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY
    };

    private static final List<EntityType<? extends Mob>> RAIN_MOBS = List.of(
            EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.CREEPER, EntityTypes.SPIDER,
            EntityTypes.COW, EntityTypes.PIG, EntityTypes.SHEEP, EntityTypes.CHICKEN
    );

    private static final Map<UUID, PlayerTrack> PLAYER_TRACKS = new HashMap<>();

    private CardEngine() {
    }

    // ---------------------------------------------------------------------
    // World initialization / cards
    // ---------------------------------------------------------------------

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

    private static Card drawAnyNonArcana(WildcardState state) {
        List<Card> candidates = new ArrayList<>();
        for (Card card : Cards.all()) {
            if (card.rarity() == Rarity.ARCANA) {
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

    private static final class PlayerTrack {
        private int lastFood;
        private int ticks;
        private int idleTicks;
        private long chunkKey = Long.MIN_VALUE;
        private int chunkTicks;

        private PlayerTrack(int lastFood) {
            this.lastFood = lastFood;
        }
    }
}
