# Wildcard — status

`CardEffects.IMPLEMENTED` marks every card with a working (sometimes simplified)
effect. Random draws only hand out implemented cards, so nobody is stuck with a
dead modifier. Everything can still be granted by hand with `/givecard` for tests.

**93 / 105 implemented.** The 12 remaining cards need a shader, audio
post-processing or an asset that has not been supplied yet.

## Commands

| Command | What it does |
| --- | --- |
| `/givecard <card>` | Grants a card, e.g. `/givecard E33` |
| `/givecard cancel <rarity>` | Adds one cancellation token, e.g. `/givecard cancel E` |
| `/givecard cancel <rarity> <n>` | Adds `n` cancellation tokens |

Requires game-master permission (the same level that `/gamemode` needs).

## Implemented (93)

| Rarity | Cards |
| --- | --- |
| Simple | S1, S2, S6, S8, S9, S12, S13, S14, S15 |
| Rare | R1, R3–R27, R29–R36 |
| Epic | E1–E9, E11–E24, E26–E29, E31–E34 |
| Legendary | L1–L13 |
| Arcana | A1–A4, A6, A7 |

Cards marked with `*` are built on placeholder / simplified logic (see below):
S2 (music files), S12 (banner PNG), A7 (banner PNG), E24 (charge time not
instant, arrows only lose gravity), R17/R21 (mount + speed, steering follows the
saddle rules), E19/L8 (waves are spawned directly instead of a real raid event).

## Still WIP (12)

| Card | Blocked on |
| --- | --- |
| S3 | swapping every block name — needs an auto-toggled resource pack |
| S4, S5 | HUE-rotate / black-and-white post-processing shader |
| S7 | scrambled text (text-render mixin) |
| S10 | third-hand UI + slot |
| S11 | reversed / detuned audio (audio mixin) |
| R2 | faster furnace smelting + fuel (furnace mixin) |
| R28 | thrown-item landing preview (render) |
| E10 | copper-only crafting (recipe filtering) |
| E25 | ore outline through a spyglass (X-ray render) |
| E30 | taking control of a mob's body |
| A5 | regenerating the world on a dimension change |

## Recent changes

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
| S2 chart music (`track1.ogg` … `track3.ogg`) | `src/main/resources/assets/wildcard/sounds/music/` |
| S12 banner (`swinline.png`) | `src/main/resources/assets/wildcard/textures/gui/` |
| A7 banner (`deletemod.png`) | `src/main/resources/assets/wildcard/textures/gui/` |
| S3 profanity names | `resourcepack-s3/` |
