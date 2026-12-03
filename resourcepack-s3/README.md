# Wildcard — S3 «МАМА УЙДИ ПЖ» resource pack

A ready-to-enable resource pack that rewrites block names with profanity for the
**S3** card. This folder is a valid pack: zip its *contents* (so `pack.mcmeta`
sits at the archive root) and drop the zip into `.minecraft/resourcepacks/`, or
point the game at the folder directly.

`assets/minecraft/lang/ru_ru.json` currently ships a small sample. Replace/extend
it with the full list of `block.minecraft.*` entries you want.

## Status
The mod does not yet enable/disable this pack automatically when S3 is drawn.
Doing that safely needs a resource reload, which is queued for a later pass.
For now: enable the pack manually (Options → Resource Packs) to see the effect.
