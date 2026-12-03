package com.fakie.wildcard.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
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

    private static int spinCooldown;
    private static int spinTicks;
    private static float spinDir;
    private static boolean arrowsSwapped;
    private static InputConstants.Key[] savedMovementKeys;

    private static int captchaTimer = 12000;

    private static boolean englishForced;
    private static String savedLanguage;

    private ClientOptionsController() {
    }

    public static void tick(Minecraft minecraft) {
        boolean inGame = minecraft.player != null && ClientWildcardState.initialized();

        // S8 — burgers: the game language is forced to English.
        boolean englishCard = inGame && ClientWildcardState.active("S8");
        if (englishCard && !englishForced) {
            englishForced = true;
            savedLanguage = minecraft.options.languageCode;
            if (!"en_us".equals(minecraft.getLanguageManager().getSelected())) {
                minecraft.getLanguageManager().setSelected("en_us");
                minecraft.options.languageCode = "en_us";
                minecraft.reloadResourcePacks();
            }
        } else if (!englishCard && englishForced) {
            englishForced = false;
            if (savedLanguage != null && !savedLanguage.equals(minecraft.getLanguageManager().getSelected())) {
                minecraft.getLanguageManager().setSelected(savedLanguage);
                minecraft.options.languageCode = savedLanguage;
                minecraft.reloadResourcePacks();
            }
            savedLanguage = null;
        }

        // R6 — captcha: every 10 minutes a blocking verification appears.
        if (inGame && ClientWildcardState.active("R6")) {
            if (captchaTimer <= 0) {
                if (minecraft.gui.screen() == null) {
                    minecraft.gui.setScreen(new CaptchaScreen());
                    captchaTimer = 12000;
                }
            } else {
                captchaTimer--;
            }
        } else {
            captchaTimer = 12000;
        }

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

        // R9 — BARREL: the camera suddenly spins 360 degrees every 10 seconds.
        if (inGame && ClientWildcardState.active("R9")) {
            if (spinTicks > 0) {
                spinTicks--;
                if (minecraft.player != null) {
                    minecraft.player.setYRot(minecraft.player.getYRot() + spinDir);
                }
            } else if (++spinCooldown >= 200) {
                spinCooldown = 0;
                spinTicks = 20;
                spinDir = minecraft.player != null && minecraft.player.getRandom().nextBoolean() ? 18.0F : -18.0F;
            }
        } else {
            spinTicks = 0;
            spinCooldown = 0;
        }

        // R15 — forward in time: WASD becomes the arrow keys.
        boolean arrowCard = inGame && ClientWildcardState.active("R15");
        if (arrowCard && !arrowsSwapped) {
            arrowsSwapped = true;
            savedMovementKeys = new InputConstants.Key[]{readKey(minecraft.options.keyUp), readKey(minecraft.options.keyDown),
                    readKey(minecraft.options.keyLeft), readKey(minecraft.options.keyRight)};
            minecraft.options.keyUp.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_UP));
            minecraft.options.keyDown.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_DOWN));
            minecraft.options.keyLeft.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_LEFT));
            minecraft.options.keyRight.setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_RIGHT));
        } else if (!arrowCard && arrowsSwapped) {
            arrowsSwapped = false;
            if (savedMovementKeys != null) {
                minecraft.options.keyUp.setKey(savedMovementKeys[0]);
                minecraft.options.keyDown.setKey(savedMovementKeys[1]);
                minecraft.options.keyLeft.setKey(savedMovementKeys[2]);
                minecraft.options.keyRight.setKey(savedMovementKeys[3]);
                savedMovementKeys = null;
            }
        }
    }

    private static InputConstants.Key readKey(KeyMapping mapping) {
        try {
            var field = KeyMapping.class.getDeclaredField("key");
            field.setAccessible(true);
            return (InputConstants.Key) field.get(mapping);
        } catch (ReflectiveOperationException exception) {
            return mapping.getDefaultKey();
        }
    }
}
