package com.fakie.wildcard.sound;

import com.fakie.wildcard.WildCard;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/**
 * Custom sound events. The S2 card plays these chart tracks.
 *
 * <p>Drop the .ogg files the player supplies into
 * {@code src/main/resources/assets/wildcard/sounds/music/} as
 * {@code track1.ogg}, {@code track2.ogg} and {@code track3.ogg}. They are wired up in
 * {@code assets/wildcard/sounds.json}. Missing files simply play nothing.</p>
 */
public final class WildcardSounds {
    public static final SoundEvent MUSIC_TRACK_1 = register("music.wildcard.track1");
    public static final SoundEvent MUSIC_TRACK_2 = register("music.wildcard.track2");
    public static final SoundEvent MUSIC_TRACK_3 = register("music.wildcard.track3");

    private static final SoundEvent[] TRACKS = {MUSIC_TRACK_1, MUSIC_TRACK_2, MUSIC_TRACK_3};

    private WildcardSounds() {
    }

    private static SoundEvent register(String path) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, WildCard.id(path),
                SoundEvent.createVariableRangeEvent(WildCard.id(path)));
    }

    public static SoundEvent[] tracks() {
        return TRACKS;
    }

    public static void init() {
        // Class-loading the fields performs the registration.
    }
}
