S2 — «ЗОЛОТОЙ ДОЖДЬ ФМ» (chart music)
====================================

This folder holds the chart tracks the S2 card plays back to back.

Files are standard Ogg Vorbis: track01.ogg … track51.ogg. They are all listed as
weighted variants of a single sound event ("music.wildcard.track") in
../../sounds.json, so every play picks a random one. The client handler
com.fakie.wildcard.client.WildcardMusic keeps the music going while the card is
active.

Want to add or replace a track? Drop an .ogg here named after the next free
number and add a matching entry to ../../sounds.json. The original .mp3 files
that were converted are kept, untouched, in the (git-ignored) music-src/ folder
at the repository root.
