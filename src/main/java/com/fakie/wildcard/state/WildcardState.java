package com.fakie.wildcard.state;

import com.fakie.wildcard.card.Rarity;
import com.fakie.wildcard.task.GlobalTask;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Set;

public class WildcardState extends SavedData {
    public static final SavedDataType<WildcardState> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("wildcard", "state"),
            WildcardState::new,
            CompoundTag.CODEC.xmap(WildcardState::fromTag, WildcardState::toTag),
            DataFixTypes.SAVED_DATA_STOPWATCHES
    );

    private GlobalTask task = GlobalTask.RANDOM;
    private boolean initialized;
    private boolean completed;
    private boolean guardianSpawned;
    private final Set<String> activeCards = new LinkedHashSet<>();
    private final EnumMap<Rarity, Integer> cancelTokens = new EnumMap<>(Rarity.class);
    private final Set<String> rewardedAdvancements = new LinkedHashSet<>();
    private long effectTicks;

    public static WildcardState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static WildcardState fromTag(CompoundTag tag) {
        WildcardState state = new WildcardState();
        state.task = GlobalTask.byName(tag.getStringOr("task", GlobalTask.RANDOM.name()));
        state.initialized = tag.getBooleanOr("initialized", false);
        state.completed = tag.getBooleanOr("completed", false);
        state.guardianSpawned = tag.getBooleanOr("guardian_spawned", false);
        state.effectTicks = tag.getIntOr("effect_ticks", 0);

        for (String id : readStringList(tag, "cards")) {
            state.activeCards.add(id);
        }
        for (Rarity rarity : Rarity.values()) {
            state.cancelTokens.put(rarity, tag.getIntOr("cancel_" + rarity.name(), 0));
        }
        for (String id : readStringList(tag, "rewarded")) {
            state.rewardedAdvancements.add(id);
        }
        return state;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("task", this.task.name());
        tag.putBoolean("initialized", this.initialized);
        tag.putBoolean("completed", this.completed);
        tag.putBoolean("guardian_spawned", this.guardianSpawned);
        tag.putInt("effect_ticks", (int) Math.min(Integer.MAX_VALUE, this.effectTicks));

        ListTag cards = new ListTag();
        for (String id : this.activeCards) {
            cards.add(StringTag.valueOf(id));
        }
        tag.put("cards", cards);

        for (Rarity rarity : Rarity.values()) {
            tag.putInt("cancel_" + rarity.name(), this.cancelTokens.getOrDefault(rarity, 0));
        }

        ListTag rewarded = new ListTag();
        for (String id : this.rewardedAdvancements) {
            rewarded.add(StringTag.valueOf(id));
        }
        tag.put("rewarded", rewarded);
        return tag;
    }

    private static Iterable<String> readStringList(CompoundTag tag, String key) {
        ListTag list = tag.getListOrEmpty(key);
        java.util.List<String> values = new java.util.ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            list.getString(i).ifPresent(values::add);
        }
        return values;
    }

    public GlobalTask task() {
        return this.task;
    }

    public void setTask(GlobalTask task) {
        this.task = task;
        this.setDirty();
    }

    public boolean isInitialized() {
        return this.initialized;
    }

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
        this.setDirty();
    }

    public boolean isCompleted() {
        return this.completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
        this.setDirty();
    }

    public boolean isGuardianSpawned() {
        return this.guardianSpawned;
    }

    public void setGuardianSpawned(boolean guardianSpawned) {
        this.guardianSpawned = guardianSpawned;
        this.setDirty();
    }

    public long effectTicks() {
        return this.effectTicks;
    }

    public void setEffectTicks(long ticks) {
        this.effectTicks = ticks;
    }

    public Set<String> activeCards() {
        return Collections.unmodifiableSet(this.activeCards);
    }

    public boolean hasCard(String id) {
        return this.activeCards.contains(id);
    }

    public void addCard(String id) {
        if (this.activeCards.add(id)) {
            this.setDirty();
        }
    }

    public boolean removeCard(String id) {
        boolean removed = this.activeCards.remove(id);
        if (removed) {
            this.setDirty();
        }
        return removed;
    }

    public int cancelTokens(Rarity rarity) {
        return this.cancelTokens.getOrDefault(rarity, 0);
    }

    public void addCancelTokens(Rarity rarity, int amount) {
        if (amount <= 0) {
            return;
        }
        this.cancelTokens.merge(rarity, amount, Integer::sum);
        this.setDirty();
    }

    public boolean consumeCancelToken(Rarity rarity) {
        int current = this.cancelTokens(rarity);
        if (current <= 0) {
            return false;
        }
        this.cancelTokens.put(rarity, current - 1);
        this.setDirty();
        return true;
    }

    public boolean markAdvancementRewarded(String advancementId) {
        if (!this.rewardedAdvancements.add(advancementId)) {
            return false;
        }
        this.setDirty();
        return true;
    }
}
