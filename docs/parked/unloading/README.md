# Parked: unloading images

Parked on 2026-11-29 by the user's decision (task #96). Built, measured in game, then parked: the
savings are small today, mod developers pushed back, and doing it well needs design work that the
dialog presentation doesn't depend on. Images stay loaded for the session, as the game keeps its
own. Revisit when a mod has enough large scenes that video memory matters, or with texture
atlases (the next exploration, see `docs/PRESENTATION.md`).

## What was built (SagaLib 1.5 working version, run 7 in game)

- A visual key `unload` (first on by default, then opt-in): images the visual named by file path
  were unloaded once no dialog had been open for half a second (a transient `EveryFrameScript`,
  `VisualMemory.java.txt`; `Textures.unloadVisualImages` in `Textures.java.txt`).
- Never unloaded: images the game already had (checked in the game's texture map: a sprite of an
  unloaded path has texture id 0), `category:key`, `person:`, `item:` and `ship:` images, images
  other SagaLib features use, images of visuals that didn't opt in.
- A dev log measuring each load (already loaded and by whom, or ms; first load or reload), each
  unload, and session totals. **Kept** in 1.5.0 (loads only), with the texture-map check.

## Measured (run 7, 0.98a, 3440 × 1440 at UI 1.25; nothing noticeable on screen)

| | per image (8 MB texture) | the bar scene (3 images, 24 MB) |
|---|---|---|
| first load | 33–44 ms | 117.8 ms |
| reload after an unload | 32–42 ms | 112.9 ms |
| unload | under 0.05 ms | 0.1 ms |

A reload costs as much as a first load (decoding the PNG and the upload, not the disk). The game
already frees its copy in regular memory after the upload ("Cleaned buffer for texture … (using
reflection)" in starsector.log), so a loaded image costs video memory only. The game loads all of
its illustrations at startup (92, about 95 MB, about 1 MB each).

## The user's rules for a revisit

- **Never anything related to ships** (hulls, weapons, fighters).
- **Never portraits**: 128 × 128 (a power of two already), and they show next to ships in the
  combat UI.
- **Never planets**: they look like candidates but show up in combat near planets and elsewhere.
- **Illustrations are about the only safe kind**, and not all of them: a planet's or station's
  picture comes back often, because players dock, undock and dock again (they forgot something).
- **A flag** for what may be unloaded; and images must actually be freed from memory after loading.

## Open design for a revisit

- **When**: not on dialog close (dock → undock → dock reloads every time). Ideas: when leaving
  the star system; after some days unused; only above a video-memory budget (least recently used
  first).
- **What**: only files in an illustrations folder, or only images marked for it, never by path
  alone (a mod's portrait or hull sprite named by path must stay).
- **Atlases** change the question: pieces of one atlas load and unload together.
