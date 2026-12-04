package com.fakie.wildcard.sound;

import com.fakie.wildcard.WildCard;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/**
 * Custom sound events. The S2 card ("Golden Rain FM") plays the chart tracks
 * shipped in {@code assets/wildcard/sounds/music/}.
 *
 * <p>All tracks are listed as weighted variants of a single
 * {@code music.wildcard.track} event in {@code assets/wildcard/sounds.json}, so
 * every play picks a random one. The {@link com.fakie.wildcard.client.WildcardMusic}
 * client handler plays them one after another for as long as the card is active.</p>
 */
public final class WildcardSounds {
    public static final SoundEvent MUSIC_TRACK = register("music.wildcard.track");

    private WildcardSounds() {
    }

    private static SoundEvent register(String path) {
        return Registry.register(BuiltInRegistries.SOUND_EVENT, WildCard.id(path),
                SoundEvent.createVariableRangeEvent(WildCard.id(path)));
    }

    /** The single sound event that resolves to a random chart track. */
    public static SoundEvent track() {
        return MUSIC_TRACK;
    }

    public static void init() {
        // Class-loading the field performs the registration.
    }
}
