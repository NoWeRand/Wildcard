# Wildcard — status

`CardEffects.IMPLEMENTED` marks every card with a working (sometimes simplified)
effect. Random draws only hand out implemented cards, so nobody is stuck with a
dead modifier. Everything can still be granted by hand with `/givecard` for tests.

**96 / 105 implemented.** The 9 remaining cards need a resource pack, a
render/text mixin or a whole-world mechanic that is out of scope for this pass
(see below).

## Commands

| Command | What it does |
| --- | --- |
| `/givecard <target> <card>` | Grants a card by id, English name or localised name, e.g. `/givecard @s E33` or `/givecard @s Golden_Rain_FM` |
| `/givecard <target> <rarity>` | Grants a random card of that rarity, e.g. `/givecard @a S` |
| `/givecard <target> random` | Grants any random card, e.g. `/givecard @p random` |
| `/givecard <target> all` | Grants every card in the game |
| `/givecard <target> del<rarity>` | Grants a cancellation of that rarity, e.g. `/givecard @s delA` |
| `/givecard cancel <rarity>` | Adds one cancellation token, e.g. `/givecard cancel E` |
| `/givecard cancel <rarity> <n>` | Adds `n` cancellation tokens |

`<target>` is the vanilla selector syntax (`@a`, `@p`, `@r`, `@s` or a player
name). The deck state is shared world-wide, so the card is granted once and the
selected players are the ones notified. Requires game-master permission (the
same level that `/gamemode` needs).

## Implemented (93)

| Rarity | Cards |
| --- | --- |
| Simple | S1, S2, S4, S5, S6, S8, S9, S11, S12, S13, S14, S15 |
| Rare | R1, R3–R27, R29–R36 |
| Epic | E1–E9, E11–E24, E26–E29, E31–E34 |
| Legendary | L1–L13 |
| Arcana | A1–A4, A6, A7 |

Cards marked with `*` are built on placeholder / simplified logic (see below):
S12 (banner PNG), A7 (banner PNG), E24 (charge time not instant, arrows only lose
gravity), R17/R21 (mount + speed, steering follows the saddle rules), E19/L8
(waves are spawned directly instead of a real raid event), S11 (mob sounds are
reversed at load time, but long music tracks can only be detuned, not reversed).

## Still WIP (9)

| Card | Blocked on |
| --- | --- |
| S3 | swapping every block name — needs an auto-toggled resource pack |
| S7 | scrambled text (text-render mixin) |
| S10 | third-hand UI + slot |
| R2 | faster furnace smelting + fuel (furnace mixin) |
| R28 | thrown-item landing preview (render) |
| E10 | copper-only crafting (recipe filtering) |
| E25 | ore outline through a spyglass (X-ray render) |
| E30 | taking control of a mob's body |
| A5 | regenerating the world on a dimension change |

## Recent changes

* **S2 "Golden Rain FM" now actually plays music.** The 51 supplied tracks were
  converted from MP3 to Ogg Vorbis (the only codec Minecraft decodes) with the
  reference `libvorbis` encoder, all verified against Minecraft's own
  `JOrbisAudioStream`. A client handler (`WildcardMusic`) streams a random track
  and starts the next one when it ends, so the music never overlaps or restarts.
  The original MP3s are kept locally in `music-src/` (git-ignored).
* **S4 "LS*" and S5 "Depression" are real post-processing shaders.** S4 rotates
  the hue smoothly (one full turn every 6 seconds via the global `GameTime`
  uniform) and S5 desaturates the screen to black & white.
  `GameRendererPostEffectMixin` adds `wildcard:hue` / `wildcard:grayscale` to the
  frame's post effects while the matching card is active.
* **S11 "Whaaat?" reverses and detunes audio.** Mob/block/item sounds have their
  PCM sample frames reversed as their buffer is built (`SoundBufferMixin`) and
  every sound gets a random pitch (`SoundEngineMixin`).
* **Card deck layout reworked** to the requested "sleeve" look: at rest every
  card sits along the bottom edge and only its top third is visible. Hovering a
  card (or stepping through the deck with the arrows) pulls it out so it
  animates to the exact centre of the screen and is shown in full, and the whole
  hand slides so that the pulled-out card is the one centred. The only chrome
  left is a pair of `←`/`→` arrows at the bottom; the title, counters and the
  bottom shadow gradient were removed.
* **Global task button** is now a real `CycleButton` (same widget as difficulty /
  game mode) added to the world-creation screen and placed directly below the
  "Allow Commands" toggle (`TaskSelector`, `CreateWorldScreenMixin`, `ScreenInvoker`).
* **Card cancellation** works end to end: the menu requests fresh state when it
  opens, and the result notice (for example "not enough tokens") is always
  visible instead of being hidden behind the hover tooltip.
* **Random draws skip unimplemented cards**, so every card you actually receive
  does something.
* New effects: S6 (fake hair), S8 (forced English), R6 (captcha), R17/R21
  (ride horses/camels/pigs without a saddle, speed boost), E1 (feed to breed),
  E2 (double explosion radius), E19 (daily pillager wave), E24 (straight fast
  arrows), E26 (constant break speed), L8 (BSOD + mob swap).

## Asset drop-in folders

| What | Where |
| --- | --- |
| S2 chart music (`track01.ogg` … `track51.ogg`, streamed) | `src/main/resources/assets/wildcard/sounds/music/` |
| S12 banner (`swinline.png`) | `src/main/resources/assets/wildcard/textures/gui/` |
| A7 banner (`deletemod.png`) | `src/main/resources/assets/wildcard/textures/gui/` |
| S3 profanity names | `resourcepack-s3/` |
