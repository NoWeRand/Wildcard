package com.fakie.wildcard.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

import java.util.EnumMap;
import java.util.Map;

/** Applies forced client options while the corresponding card is active. */
public final class ClientOptionsController {
    private static Integer savedFov;
    private static Integer savedRenderDistance;
    private static Double savedGamma;
    private static CameraType savedCamera;
    private static Map<SoundSource, Double> savedVolumes;
    private static int soundTicker;

    private ClientOptionsController() {
    }

    public static void tick(Minecraft minecraft) {
        boolean inGame = minecraft.player != null && ClientWildcardState.initialized();

        boolean fovCard = inGame && ClientWildcardState.active("R11");
        if (fovCard) {
            if (savedFov == null) {
                savedFov = minecraft.options.fov().get();
            }
            if (minecraft.options.fov().get() != 30) {
                minecraft.options.fov().set(30);
            }
        } else if (savedFov != null) {
            minecraft.options.fov().set(savedFov);
            savedFov = null;
        }

        boolean gammaCard = inGame && ClientWildcardState.active("R13");
        if (gammaCard) {
            if (savedGamma == null) {
                savedGamma = minecraft.options.gamma().get();
            }
            if (minecraft.options.gamma().get() > 0.0) {
                minecraft.options.gamma().set(0.0);
            }
        } else if (savedGamma != null) {
            minecraft.options.gamma().set(savedGamma);
            savedGamma = null;
        }

        boolean distanceCard = inGame && ClientWildcardState.active("R14");
        if (distanceCard) {
            if (savedRenderDistance == null) {
                savedRenderDistance = minecraft.options.renderDistance().get();
            }
            if (minecraft.options.renderDistance().get() != 2) {
                minecraft.options.renderDistance().set(2);
            }
        } else if (savedRenderDistance != null) {
            minecraft.options.renderDistance().set(savedRenderDistance);
            savedRenderDistance = null;
        }

        boolean frontCamera = inGame && ClientWildcardState.active("R10");
        boolean backCamera = inGame && ClientWildcardState.active("R36");
        if (frontCamera) {
            if (savedCamera == null) {
                savedCamera = minecraft.options.getCameraType();
            }
            if (minecraft.options.getCameraType() != CameraType.THIRD_PERSON_FRONT) {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
        } else if (backCamera) {
            if (savedCamera == null) {
                savedCamera = minecraft.options.getCameraType();
            }
            if (minecraft.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        } else if (savedCamera != null) {
            minecraft.options.setCameraType(savedCamera);
            savedCamera = null;
        }

        boolean loudCard = inGame && ClientWildcardState.active("S1");
        if (loudCard) {
            if (savedVolumes == null) {
                savedVolumes = new EnumMap<>(SoundSource.class);
                for (SoundSource source : SoundSource.values()) {
                    savedVolumes.put(source, minecraft.options.getSoundSourceOptionInstance(source).get());
                }
                soundTicker = 0;
            }
            if (++soundTicker >= 20) {
                soundTicker = 0;
                for (SoundSource source : SoundSource.values()) {
                    minecraft.options.getSoundSourceOptionInstance(source).set(1.0);
                }
            }
        } else if (savedVolumes != null) {
            for (Map.Entry<SoundSource, Double> entry : savedVolumes.entrySet()) {
                minecraft.options.getSoundSourceOptionInstance(entry.getKey()).set(entry.getValue());
            }
            savedVolumes = null;
        }
    }
}
