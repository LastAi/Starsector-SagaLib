# Dialog presentation: findings and working version (SagaLib 1.5)

Research for the Saga Forge task "Explore new in-game dialog layouts and menus in SagaLib"
(2026-11-27). Library-only: nothing in the editor yet; the editor work is listed at the end. The
contract is in [FORMAT.md](FORMAT.md), "Presentation". Test content: EditorScratchpadMod's
"SagaLib 1.5 presentation demo" (task #96; #94's lab was replaced) at Test Range 67's station (Ctrl+F9 profile "67: go to Test Range 67").

**Status (2026-11-28, task #96):** the working version is built (see "Working version" below) and
the in-game demo is EditorScratchpadMod's "SagaLib 1.5 presentation demo" at Test Range 67's
station (Ctrl+F9 profile "67: go to Test Range 67"). **Not yet played in game**: everything was
built against the API and compiles; the pure parts (frames, formats and their placement, layer
anchors and clipping, parallax easing, animation timing, layout values, the JSON files, the
exchange rules) pass the unit tests, and a script checks the demo's rows and files. Statements
marked *(check)* are what the run has to confirm; the test list is at the end. Record the results
here. Sections 1–5 are the #94 research as it was, with notes where the working version changed it.

## Ground rules that held

- Only the public API (`starfarer.api.jar`) and plain OpenGL 1.1 calls, as vanilla's own renderers
  use. No reflection (the game's class loader refuses `java.lang.reflect` for mods anyway), no
  overridden vanilla files, no replaced dialog plugin. Every feature is a rule command a mod opts
  into; a dialog without them is untouched.
- The patterns other mods already use in the same places: Nexerelin, UAF, XVP, Second-in-Command,
  RAT and Vaults of Knowledge change the text panel's size and offset; IndEvo, Nexerelin, RAT,
  ArmaA and VideoLib put custom panels in the visual panel; UAF, LunaLib, Ashlib, Exiled Sector and
  vanilla's Eventide duel open full-screen panels with `showCustomVisualDialog`.
- Nothing new is saved: no new classes in saves; only `$global` counters (exchange stock) and the
  usual memory keys. Layout defaults are kept in a weak map per dialog.

## 1. Stage and option layouts

**What vanilla offers.** The dialog has setters for the text panel's width, height and x/y offset,
and can hide/show the visual (picture) panel and the text panel. The option list itself is core UI
(obfuscated classes) with no layout API: options can't be moved one by one, put in columns or
restyled. Vanilla already covers several option looks, most of them already in rule commands:
`SetOptionColor`, `SetTooltip`, `SetShortcut`, `AddSelector` (a slider), `PaginatedOptions` (long
lists), `SetStoryOption`, `ShowSecondPerson` / `ShowThirdPerson` (several speakers), `SetPromptText`.

**Built.**
- `SF_Layout`: presets `wide` (no picture, text takes its room), `focus` (no picture, text towards
  the middle: letters, logs), `tall`, `cinema`; `text <w> <h> [<x> <y>]` with sizes relative to the
  dialog's own default (`+300`, `x1.5`; since #96 `more300`: see "Found in game"), so it works at any resolution and UI scale; panel
  hide/show; `default` restores. The first change logs the dialog's default size *(check: record the
  numbers here)*.
- **Option cards** (`SF_Cards`): the options shown as clickable picture cards in the visual panel or
  inline in the text. The options stay in the list, so keyboard, number keys, other mods' option
  rules and text-to-speech keep working; a card click goes through the dialog plugin's
  `optionSelected`, the same path as a click on the option, so `DialogOptionSelected` fires normally.

**What doesn't / limits.**
- A card can't see that its option was disabled (`SetEnabled false`): the API has no getter.
  Story-point options (confirm delegate) get no card. Plain confirmation dialogs
  (`addOptionConfirmation` with text) can't be detected either; avoid cards for those.
- How the option list follows a taller or offset text panel is unknown until checked *(check)*.
- `setBackgroundDimAmount` exists but has no getter, so it can't be restored: not exposed.

**Feasible in vanilla:** yes for size/offset/panels and cards; no for re-laying the option list.

### 1c. Card dialogs (exploration 2026-11-30, not built)

One-off dialogs built around cards, not the norm; the editor warns whoever sets one up (the
user, 2026-11-29). The hard limits from #94 and run 11 still hold. The option list can't be
hidden. Keys, shortcuts, other mods' options, the failsafe Leave option and read-aloud only work
through the list. Story-point options can't be detected (`optionHasConfirmDelegate` is broken).
Marks: **V** works in vanilla rules, **S** needs SagaLib code (no core hacks), **X** not possible
or not advised.

- **Where the cards go.**
  - **S** Replace mode: the cards' options leave the list (`removeOption`, vanilla API) and a
    click picks them as now; the list keeps Back, Leave and other mods' options. Cost: no
    number keys or read-aloud for those choices unless SagaLib adds them (below).
  - **S** Card stage: the text panel hidden (`SF_Layout notext`, works) and the cards across the
    dialog's whole width, the list under them with just Back / Leave. The most "card game" look.
  - **S** Card layouts: a row (now), a grid (2 × 3), a hand fanned along the bottom, a single big
    card with Previous / Next (a carousel for long lists).
  - **X** Hiding the whole option list (making the core panel transparent): its buttons would
    still take clicks and keys, and other mods' options would vanish. Not advised.
- **What a card shows.**
  - **S** Picture, title, a line (now); a cost or requirement line in its own colour
    (`$tokens`, e.g. "500 credits"); a badge in a corner (an icon, a number).
  - **S** A hover detail: a tooltip with more text and a bigger picture (the tooltip maker API,
    as `SF_OptionPicture` does for options).
  - **S** Locked or greyed with a reason, from a memory key (`"lockedIf": "$flag"`, `"why": "…"`):
    the card shows but can't be picked. Hidden-if works the same way. In vanilla the option
    would be left out or `SetEnabled false`, so rules and cards agree.
- **How picking works.**
  - **V/S** Pick one (now).
  - **S** Pick several, then Confirm: clicking toggles a card, the picks go to memory
    (`$sagaforge_cards_<set>` or one flag per card), and an ordinary "Confirm" option in the
    list goes on in rules. Keys and read-aloud reach Confirm at least.
  - **S** Reveal: cards dealt face down, the player flips one (a draw, a fortune, a hidden
    contract); the result is in memory and the rule reads it. Random or fixed by the author.
  - **S** Confirm on a card: a first click selects (it lifts or glows), a second click picks; or a
    picked card stays raised while the next text plays out.
- **Motion and the scene.**
  - **S** Deal in one by one, lift and glow on hover, flip, fade out the unpicked ones. The draw
    code already animates visuals.
  - **S** Hover changes the scene: hovering a card swaps a layer of the visual shown (the same as
    `SF_Layer`) or pulls the depth-of-field focus (`SF_Focus`), e.g. hover a crew member and the
    officer layer changes.
- **Keeping it usable (the editor warns either way).**
  - **S** Number keys on the cards in replace mode. The list's own numbers shift to what's left
    in it, so cards would need other keys (letters, or the numbers after the list's).
  - **S** Read-aloud: ReadAloud (our mod) could read a card set's titles when one appears; work
    for ReadAloud, not SagaLib.
  - **V** Always keep a Back or Leave option in the list (the failsafe and Escape need one).

### 1b. The player's options: icons, numbers, a drawer (findings 2026-11-27, not built)

- **The option list itself can't be restyled.** The numbers ("1.") and the plain text buttons are
  drawn by core (obfuscated) UI. The API only adds, removes, renames, colours, enables, sets
  shortcuts and tooltips. No icons inside an option, no hiding the numbers, no collapsing part of
  the list. Doing it anyway would need reflection into core classes, which the class loader refuses
  and other mods wouldn't expect.
- **The option list can't be hidden either** (no `hideOptionPanel`), and SagaLib can't read the
  labels of options other mods add (`getSavedOptionList` returns core objects). So a fully custom
  option UI would lose other mods' options, the keyboard and the failsafe "leave" option.
- **What works:**
  - **Icon options beside the list**: an icon bar or cards (SF_Cards) that mirror chosen options and
    click through `optionSelected`. The list stays for keys and other mods. An icon bar is a small
    variant of the cards.
  - **Pictures in option tooltips** (`addOptionTooltipAppender`): hovering an option shows an icon,
    an item or a portrait. This is vanilla API with no layout risk.
  - **Option colours**, `SetOptionColor`, e.g. greyed "ask about…" lines or red threats.
  - **A drawer in plain rules**: an option "More…" whose rule shows the extra options plus "Back".
    Vanilla dialogs do submenus this way. An editor feature: mark options "in the drawer", and the
    export writes the two option sets. This needs no SagaLib code and stays fully compatible.
  - **Vanilla paging** (`PaginatedOptions`): N options per page with Previous/Next. It swaps the
    dialog's plugin while paging, so it is heavier; the drawer above is simpler.

> **Decision 2026-11-27:** "shapes" means **aspect ratios**: formats A–H in
> [mockups/illustration-formats.html](mockups/illustration-formats.html), all to be supported where
> they work in game, plus layered images and optional frames (plain, rounded, soft edge, border,
> tint). The **cut-out shapes below are parked** (notes and a copy of the code:
> [parked/cutout-shapes/](parked/cutout-shapes/README.md)); the formats build task removes them from
> the code. The text below records the prototype as it was.

**What vanilla offers.** Rectangles only: `ShowImageVisual` / `showImagePortion` show a whole image or
a rectangular part of it at a chosen size.

**Built.** Visuals (`SF_Visual`, `SF_Show visual`) drawn by a custom panel: `rect`, `rounded`,
`oval`, `circle`, `hexagon`, `octagon`, `diamond`, `arch`; `soft` edges that fade to transparent;
borders (player colour by default); tint; `fit` cover / contain / stretch. Each shape is one
textured triangle fan with a ring for the soft edge or border, so no stencil buffer is needed. In
the visual panel or inline in the text (several per step).

**Limits.** Convex shapes only (a star or a cut-out would need triangulation or a mask image; a mask
image is the easier next step if wanted). Inline visuals wider than the text panel are scaled down.
Texture orientation follows vanilla's sheet maths (texture y runs bottom-up) *(check: the test sheet's
numbers must read upright)*.

## 3. Animated images

**What vanilla offers.** Nothing for dialogs; vanilla animates sprite sheets in its own Eventide duel
(`SpriteAPI.setTexX/Y/Width/Height`), which is the model used here.

**Built** (`animation` of a visual): `frames` (separate images), `sheet` (one image in columns × rows),
`pan` (slow pan and zoom of a still, eased back and forth), `slideshow` (cross-fades), `pulse`
(brightness); `loop`, `once`, `pingpong`. Visuals with animations also work in cards and menus.

**Costs.** The game pads each texture to powers of two and keeps it loaded: a 480×300 frame takes a
512×512 RGBA texture (1 MB), so 24 separate frames cost about 24 MB of video memory. A sheet packs
better (2048×2048 = 16 MB for sixteen 512×512 cells). Keep frame counts small; prefer `pan`,
`slideshow` or `pulse` on existing art, which cost nothing extra.

**Video.** VideoLib (rolfos, beta, GPLv3, native FFmpeg) plays video in any custom panel. SagaLib
(MIT) won't bridge it: the licence, native code and beta status. A content mod that wants video can
depend on VideoLib itself and call it from a plugin (`SF_RunPlugin`, SagaLib 1.4). GIFs have no
decoder in the game; convert them to a sheet (an editor export step, below).

## 4. Other presentation ideas

- **Fonts** (`SF_Layout font`): the text panel's own fonts (Orbitron, Victor, small); for terminals,
  machine voices, signage. Applies to the text that follows.
- **Comm static** (`SF_Layout static`): vanilla's comm-link flicker, for a bad signal or a hail.
- **Document reader** (menu type `document`): pages of text and pictures with Previous / Next: a
  datapad, a letter, a recovered log, a codex entry. Long texts stop flooding the dialog.
- **Inline visuals and cards in the text**: pictures that scroll with the story instead of replacing
  the one picture.
- **Considered, not built:** a typewriter text reveal (possible with `appendToLastParagraph`, but the
  options appear at once, and it fights text-to-speech mods such as our ReadAloud and players who read
  fast); full-screen cut-scenes (a document page with an animated visual covers most of it).

## 5. Special menus (UAF's special economic zone)

**How UAF does it.** UAF's keycard shop (`kaysaar.uaf.keycardshop`) is a rule command that opens
`InteractionDialogAPI.showCustomVisualDialog` with its own `CustomUIPanelPlugin`: about twenty
classes of hand-made UI, its own currency kept in sector persistent data, sounds per button. Vanilla
opens its Eventide duel the same way and, when the panel closes, sets a memory flag and fires a rule
trigger.

**Built.** A data-driven menu (`SF_Menu`, `data/sagaforge/menus/*.json`) on the same API:
- `exchange`: offers with a currency (`credits`, an item, or a `$global` number: UAF's "coins" without
  code), item costs, items or ships given, "redeem" offers that give currency, stock per playthrough,
  a reason on the button when an offer can't be taken; vanilla cargo and credits calls with the usual
  "Gained" / "Lost" lines.
- `document`: see 4.
- Closing fires `<id>_closed` with `$sagaforge_menu_taken`, so what follows is ordinary rules.
Built from the game's own UI elements (tooltips, buttons, scrolling list), so it looks like the
game; menu pictures can be shaped or animated visuals.

**Not built (possible later).** Per-offer conditions (reputation, flags); categories/tabs like UAF's;
keeping the list's scroll position after a purchase (the list is rebuilt); selling arbitrary cargo
(vanilla's `showCargoPickerDialog` already does "pick from your cargo"). Menu, page, offer and card texts
are translated like any content (they always were keyed); since task #100 the menu's own words
(buttons, balance, reasons) are its `labels`, so they translate too.

## Build list: working version and in-game demo (decided 2026-11-27)

Everything that can work, built in SagaLib and shown in one in-game demo. Items that turn out not to
work in game are recorded here with the reason, not forced. "Rules only" items need no SagaLib code
and are shown in the demo as the rules pattern.

**Illustrations**
1. Formats A–H from the mock-up sheet: standard 16:10, square, portrait 2:3, letterbox 21:9,
   banner across the top, full-height column, strip in the text, and backdrop (H is an experiment).
2. Frames on any format: plain, rounded corners, soft edge, border (colour), tint.
3. Layered images: a background plus transparent layers, each with position, anchor, scale,
   opacity, normal or additive blending, its own animation, and parallax. A rule command swaps one
   layer mid-scene (an expression, a light).
4. `person:<id>` image references (the person's current portrait).
5. Animations (prototype): frames, sprite sheet, pan and zoom, slideshow, pulse.
6. Remove the cut-out shapes from the code (parked, see parked/cutout-shapes).

**The player's options**
7. Option cards (prototype), plus an icon-bar variant: small icons beside the list for chosen
   options.
8. Pictures in option tooltips (hover an option: an icon, item or portrait), via
   `addOptionTooltipAppender`.
9. Option colours: vanilla `SetOptionColor` (rules only).
10. A "More…" drawer: extra options behind a "More…" option with Back (rules only).
11. Vanilla paging (`PaginatedOptions`): checked in the demo; a small SagaLib wrapper only if rules
    can't reach it.

**Stage and text**
12. `SF_Layout` (prototype): presets, custom sizes, panels, fonts, comm static. The formats that
    move the text (E, F, H) use it.

**Menus**
13. Exchange menu and document reader (prototype).

## Working version (task #96, 2026-11-28)

What each build-list item became. "In game" is filled in from the demo run (test list at the end).

| # | Item | Built as | In game |
|---|---|---|---|
| 1 | Formats A–G (H dropped) | visual key `format`: `standard`, `square`, `portrait`, `letterbox`, `banner`, `column`, `strip`; `align`, `widenText` (core/Formats) | A–G, `align` and `widenText` work (runs 1–3); H doesn't work (see "Found in game") |
| 2 | Frames | `frame` names (`plain`, `rounded`, `soft`, `border`, `tint`) or exact `radius`, `soft`, `border`, `borderColor`, `tint` | works (run 3: plain, rounded, soft, border, tint, combined, contain; a missing image logs one line) |
| 3 | Layers + swap | `layers` (x/y, anchor, scale, width/height, opacity, `blend` normal/additive, own animation, `parallax`, hidden); `SF_Layer` | works ((d), (d2): layers, swap, parallax modes) |
| 4 | `person:<id>` | image reference, looked up when shown; also `person:player`, `item:<id>`, `ship:<id>` | works ((e), run 15) |
| 5 | Animations | unchanged from the prototype; also on layers | works ((f), run 15: "great") |
| 6 | Cut-outs removed | `Shapes` keeps only rectangles and rounded corners; key `shape` is an error | done (unit tests) |
| 7 | Cards + icon bar | `SF_Cards`; card sets with `style: icons` (default place: in the text, above the options); card dialogs and games (replace, stage, reveal, hover scene) | works ((g), (d6), (k)); cards in the text leave an empty frame after a pick |
| 8 | Tooltip pictures | `SF_OptionPicture` (vanilla `addOptionTooltipAppender`) | works ((g) 4) |
| 9 | Option colours | rules only: vanilla `SetOptionColor` | works ((g) 5) |
| 10 | "More…" drawer | rules only: two option sets, "More…" and "Back (fewer questions)" | works ((g) 6) |
| 11 | Paging | vanilla `PaginatedOptions` from rules, plus the wrapper `SF_Pages` | both work ((g) 7); the user prefers `SF_Pages` |
| 12 | SF_Layout | prototype + `banner [h]`; `bannerText`, `SF_ClearText` | works ((d5), (d6), (h) after the run 15 preset fix) |
| 13 | Menus | prototype unchanged (pictures now use the formats' visuals) | works ((i), after the run 15 fixes: page overlap, arrow) |
| 14 | Unloading (added 2026-11-28) | **parked 2026-11-29** (`docs/parked/unloading`: the code, the measurements, the user's rules); kept: the game-texture-map check and the dev load report | worked and was measured (run 7: load 33–44 ms per 8 MB, unload under 0.05 ms); parked by the user: little to gain now, needs rules (never ships, portraits, planets) and a better trigger than dialog close |
| 15 | Blur shader, depth of field (experiment, added 2026-11-28) | `blur`, `depthOfField`, `SF_Focus` (`ui/BlurShader`, GLSL 1.10) | works ((d3) 1–9) |

**How the formats are placed** (after run 1). A, B, C, D ask the visual panel for their size and
hang from the picture column's top-left corner; narrower ones follow `align` within the 480 column.
Banner and column ask for the standard 480 × 300 slot and are drawn outside it, from the column's
top-left corner and the text panel's width (the banner) or the screen's height (the column's
bottom, the dialog being centred). In dev mode each visual logs once where it was drawn
(`SF_Visual (dev): …`). The banner moves the text with `SF_Layout banner` (height `less310`, y
offset `less155`).

**Decisions (the project rules ask for a reason when a workaround is kept or code is added):**
- **The demo is in EditorScratchpadMod, not Heliopolis.** Heliopolis is built by
  tools/heliopolis-build through Saga Forge's own export, which can't write these commands yet;
  hand-adding rows there would be a workaround in a showcase mod. Heliopolis gets the features once
  Saga Forge offers them (the editor tasks drawn up after the run).
- **`SF_Pages` is added** (item 11 said "a wrapper only if needed"): plain `PaginatedOptions`
  works from rules, but rules can't set the options per page, can't keep an option on every page
  (a Back or Leave, so a player on page 1 of 3 has no way out) and lose the Escape shortcut when the
  page changes. The wrapper is a subclass of vanilla's command, so the paging itself is vanilla's.
- **Option colours and the drawer stay rules only**: vanilla's `SetOptionColor` already does it;
  the drawer is two option sets, which Saga Forge can export directly. No SagaLib code needed.
- **`SF_Layer` works on the visual as shown**, not on saved state: a swap is a moment in a scene,
  and keeping it would put new state in saves. Showing the visual again starts from its definition.
- **Soft edges fade only the background**; layers are clipped square to the box. Fading layers
  too needs an off-screen buffer (FBO), which vanilla's own UI doesn't use; not worth the risk.
- **Unloading (item 14, the user, 2026-11-28):** every image stays in video memory once loaded
  (about 8 MB for a 1376 × 768 picture: uncompressed, rounded up to 2048 × 1024), so scenes with
  many layers and blurred copies would pile up over a session. Images visuals load by file path are
  unloaded when no dialog has been open for 0.5 s. Safe by construction: the game's texture map is
  checked before the first load (a sprite of an unloaded path has texture id 0; read from the
  game's code), and an image the game already had, or one any other SagaLib feature uses, is never
  unloaded. Kept simple: no unloading mid-dialog (a scene shown again soon stays loaded).
  **Pushback from mod developers (2026-11-29):** unloading has a cost of its own: the unload, and
  a reload the next time. So the test measures it (dev log, test (d4)): whether each image was
  already loaded and by whom, each load's time (first and reload), each unload's time, and session
  totals. Whether unloading stays the default is decided from those numbers. **Decided (the user,
  2026-11-29): opt-in.** Images stay loaded by default, as the game keeps its own illustrations;
  `"unload": true` on a visual lets its images go (`keepLoaded` is gone).
  **Run 7 (2026-11-29, 0.98a, 3440 × 1440; nothing noticeable on screen):**

  | | per image (8 MB texture) | the bar scene (3 images, 24 MB) |
  |---|---|---|
  | first load | 33–44 ms | 117.8 ms |
  | reload after an unload | 32–42 ms | 112.9 ms |
  | unload | under 0.05 ms | 0.1 ms |
  | shown again in the same dialog | 0 ms | 0 ms |

  A reload costs the same as a first load: the time is decoding the PNG and uploading it, not
  reading the disk. Unloading itself is free. Small images load in about 1–5 ms (the old scene's
  sign, glow and spots). **The game preloads every illustration** in settings.json at startup and
  keeps them (the log's texture lines: all 91 vanilla illustrations, plus one from a mod, load
  before the campaign; nothing of the game's loads later); they are small (about 95 MB for all 92,
  about 1 MB each). A 1376 × 768 layer takes 8 MB, because the game rounds a texture up to powers
  of two (2048 × 1024: half of it unused). For editors and artists: sizes just under a power of
  two (1024 × 512 = 2 MB, 2048 × 1024 = 8 MB) waste nothing.
  **Picture sizes (the user, 2026-11-29):** stay close to vanilla (90 of 91 vanilla illustrations
  are 480 × 300; `credits_banner` 1360 × 440 is the one exception); assets no larger than 2 × the
  base size, exceptions for special cases. At 3440 × 1440 the game ran at UI scale 1.25 (dev log:
  a 2752 × 1152 UI screen), so a 480 × 300 picture shows as 600 × 375 screen pixels and 960 × 600
  is already 1.6 image pixels per screen pixel. Sizes are worked out in
  `docs/mockups/illustration-sizes.html` (the dialog at its measured geometry; load an image, pick a
  format, screen and asset size; it shows the crop, the texture, the waste and the sharpness).
  **Texture atlases (exploration, the user, 2026-11-29):** sizes from 1× to 2× vanilla, alone or
  packed (grid, 2 px gaps so smoothing doesn't pull in the neighbour; `.cache/sagalib96/atlas-calc.cjs`):

  | 16:10 size | × vanilla | alone | packed |
  |---|---|---|---|
  | 480 × 300 (vanilla) | 1.00 | 512 × 512, 1 MB, 45% waste | 6 in 1024², 0.67 MB each, 18% |
  | 510 × 319 | 1.06 | 512 × 512, 1 MB, 38% | 6 in 1024², 0.67 MB each, 7% |
  | 512 × 320 (the user's) | 1.07 | 512 × 512, 1 MB, 38% | only 3 in 1024² (the gaps), 53% |
  | 653 × 408 | 1.36 | 1024 × 512, 2 MB, 49% | 15 in 2048², 1.07 MB each, 5% |
  | 681 × 426 | 1.42 | 1024 × 512, 2 MB, 45% | 6 in 2048 × 1024, 1.33 MB each, 17% |
  | 768 × 480 (the user's) | 1.60 | 1024 × 512, 2 MB, 30% | 30% in any atlas up to 2048²; 12% in 4096 × 2048 |
  | 816 × 510 | 1.70 | 1024 × 512, 2 MB, 21% | 4 in 2048 × 1024, 2 MB each, 21%; 1% in 4096 × 2048 (20) |
  | 820 × 512 (the user's) | 1.71 | 1024 × 512, 2 MB, 20% | only 3 in 1024 × 2048 (the gaps), 40% |
  | 960 × 600 (the limit) | 2.00 | 1024², 4 MB, 45% | 3 in 1024 × 2048, 2.67 MB each, 18% |

  Found: **a size exactly at a power of two's half packs badly** (512 × 320, 820 × 512): the gaps
  push the second piece out. One or two pixels less (510 × 319, 816 × 510) fixes it. A full atlas
  saves a third or more; a half-empty one saves nothing, so atlases suit sets that fill them.
  Images with transparency (layers, figures) are mostly not packed (the user): their sizes should
  be chosen to be good alone (just under a power of two, e.g. 816 × 510 → 1024 × 512 at 21%).
  Other formats at 1×–2× their base: square 400 × 400 is 39% waste alone, 5% packed 25 in 2048²;
  portrait 320 × 480 packs to 12%; letterbox 960 × 412 stays at 25%; a banner capped at 960 wide
  (960 × 291) is 47% alone, 20% packed. Atlas pages: 2048 × 2048 is safe on any card; 4096 on most.
  **But most mods have 1–3 pictures (the user):** a full page is the exception, so the real question
  is the cheapest mix for a few (`.cache/sagalib96/atlas-few.cjs`: pages up to 2048 a side, pictures
  left alone where packing doesn't pay):

  | size | alone | 1 | 2 | 3 | 4 |
  |---|---|---|---|---|---|
  | 480 × 300 (vanilla) | 1 MB, 45% waste | 1 | 2 | **2** (3 on 512 × 1024) | 3 |
  | 653 × 408 | 2 MB, 49% | 2 | 4 | **4** (3 on 2048 × 512) | 6 |
  | 768 × 480 | 2 MB, 30% | 2 | 4 | 6 | 8 |
  | 816 × 510 | 2 MB, 21% | 2 | 4 | 6 | 8 |
  | 960 × 600 | 4 MB, 45% | 4 | 8 | **8** (3 on 1024 × 2048) | 12 |
  | 320 × 480 portrait | 1 MB, 41% | 1 | 2 | **2** (3 on 1024 × 512) | 3 |

  With pictures of one size, **packing never helps one or two** (two need a page twice the size
  of one texture: the same memory), **helps exactly in threes** (three on a page twice the size:
  a third saved), and **never helps sizes already efficient alone** (768 × 480, 816 × 510: under
  30% waste). So the size that is good alone decides; packing is a bonus for threes of sizes that
  waste about half alone. Mixed sizes could fill the strip a picture leaves in its own texture
  (816 × 510 leaves 208 × 512 in 1024 × 512: room for small props or 128 × 128 portraits).
  **Choosing the base size (the user's assumptions, 2026-11-29):** most pictures share the base
  aspect (16:10) and other aspects are one-offs; only opaque illustrations are packed, with each
  other, so no gaps are needed (shaders and transparency stay unpacked); a mod has few; first the
  base size, then the other aspects. Within the 960 × 600 limit 16:10 has only four distinct costs
  (`.cache/sagalib96/base-size.cjs`; every other size costs the same as the next one up with less
  detail). MB total and waste for 1–4 pictures, and image pixels per screen pixel in a 480 × 300 frame:

  | size | × vanilla | 1 | 2 | 3 | 4 | sharp at UI 1.0 / 1.25 / 2.0 |
  |---|---|---|---|---|---|---|
  | 512 × 320 | 1.07 | 1 (38%) | 2 (38%) | 2 (6%) packed | 3 (17%) | 1.07 / 0.85 / 0.53 |
  | 682 × 426 | 1.42 | 2 (45%) | 4 (45%) | 4 (17%) packed | 6 (26%) | 1.42 / 1.14 / 0.71 |
  | **819 × 512** | 1.71 | 2 (20%) | 4 (20%) | 6 (20%) | 8 (20%) | 1.71 / 1.36 / 0.85 |
  | 960 × 600 | 2.00 | 4 (45%) | 8 (45%) | 8 (18%) packed | 12 (27%) | 2.00 / 1.60 / 1.00 |

  **Decided (the user, 2026-11-29): the base illustration size is 819 × 512** (16:10, 1.71 ×
  vanilla, a 1024 × 512 texture, 2 MB, 20% waste alone or packed; sharp at UI 1.0 and 1.25).
  Base illustrations never need an atlas. Next: the other formats' aspect ratios and sizes
  (`.cache/sagalib96/format-sizes.cjs`; options per format, with nearby aspects that suit textures):

  | format (frame, UI) | aspect | best size | texture, MB, waste | sharp at UI 1.25 |
  |---|---|---|---|---|
  | B square (400 × 400) | 1:1 | 512 × 512 | 512², 1 MB, 0% | 1.02 |
  | C portrait (320 × 480) | 2:3 | 512 × 768 | 512 × 1024, 2 MB, 25% | 1.28 |
  | C alt. (300 × 480) | 5:8, the base turned | 512 × 819 | 512 × 1024, 2 MB, 20% | 1.37 |
  | D letterbox (480 × 206) | 2.33:1 | 959 × 411 | 1024 × 512, 2 MB, 25% | 1.60 |
  | D alt. (480 × 240) | 2:1 | 960 × 480 | 1024 × 512, 2 MB, 12% | 1.60 |
  | E banner (990 × 300) | 3.3:1 | 1689 × 511 | 2048 × 512, 4 MB, 18% | 1.36 (over 960 wide) |
  | E alt. (990 × 248) | 4:1 | 1021 × 255 / 1980 × 496 | 1 MB, 1% / 4 MB, 6% | 0.83 / 1.60 |
  | F column (480 × 550) | 0.87:1 | 893 × 1023 | 1024², 4 MB, 13% | 1.49 (446 × 511: 1 MB, 0.74) |
  | G strip (500 × 130) | 3.85:1 | 984 × 255 | 1024 × 256, 1 MB, 4% | 1.57 |
  | G alt. (500 × 125) | 4:1 | 1000 × 250 | 1024 × 256, 1 MB, 5% | 1.60 |

  Charts: `docs/mockups/aspect-charts.html` (the frames' footprint in the dialog; the files over the
  power-of-two grid; banner heights against text room). **The banner (the user, 2026-11-29):** at
  300 high it leaves about 4–5 lines of text even at UI 1.0 (seen in game). The text panel is 400
  UI high and a banner takes its height + 10; at about 18 UI px a line:

  | banner high | aspect | text lines | best file (texture, waste, sharp at UI 1.25) |
  |---|---|---|---|
  | 300 | 3.3:1 | 5 | 1689 × 511 (2048 × 512, 4 MB, 18%, 1.36) |
  | 248 | 4:1 | 7 | 1980 × 496 (2048 × 512, 4 MB, 6%, 1.60) |
  | 198 | 5:1 | 10 | 1280 × 256 (2048 × 256, 2 MB, 38%, 1.03) |
  | 165 | 6:1 | 12 | 1536 × 256 (2048 × 256, 2 MB, 25%, 1.24) |
  | 124 | 8:1 | 14 | 1980 × 248 (2048 × 256, 2 MB, 6%, 1.60) |

  Also seen: under a banner the picture column is empty (half the dialog's width unused); the
  text could widen into it, though a 990-wide line is long to read.

  **Pixel density (the user, 2026-11-29):** "waste" only counts empty texture, so a file can look
  efficient while spending far more pixels on its share of the screen than the base does. Density
  = image pixels per UI pixel of the frame (by area), with the base (819 × 512 in 480 × 300) = 1.00;
  memory cost = texture memory per UI pixel, same baseline. 1.37 is the ceiling (a file at the
  2 × frame limit). Calculator: `.cache/sagalib96/density.cjs`; table 4 in `aspect-charts.html`.

  | file | frame | detail | memory cost | at base density |
  |---|---|---|---|---|
  | A 819 × 512 | 480 × 300 | 1.00 | 1.00 | 819 × 512 (2 MB) |
  | B 512 × 512 | 400 × 400 | 0.56 | 0.45 | 683 × 683 (4 MB) |
  | C 2:3 512 × 768 | 320 × 480 | 0.88 | 0.94 | 546 × 819 (4 MB) |
  | C 5:8 512 × 819 | 300 × 480 | 1.00 | 1.00 | 512 × 819 (2 MB) |
  | D 2.33:1 959 × 411 | 480 × 206 | 1.37 | 1.46 | 820 × 351 (2 MB) |
  | D 2:1 960 × 480 | 480 × 240 | 1.37 | 1.25 | 819 × 410 (2 MB) |
  | E 3.3:1 1689 × 511 | 990 × 300 | 1.00 | 0.97 | 1691 × 512 (4 MB) |
  | E 4:1 1980 × 496 | 990 × 248 | 1.37 | 1.17 | 1689 × 423 (4 MB) |
  | E 4:1 1021 × 255 | 990 × 248 | 0.36 | 0.29 | 1692 × 423 (4 MB) |
  | E 6:1 1536 × 256 | 990 × 165 | 0.83 | 0.88 | 1689 × 282 (4 MB) |
  | E 8:1 1980 × 248 | 990 × 124 | 1.37 | 1.17 | 1689 × 212 (2 MB) |
  | F 893 × 1023 | 480 × 550 | 1.19 | 1.09 | 819 × 938 (4 MB) |
  | G 3.85:1 984 × 255 | 500 × 130 | 1.33 | 1.11 | 855 × 221 (1 MB) |
  | G 4:1 1000 × 250 | 500 × 125 | 1.37 | 1.15 | 853 × 213 (1 MB) |

  Reading: the "fill the texture" picks for D, E 4:1, E 8:1 and G carry 33–37% more detail than
  the base. Where the base-density size lands in the same texture, the extra detail is free in
  memory; it only costs where it pushes the file up a texture class. Square (0.56) and the 1 MB
  4:1 banner (0.36) are much softer than everything else.

  **Shortlist (the user, 2026-11-29).** Kept for in-game testing: A 819 × 512 (16:10), C 512 × 768
  (2:3) and 512 × 819 (5:8), E 1689 × 511 (3.3:1), 1980 × 496 (4:1) and 1536 × 256 (6:1),
  F 893 × 1023 (column), G 984 × 255 (3.85:1). Struck: B 512 × 512, both letterboxes (D), E 4:1 at
  1 MB, E 8:1, G 4:1. Formats that lost every size: B square and D letterbox; alternatives to look
  at: square in a 300 × 300 frame with 512 × 512 (detail 1.00, 1 MB, cost 0.80), or 800 × 800 in
  400 × 400 (1.37, 4 MB); letterbox as the base illustration cropped by SagaLib (no separate file),
  or dropped. Next: the user makes large source images to crop or scale; then test in game.
  **Decided (2026-11-29):** the square is tried in game at a 300 × 300 frame (512 × 512 file);
  the letterbox is dropped for now.

  **Run 8, size trial (d5), banners (2026-11-29):** all three "look fine". Lines of text that fit:
  300 high about 6 (5 readable: the top one sits in the scroller's shadow), 248 about 7–8, 165
  about 12, as estimated. Found: the text's scroll position was wrong after a banner changed the
  text panel's height (a shorter panel stopped mid-text; a taller one showed an over-scrolled gap).
  Cause: vanilla adds a rule's text before its script, so the game's scroll to the end aimed at the
  old height. Fixed: SF_Layout scrolls the text to its end after every resize (`game/TextScroll`:
  the text panel's scroller is a public ScrollPanelAPI child; its `scrollToBottom()` through
  MethodHandles; logs one line and does nothing if it's missing).

  **Run 9, banner layouts probe (d6), 2026-11-29 (1920 × 1080, UI 1.0):**
  - **`bannerText wide` works:** the text panel is 990 wide at offset 515 and the banner stays put.
    The option list stays at the text's left edge and does not get wider.
  - **Paragraphs keep the width they were added at.** The first "wide" pick wrapped its text at
    500: the game adds a rule's text before the script changes the layout. The second pick looked
    right only because the panel was still wide when the text came in. The other way round, wide
    paragraphs are cut off at the right when the panel narrows ("three c…"). Labels could be
    re-wrapped (`LabelAPI.autoSizeToWidth`), but the panel wouldn't restack them, so they'd overlap.
    **Fix, at export:** for a node whose layout changes the text's width, write the node's text as
    vanilla `AddText` lines after the layout commands. `AddText` does the token replacement and
    `OR` variants that the text column does. When leaving a wide layout for a narrower one, clear
    the text (`clearText` / `SF_ClearText`) or the wide paragraphs above are cut off. The demo now
    does this, with "Text across, but written before the layout" kept to show the problem.
  - **`bannerText right` works,** and the option list moves right with the text: the x offset
    moves the text, the options and the picture column together. So the options can't sit on the
    other side from the text.
  - **`SF_Cards … column` showed no cards:** "none of its options is in the dialog right now", yet
    the options were listed. The cards checked once, on their first frame, before the new options
    were in the list. Now they retry each frame for up to 2 s (dev mode logs how long it took).
  - **Run 10:** wide text now right from the first pick (AddText after the layout); right side as
    before. **Cards still none**, after waiting the full 2 s, so it isn't timing. The game's
    `hasOption` (`ui.newui.OoOO`) checks the same button → item map that `addOption` fills,
    comparing the data by identity or `equals`. So either the cards ask an option panel other than
    the one on screen, or its map is empty. Diagnostic added: dev mode logs the option panel
    (class@id, `hasOptions`, how many listed, yes/no per card option) when `SF_Cards` runs and when
    the cards give up. *(check: the log after (d6) 4)* Cards have never been seen in game yet
    (test (g) is unrun), so this may affect every card set.
  - **Run 10, clearing:** the banner's `clearText` works (earlier text gone, the rule's paragraph
    kept). `SF_ClearText` and `SF_ClearText all` + `AddText` left the panel looking empty. The text
    was read back (no log line), so the scroller had kept the old, long text's position. The banner
    case hid this because its layout change re-scrolls. Fixed: `SF_ClearText` updates the size and
    scrolls to the end after clearing. *(check (d6) 7–8)* Also seen: "Clearing the text" opened
    with its line cut off ("then cle…"), because it came right after the wide layout. That is the
    known wide-to-narrow limit; the demo row clears nothing, so it shows.
  - **Run 11:** the scroll fix didn't help. `SF_ClearText` and `all` + `AddText` were still empty,
    and after `SF_ClearText` plus four "add text" picks the text ran past the panel over the
    options. **Cause (bytecode of `ui.newui.String`):** the text panel's `clear()` builds a new
    scroller at the panel's ORIGINAL size (500 × 400, set in its constructor) and resizes the
    panel to it, ignoring the layout in force. Under the 165 banner (panel 225 tall) the text sat
    outside the visible part, and the 400-tall scroller hung over the options. Vanilla `ClearText`
    has the same problem under any custom layout. The banner's `clearText` worked only because its
    layout change came right after. **Fixed:** `SF_ClearText` puts the dialog's current layout back
    after clearing (the dialog's setters always resize), then adds the kept paragraph.
    *(check (d6) 3–4 and the overflow order)*
  - **Run 11, cards: the cause.** The diagnostic showed the option panel had all three options
    ("=yes") when the cards gave up. So the other check dropped them: the game's
    `optionHasConfirmDelegate` is a copy of `hasOption` (the same bytecode), true for every option
    there. **Fixed:** the check is gone. Story-point options can't be told apart through the API,
    so leaving them out is the author's job (Saga Forge knows which options are story options; E3's
    check). *(check (d6) 4–5 and (g))*
  - **Run 12: cards work** (first time any card set was seen in game): three cards under the
    right half of the 165 banner; "oh these are nice" (the user). Asked: cards without the normal
    options showing? The list can't be hidden, but the cards' own options can be taken out of it
    (a "replace" mode). **Decided (the user, 2026-11-29):** card-based interactions are one-off
    dialogs, not the norm, and the editor warns whoever sets one up. Next: explore what such card
    dialogs can offer (after the rest of (d6)).
  - **Run 12, rest of (d6):** clearing all passes. `SF_ClearText` keeps its paragraph under the
    banner, added text scrolls inside the panel (no overrun), `all` + `AddText` shows its line,
    the banner's `clearText` works, and the layout comes back. Text right + cards left works, but
    the cards reached 20 px into the text (a wrong offset). Fixed: the cards now start at the
    text's usual left edge and end a gap before the moved text. *(check (d6) 2 once more)*
- **Card game test (2026-11-30, the user: "a one off test", built as a separate demo):** "High
  card against the house" with the user's card template (`assets/Simple_card_deck_template_a85f6c53.jpg`,
  a 13 × 4 sheet; hearts and spades cut to 93 × 145 by `.cache/sagalib96/CardCut.java`, which
  also draws the card back). It builds the four suggestions from section 1c: replace mode on a
  card stage, hover detail and a locked card, a reveal, and a hover that changes the scene. Test
  (k). EditorScratchpadMod: `edi96cg_*` rows, `data/sagaforge/visuals/edi96cg_cards.json`,
  `graphics/sagalib96/cards/`.
  - **Run 13:** dealing worked, but the whole stage (banner and cards) was shifted left off the
    dialog. `hideTextPanel` makes the game re-centre the picture column, and the banner and cards
    are placed from it. Fixed: the stage no longer hides the text. It draws an opaque backdrop
    over it (the visual panel draws after the text, the same reason the backdrop format failed).
    The list showed only Fold, so replace mode works. *(check (k) again)*
  - **Run 14: the card game works end to end.** The stage stays in place. Hover lift and the
    detail line work. Results match the cards (Jack vs Four and Ace: lose; Queen vs Jack and Eight:
    win). Fold, the sleeve on and off, the ace beating three cards, and Leave all work. Found: a
    card's title didn't move with the card (dealt in, lifted), an oversight: the title is a UI
    element placed once. Fixed: it follows its card. Also widened the title room (two lines:
    "Ace of Spades" was cut). Rechecked: the titles lift with their cards. Then found: revealed
    names lost their first line under the card picture. Changing a one-line label to two lines
    grows its box upward (it is pinned at the bottom); the ace, laid out with two lines from the
    start, was fine. Fixed: a turned card gets a new title box. Rechecked in game: every revealed
    name shows in full at the ace's height ("Six of Hearts" on one line, "Five of Spades" on two).
  Also found: a vanilla portrait asked for by its path was labelled "already loaded by SagaLib"
  (another SagaLib feature had asked for it first, without checking the game's texture map). It
  was never unloaded or loaded twice; only the label was wrong. Fixed: every load checks the map.
- **Run 15 (2026-11-30): the rest of the demo, (d3) to (g).**
  - Passed: (d3) 8–9 (focus follows the mouse), (d6) 2 (the padding of wide text), (e) portraits
    (the broker on the right; the player in the text; no crash for the missing person), (f)
    animations ("great"), (g) 1–7 (option cards, cards in the text, the icon bar, pictures in
    option tooltips, option colours, the More... drawer, long lists).
  - (d4) loading: skipped (the user). Unloading is parked, so images stay loaded and the loading
    log isn't worth checking.
  - **Decided (the user):**
    - B Square at 300 x 300 is fine.
    - C Portrait: both 2:3 and 5:8 are acceptable, so both are offered.
    - E Banner: 300 high blocks too much text for normal dialog use. 248 is nice and will get
      some use. 165 isn't a great size, but it is probably the most useful with most dialog.
      Saga Forge offers 248 and 165, with 300 left out or marked for scenes with little text.
    - Long lists: the user prefers `SF_Pages` (Back on every page, Escape picks Back) to vanilla
      `PaginatedOptions`. Saga Forge offers `SF_Pages` as its list node; vanilla pages stay usable
      in rules.
  - Seen in the screenshots:
    - After a pick, cards shown in the text leave their empty frame behind in the text. A panel
      can't be taken out of the text, only blanked.
    - Earlier icon bars stay in the text history, one per pick.
    - The fifth icon (the gate) looked nearly black in every bar. Cause: the visual is 220 wide
      with a 24 px soft edge, and the soft edge didn't scale, so at icon size (about 52 px) it was
      nearly all fade. Fixed: the soft edge scales with the box like parallax and blur, and never
      takes more than a quarter of a side. Rechecked in game: it pulses.
  - (h) 2 (fonts, static, default) passed. **(h) 1 layouts, found:**
    - Wide pushed the text 500 off the left of the screen, and Custom 300: a wider text panel
      grows to the left (known since widenText, but the presets didn't allow for it).
    - The layouts couldn't follow each other, only after Default or leaving: the presets kept
      the last one's offset and picture ("same" = the current value).
    - Tall: the panel grows half up and half down, so with seven options the last one went below
      the screen at 1280 x 800. Cinema works.
    - Fixed: presets are whole layouts (every part from the default, the new value `base`);
      `wide` moves the x offset by its extra width so the text keeps its left edge; `SF_Layout
      text` without an x stays centred. The demo adds each layout's text after the layout
      (`AddText`) so it wraps at the new width, and Custom is 200 wider so the picture stays on a
      1280 screen. Tall stays as it is; the editor warns about many options with it.
      Rechecked in game: Wide, Focus, Tall and Cinema follow each other; each one's text wraps
      at its width (earlier wide paragraphs are cut off in a narrower layout, the known limit).
      The Custom option still said "300 wider" (renamed to 200). Custom then passed too: the
      text grew on both sides and the picture moved right, on screen.
  - **(i) exchange passed:** 3 scrip, five offers, cross-fading pictures; crates sold out after
    three lots; the Hound bought into the fleet; "Offers taken this visit: 13. Scrip left: 2.";
    sold out kept after save and load. Found: the arrow between cost and gain showed as "?" (the
    font has no →). Fixed: "Costs 10 × Supplies for 1 scrip".
  - **(i) document, found:** page 2 drew over page 1 (both texts on top of each other). A
    scrolling element sits inside a scroller, and removing the element left the scroller with
    the old page. Fixed: the scroller is removed too. The exchange's list had the same bug,
    hidden because its old and new rows were identical. Rechecked in game: pages 1 to 3 each
    show only their own text and picture; offers read "Costs 2 scrip for 20 × Supplies".
  - **(j) and other mods' markets (the user, 2026-11-30):** few mods will add content directly to
    UAF's own dialogs; the likely cases are a person reached on comms, or a bar event, at a
    UAF (or any other mod's) market. Both run inside that market's dialog, so the points to watch
    are the same: a node that changes the layout or picture must put the game's layout back
    (`SF_Layout default`) before returning to the market or bar menu, and the market's own picture
    must come back. Saga Forge's export does that on leaving a node; the editor should check it
    for comm and bar nodes in particular.
  - **(j) passed at New Aurora and the EVA-01 Star Fortress** ("seems fine", the user): the
    market's picture, text and options, the market screen, UAF's bar events (pictures, people,
    a ship offer) and leaving the bar all look as UAF has them. After leaving the bar the option
    list (eight options with the two dev ones) scrolled so option 1 sat under the text: the
    game's own list scrolling with many options, not SagaLib (nothing of ours runs there).
    Favonius: UAF's keycard shop (its own full-screen panel: tabs, bundles, officers, ships,
    miscellaneous) looks normal. **(j) done**; the whole demo has been played through.
  - **(k) 4 and 9 passed:** hovering the ace shows the red glow in the banner (locked and with
    the ace up the sleeve), so a card's hover can change the scene. The glow sat a little left of
    the bartender (the demo's layer position, "minor, fine"); moved to x 0.45, y 0.3. The card
    game is fully checked.
- **Run 7: depth of field "looks perfect" (the user).** Then the user's idea: drive the focus
  with the mouse, set up like the parallax (the officer on the right: mouse right = her in focus;
  the middle looks out of the windows: the dock; left: the bar). Built as `depthOfField.follow`
  points. Between points each part's blur cross-fades rather than the focus sweeping through the
  depths, so going from the dock to the officer doesn't bring the bar into focus on the way.
- **Blur as a shader (item 15, experiment):** of the three ways (pre-blurred copies cross-faded;
  several faint offset copies; a shader) the user chose to try a shader for depth of field. One
  pass reading the image directly (a 40-tap disk, alpha-weighted), so no off-screen buffer, which
  vanilla's UI doesn't use. Depth = parallax, so a scene with parallax gets depth of field from one
  setting. Fallback: drawn sharp with one log line. Pre-blurred copies stay the plan B (cheap at
  half or quarter size, since a blur hides the lost detail).
- **A card's pick prints the card's title** as the selected line (the option's own text can't be
  read through the API).

**Found in game:**
- **2026-11-28, first load of the demo (0.98a-RC8):** the game stopped while loading the rules:
  `Fatal: Multiple operators in string: [SF_Layout text = -310 = +310]`. The game's
  `Misc.tokenize` makes every unquoted `= < > ! +` an operator (a `-` only when no digit follows),
  and a command line may have none. So the prototype's `=` (keep) and `+300` (relative) could never
  be written in a rule (the #94 lab had `SF_Layout text +300 +100` too; it was never loaded).
  Fixed: `same`, `more300`, `less50` (and `-50`, `x1.5`) instead; quoted `"+300"` / `"="` still read.
  The unit tests now check every preset's words against that rule, and the demo checker
  (`.cache/sagalib96/check-demo.cjs`) runs the game's operator rule over every script and condition
  line. Saga Forge must write these words when it exports layouts (FORMATS.md already notes the
  rule for `SF_RunPlugin`'s quoted `"key=value"`).
- **2026-11-28, run 1, formats (0.98a-RC8, 1280 × 800 UI):**
  - **The dialog's geometry** (dev log): text panel 500 × 400 at offset 25, 80; the picture
    column's top-left at x 670, y 680 (UI y up), 10 px right of the text. A custom panel in the
    visual panel gets exactly the size asked for, hanging from that corner.
  - **A, B, C, D work.** B and C were drawn at the column's left edge, not centred: fixed
    (`align`, below).
  - **E (banner) failed:** `SF_Layout banner` moved the text and the picture off the bottom of the
    screen. Measured: the y offset moves the text **and** the picture column (a positive offset moves
    them up), and the text panel plus options are centred vertically, so a text panel d shorter
    moves its top down by d / 2. Fixed: height −d and y offset −d / 2 (d = banner + 10) moves the
    text's top down by d and keeps the options in place; the banner is drawn above the column, from
    the text's left edge to the column's right edge. **Run 2: works** (banner 990 × 300 from x 160; the text starts under it, the options stayed).
  - **F (column) showed nothing new:** `illustrations:gilead_shrine` "not found". It is commented out
    in vanilla's settings.json (`#"gilead_shrine": …`) and the demo's list of illustrations didn't skip comments: a demo bug,
    not SagaLib's (the logged error was right). The demo uses `gilead` now, and its checker reads only uncommented keys. *(check again)*
  - **G (strip) works.**
  - **Run 3:** F (column) works (from the column's top to about the dialog's bottom). `widenText`
    works: the picture column moved to x 830 and the text panel is 660 wide from the same left edge.
    The step's own paragraph still wraps at the old width: **a rule's text is added before its
    script runs**, so a layout change or a picture that widens the text shows from the next
    paragraph on (Saga Forge: say so in the node editor, or set the layout in the step before).
  - **Parallax and screen size (the user, after run 3):** at 1280 × 800 windowed the layered scene
    felt good; at 3440 × 1440 full screen it was much weaker. The mouse was measured against the
    whole screen (full shift only at the screen's edge), so a larger screen needed far more mouse
    travel. First fix: measured from the picture's centre, in UI pixels, reaching 1.5 × the
    picture's short side. **Run 4 (3440 × 1440):** stronger, but off-centre: the zone sat around the
    picture, off to the right, while the player's mouse is mostly on the options. The user chose
    three modes (visual key `parallaxMode`): `options` (default: rests on the middle of the
    options, reaches each edge of the dialog window), `window` (rests on the window's middle) and
    `motion` (mouse movement pushes the scene, it drifts back; `parallaxReturn` = seconds to
    half-way, default 1). Demo: More → Parallax modes. **Run 5 (3440 × 1440): all three modes
    work**; the zone and control feel better, but the motion between the depths felt off. The
    background moved against the layers (a pivot, as if the eye turned around a point in the
    room); the user asked for the moving-viewer feel: all depths the same way, the far ones least,
    the near ones most, not too much. Added `parallaxStyle`: `camera` (default) and `pivot` (the
    old way); the demo's bar now uses 4 / 8 / 14 (shipyard / bar / officer), the old feel stays as
    "The old feel, background the other way". *(check, (d2) step 7)*
  - **The background moved far more than its `parallax` sideways (run 6):** with camera style the
    shipyard still moved a lot. A bug: the background's parallax panned −1..1 across the region's
    whole slack, which for a cover fit includes the width cropped off a wider image. The 1376 × 768
    shipyard in a 480 × 300 box moved ~36 px sideways for a parallax of 4 (and 4 px up and down,
    which was right). So every earlier parallax impression (runs 4–5, pivot included) had a
    background moving ~9 × too much sideways. Fixed: the background moves by exactly its parallax
    in pixels, scaled with the box like the layers (`Shapes.shiftRegion`). *(check: (d2) again)*
  - **A line at a transparent layer's edge (run 5):** a thin vertical line showed at the officer
    layer's left edge over the bright window, most visible while it moved. Not the renderer: the
    image (background removed by a tool) kept a semi-transparent dark fringe on its edges (column 0
    alpha up to 137, mean 82; columns 1–2 and the top two rows too). Opaque pictures can't show
    this. Fixed in the demo's copy by clearing a 4 px edge band below alpha 200 and alpha < 6 noise
    (`.cache/sagalib96/CleanEdge.java`; the user's original untouched). **For Saga Forge:** when a
    transparent image is used as a layer, check its edges (any pixel with alpha between 1 and ~200
    in the outer few pixels) and offer to clean them.
  - **H (backdrop) doesn't work:** the darkened picture covered the text and options. The visual
    panel is drawn after them, and drawing in `renderBelow` made no difference; there is no public
    way to draw behind the text. Dropped from the formats (`format: backdrop` is reported as an
    error).
  - The game doesn't clip what a custom panel draws to the panel (the backdrop drew over the whole
    dialog), so pictures can go outside the column: banner, column, and the new `align: outer`.
  - **Asked by the user:** can the picture sit at the dialog's outer edge, and can the text take the
    room? Added `align` (center, outer, inner) and `widenText`. Run 2: B and C centre, `outer` works; `widenText` first made the text grow to the left (the text panel keeps its right edge and the picture column; the text reached the screen's left edge), so it now also moves the x offset right by the same amount. *(check again)*
  - **The demo:** the option column cuts an option's text at its first colon ("A Standard 16:10"
    showed as "A Standard 16"), and at 1280 × 800 only about 7 options fit. The demo's menus now have
    7 options at most and no colons; the checker flags both. Saga Forge should warn about both too.

## Saga Forge: the final list (drawn up 2026-11-30, after the demo)

Everything below worked in game (the table "Working version" and runs 1–15). Not offered: format
H (backdrop), cut-out shapes (parked), unloading (parked), banner 300 as a default. Tasked as four
editor tasks (they replace #95, which was drawn up before the demo):

**S1 Visuals page** (E1, E2, E6, the layered-scene checks) — **built in task #97 (2026-11-30)**: Saga Forge's
Visuals page, node actions and mock-up; in-game check in EditorScratchpadMod (Test 97) and Heliopolis
(Persea, Tyger's memory); see tools/saga-forge/docs/INGAME-CHECKS.md "Task #97".
- Formats A–G with the user's picks: square 300, portrait 2:3 and 5:8, banner 248 and 165 (300
  only marked "little text"), standard, column, strip (letterbox dropped for now, the user); `align`, `widenText`.
- Frames (rounded, soft, border, tint; fit), `person:` / `item:` / `ship:` references.
- Layers (depth order by parallax, full-frame layers sized by their parallax, transparent-edge
  check and clean on import), parallax mode and style, blur and depth of field (`follow` points).
- Animations; GIF to sprite sheet; size advice from the density table (POT, memory, 2× limit).
- Live preview in the dialog mock-up; `SF_Visual` / `SF_Show visual` / `SF_Layer` / `SF_Focus`
  as node actions.

**S2 Dialog node presentation** (E4, E7, E9, E10) — **built in task #98 (2026-12-03)**: a Dialog node's
Presentation section (layout, font, static, clear earlier text, visual again, prompt, sliders), the option
settings (colour, tooltip picture, drawer), the Action step "Clear the text", the export rules (AddText
after a width or font change, the game's layout and prompt back on every way out) and the checks; in-game
check in EditorScratchpadMod (Test 98, plus a comm and a bar at any market), **all passed 2026-12-03**; see tools/saga-forge/docs/INGAME-CHECKS.md "Task #98". Decided with the user: **SagaLib keeps a
visual already on screen** (`SF_Visual … restart` builds it afresh), answering the #97 note below; clearing
is a node setting plus an Action step, not a node of its own. Cards in the banner's empty column wait
for S3 (card sets on nodes): until then an extra script line `SF_Cards <set> column` does it.
- Layout picker (presets, custom size, font, static) with `SF_Layout default` on leaving, checked
  in particular for comm and bar nodes at other mods' markets.
- Banner options (height, `bannerText` column / wide / right, cards in the empty column) and the
  export rule: a node that changes the text's width writes its text as `AddText` after the layout.
- Clearing text: a clear node (`SF_ClearText` / `all`) and `clearText` on illustrations.
- Option tools: colours (`SetOptionColor`), the More… drawer, long lists as `SF_Pages` (the
  user's pick), pictures in option tooltips (`SF_OptionPicture`), prompt text, sliders.
- Checks: 7 options at most at 1280 × 800 (fewer with Tall), no colon in an option's text.
- Note from #97 (the clock, 2026-12-02; the user: this task will likely change much about how visuals
  transition as part of layouts): `SF_Visual` builds the visual afresh each time, so a node that loops
  back to itself restarts it; a hand or gauge then jumps to its new value instead of gliding. Today the
  author shows the visual once and makes the node they return to keep it (visual "keep"; the demo
  `edi_97c` does). Decide here whether `SF_Visual` should keep a visual already on screen (it would go
  on gliding, but an entrance or `first` reaction wouldn't replay), or the editor should do it (a node
  showing the visual already shown writes no `SF_Visual`), together with how visuals change between
  layouts.

**S3 Option cards and card dialogs** (E3, E11, 1c) — **built in task #99 (2026-12-04)**: a Dialog node's
Cards section (a set on the node, a card on each option), card dialogs (replace mode, stage, locked cards,
hover detail and scene, face-down cards with "+ Branch on the result"), the export into the visuals file and
the checks; E11 measures titles in the card title font, which is `orbitron12condensed` (TooltipMaker's
`setParaFontOrbitron`), as SagaLib lays them out. Test 99 (e) showed the game's paragraph label can't align lines one by one (it places the text as one block, wrapped 10 px inside each side), so SagaLib 1.5.0 now lays card titles out itself, one label a line: titleAlign (left / center / right), titlePad, detailAlign (FORMAT.md); the lines start at the top of their room (run 3: vertical placements dropped so a row's titles line up). The #96 game is
rebuilt in the editor as EditorScratchpadMod "Test 99" (its card set exports identical to `edi96cg_cards.json`);
in-game list: tools/saga-forge/docs/INGAME-CHECKS.md "Task #99".
- Cards and the icon bar on a node (right side by default; a warning when they go in the text,
  since they leave an empty frame there after a pick).
- Card dialogs as one-off nodes with warnings: replace mode, stage, locked cards (`requires`),
  hover detail and hover scene, face-down reveal with the result in memory.
- Checks: no story-point or disable-able options as cards, a Back/Leave option kept in the list,
  card text length (E11).

**S4 Menus page** (E5, E8) — **built in task #100 (2026-12-14)**: Saga Forge's Menus page (exchange:
currency, offers, stock; document: pages; the menu's own words; a preview drawn as SagaLib lays the menu
out, with "Try it"), the **Open menu** node (`SF_Menu <menu> <quest>_<node>_closed`; outputs "Took an
offer" on `$sagaforge_menu_taken > 0` and "Closed"; neither connected: the options stay), condition
templates for the visit and each offer's counter, Play (the menu over the dialog, offers taken through the
simulated cargo, Close fires what follows), checks, and translations: menus and card sets in the
translation file, translated card titles measured at their card's width (E11). SagaLib 1.5.0 got the
trigger argument and `labels` (the menu's own words, translatable). The #96 exchange and log are rebuilt
in the editor as EditorScratchpadMod "Test 100"; in-game list: tools/saga-forge/docs/INGAME-CHECKS.md "Task #100", **all passed 2026-12-14**.
- Exchange and document editors, "Open menu" with its "when closed" branch, Play mode support;
  translations of card, menu and page texts.

The notes below were the draft; each item points to its source.

- **Layered scenes (the user, 2026-11-28: the editor handles these, not the author):**
  - **Depth order:** layers listed back to front, with `parallax` growing towards the front
    under the default `camera` style; the editor orders and checks this (e.g. by a depth slider).
  - **Frame size:** a layer that covers the whole frame must be larger than the frame by its
    `parallax` on every side, or its edge shows when it moves; the editor sizes it (or warns).
  - **Transparent image check:** on import, look for a semi-transparent fringe in the outer few
    pixels (background-removal leftovers; the line seen in run 5) and offer to clean it
    (as `.cache/sagalib96/CleanEdge.java` does).
- E1 **Visuals page**: define shaped / animated visuals with a live preview (shape, soft edge,
  border, animation); export `data/sagaforge/visuals/*.json` and the content.csv rows.
- E2 **Dialog node pictures**: a visual as the node's picture (`SF_Visual`) and as an inline display
  (`SF_Show visual`); the dialog mock-up draws shapes and animates.
- E3 **Option cards**: "show options as cards" on a dialog node, with a picture, title and line per
  option; checks: no card for story-point options or options that can be disabled.
- E4 **Layouts**: a layout picker on dialog nodes (presets, custom sizes, font, static), shown in the
  mock-up; export `SF_Layout default` when the dialog leaves a node with a layout for content without
  one, and before handing back to the place's menu.
- E5 **Menus page**: exchange (currency, offers, stock) and document (pages) editors; an "Open menu"
  action with a "when closed" branch and conditions on `$sagaforge_menu_taken`; Play mode can open
  the menu and take offers.
- E6 **Export**: convert a GIF / animated image into a sprite sheet; warn about frame counts by video
  memory (above).
- E7 **Vanilla option tools not in the editor yet**: option colour (`SetOptionColor`), sliders
  (`AddSelector`), long option lists (`PaginatedOptions`), prompt text (`SetPromptText`).
- E8 **Translations** of card, menu and page texts (needs SagaLib keys too).
- E9 **Clearing text (the user, 2026-11-29):** a "clear" node of some kind (`SF_ClearText`, or
  `SF_ClearText all` when the node has no text of its own: the editor knows which), and a "clear
  the previous text" option on illustrations, since a new picture often changes how the text is
  shown anyway (`clearText`).
- E10 **Banner options:** height (the trial sizes 300 / 248 / 165), where the text goes under it
  (`bannerText` column / wide / right) and option cards in the empty side (`SF_Cards … column`);
  options, not defaults (the user). **Export rule (run 9):** a node whose layout changes the
  text's width writes its text as `AddText` after the layout commands, or the text wraps at the old
  width. Leaving a wide layout for a narrower one should clear the text (or warn), since wide
  paragraphs are cut off in a narrower panel.
- E11 **Card text length (the user, 2026-11-30, run 14):** a card's title has to fit its card:
  the card's width (`cardWidth`) and the title room (`textHeight`). At 104 px wide and 40 px of
  room, "Ace of Spades" and "Jack of Hearts" wrap onto two lines and just fit; a third line is cut
  off. The editor has to handle this, not just leave it to the author:
  - measure each title at the card's width in the game's font, and warn when it needs more lines
    than the title room holds (or offer to grow `textHeight`, or shrink the font/shorten the title);
  - check every possible title, not only the ones typed on the cards: in a reveal, the deck's
    titles replace the "Face down" text, so the longest deck title is the one that counts;
  - check the `detailLine` too (the card's title plus its tooltip text on one line under the
    cards), which is cut at the set's width;
  - check translations the same way once E8 exists, since they are often longer;
  - show the warning on the card set and on each card whose title is too long, with a preview at
    the real size.

## In-game test list (task #96 demo)

The easiest way to report: a screenshot after each step, plus a note where something looks wrong.
SagaLib's dev lines in starsector.log are read from the log directly. Menus have 7 options at most
(about 7 fit at 1280 × 800).

```
(a) The demo opens
  1. Enable SagaLib and EditorScratchpadMod (devMode on). New game or load; Ctrl+F9 > profile "67: go to Test Range 67".
  2. Dock at Waypoint 67 and pick "SagaLib 1.5 presentation demo".
  3. The station picture has rounded corners and a border; seven options, the sixth "More (options, layouts, menus)".
  4. Escape picks "Leave the demo": the station's normal menu and picture.

(b) Formats (option 1; every picture has a border)
  First page:
  1. A Standard: as vanilla (480 x 300).
  2. B Square: 300 x 300 from the column's top, centred in the column.
  3. C Portrait: 320 x 480, centred in the column.
  4. D Letterbox: wide and short, room under it.
  5. "More formats" opens the second page:
  6. C at the outer edge: the portrait's right edge where a standard picture's right edge is.
  7. C, text takes the room: the text is wider and reaches the portrait; the portrait at the outer edge.
  8. E Banner: a wide picture across the top over the text and picture columns; the text starts below it; the options stay where they were.
  9. F Column: a tall picture from the column's top to about the dialog's bottom.
  10. G Strip: the standard picture stays on the right and a wide strip appears in the text.

(c) Frames (option 2)
  1. Right: a square, rounded, bordered and blue-tinted picture.
  2. In the text, the tea house seven times: plain, rounded corners, soft edge, gold border, warm tint, rounded + border + tint, a wide picture shown whole with a border.
  3. Edges clean; nothing mirrored or upside down. No crash for the missing image (one log line).

(d) A layered scene (option 3)
  1. Right: the bar, a "LAYER" sign top left, a warm pulsing light, a flickering spotlight, the broker standing bottom right.
  2. Move the mouse around the screen: the layers shift by different amounts; the bar slightly the other way, no edge shows.
  3. "Change the speaker's expression": the face cross-fades to another.
  4. "Lights and sign off": light, spotlight and sign fade out. "Alarm light": a fast red pulse.
  5. "Everything back as it was": light, spotlight, sign and the first face return.
  6. "Show the scene in the text as well", then "Lights and sign off": both copies change.
  7. "Swap a layer that doesn't exist": nothing changes, no crash.
  8. Nothing of a layer draws outside the picture.

(d2) Parallax modes (option 6 "More", then "Parallax modes"; best at 3440 x 1440 full screen)
  1. A bar (the user's art): the shipyard through the windows, the bar, the officer standing on the right. With the mouse in the middle of the options it sits centred.
  2. Move the mouse to each edge of the dialog window: all three depths move the same way, the shipyard least, the bar more, the officer most; about as strongly on every side; no edge of the bar, no line at the officer's edge, and not her cut-off at the thighs ever shows.
  3. "Around the middle of the window": centred with the mouse in the window's middle; while picking an option it leans left and down.
  4. "By mouse movement": moving the mouse pushes the scene that way; when the mouse rests, the scene drifts back to the middle within a few seconds.
  5. "By mouse movement, slow return": the same, but it drifts back clearly slower.
  6. Hover "The officer, portrait format": her portrait in the tooltip. Pick it: the same scene 320 x 480 with rounded corners, the officer full height.
  7. "The old feel, background the other way": the shipyard moves against the bar and the officer, stronger. Compare with step 2 and say which feels right.
  8. Say which mode feels best as the default.

(d3) Depth of field, a blur shader (option 6 "More", then "Depth of field (shader)")
  1. The bar scene: the officer sharp, the bar a little soft, the shipyard softer. No dark halo around the officer; the parallax still works.
  2. "Focus on the bar": over a second the room sharpens, the officer and the shipyard soften a little.
  3. "Focus on the shipyard": the shipyard sharp, the officer the softest.
  4. "Slow focus pull, shipyard to officer": the focus jumps to the shipyard and travels to the officer over three seconds, smoothly.
  5. "Depth of field off": everything sharpens over a second. Then "Focus on the officer": the blur comes back.
  6. Smooth frame rate throughout; no flicker, stripes or grain in the blurred parts; nothing else on screen changed (the text, options, the game's UI).
  7. If the scene shows sharp throughout: send starsector.log (the shader reports why).
  8. "Focus follows the mouse": with the mouse in the middle of the options the dock through the windows is sharp; move right towards the window's edge: the officer sharpens and the dock softens (the bar doesn't come into focus on the way); move left: the bar sharpens. The parallax moves as before.
  9. Pick "Focus on the officer": the focus stops following and glides to her.

(d4) Loading (devMode on)
  1. Open Depth of field (shader): the log line "visuals (dev): edi96_dof shown" lists three images "not loaded: loaded in ... ms" the first time, "already loaded (by SagaLib, 0 ms)" after that, also after undocking and docking again (unloading is parked: images stay loaded).
  2. Open the layered scene (option 3), pick "Change the speaker's expression": the vanilla portrait is "already loaded (by the game, 0 ms)".

(d5) Size trial (option 6 "More", then "Size trial"; the bar picture cut to every shortlisted size)
  1. A Standard: the bar picture fills the picture column, sharp, border on all four sides.
  2. B Square: 300 x 300, centred at the top of the picture column; it looks as sharp as A. Note whether 300 feels too small.
  3. C Portrait 2 by 3 and then C Portrait 5 by 8: both centred in the column; 5 by 8 is a little narrower (300 against 320). Note which shape you prefer and whether 2 by 3 looks softer.
  4. F Column: the bottle wall runs from the column's top to about the dialog's bottom, with no stretching.
  5. Banners and strip, then E Banner 300 high: the bar crowd across the top; count the text lines that show before the text scrolls (expected about 5).
  6. E Banner 248 high: count the lines (expected about 7).
  7. E Banner 165 high: count the lines (expected about 12). Note which banner height reads best and whether the banner still looks good that thin.
  8. G Strip: the balconies as a strip in the text, the standard picture on the right.
  9. Back to the first page and the menus: after each banner, the text and options are back in their normal places.
  10. Scroll check: pick E 165, then E 300, then E 165 again, then Back to the first page: each time the text ends at its last line (no stop mid-text, no empty gap below it).

(d6) Banner layouts and clearing text (Size trial, "Banners and strip", then "Banner layouts and clearing text (probe)"; devMode on, the log lines "SF_Visual (dev): ... text panel ... at offset ..." record each layout)
  1. The probe opens with the 165 banner as usual: text in its own column, the right half under the banner empty.
  2. Text across the banner's width: the text runs the banner's whole width the first time too (it is now added after the layout); the banner hasn't moved. Run 9: works; the option list stays left and keeps its width.
  2b. Text across, but written before the layout: the new text wraps at about half the width (the known limit, kept to show why the text goes after the layout).
  3. Text on the right side: the text sits under the right half of the banner; the banner hasn't moved. Note where the option list goes.
  4. Option cards in the empty column: three picture cards (Wide text, Text right, Clearing) under the right half of the banner, beside the text; clicking "Wide text" does the same as option 1.
  5. Text on the right, option cards on the left: the text on the right, the cards in the left half. Note where the option list goes.
  6. Clearing the text, then "Add some text to clear" two or three times.
  7. SF_ClearText: everything above is gone; only the paragraph "SF_ClearText ran after this paragraph was added..." is left.
  8. Add some text again, then SF_ClearText all: only the line "SF_ClearText all cleared everything..." is left (the rule's own line "You should not see this line" is gone).
  9. Add some text again, then "A banner that clears the text": the earlier text is gone, the paragraph "The banner cleared the earlier text..." is left, and the banner shows.
  10. Back to the banner layouts, then back to the banners: the text and options are back in their usual places each time.

(e) Portraits (option 4)
  1. Right: the broker's portrait (Cal, or Callie with a female character), rounded, bordered.
  2. In the text: your own portrait with a border. No crash for the person that doesn't exist.

(f) Animations (option 5)
  1. Right: 1..8 twice a second, upright, TOP at the top right (mirrored or upside down = wrong).
  2. In the text: radar sweep, slow pan and zoom, cross-fading city views, pulsing gate, small sheet 1..8..1.
  3. "Show the pan in the picture panel": it runs on the right. A minute open: no stutter.

(g) The player's options (More > The player's options)
  1. Option cards: Smuggler, Pilgrim, Engineer (animated), no fourth. Hover brightens the border; click Pilgrim: "You picked the pilgrim".
  2. Pick again, press 1: the smuggler line. "Show the cards in the text instead": click one. After a pick the cards on the right disappear.
  3. Icon bar: five icons just above the options (supplies, fuel, a Hound, the broker, the gate). Hover: name and text under the bar. Click: "You picked ...".
  4. Pictures in option tooltips: hover each; supplies icon under "Supplies keep the fleet running."; the broker; a Hound under its text; the pulsing gate (animated inside the tooltip?); the bar.
  5. Option colours: grey, red, green, light blue lines.
  6. More... drawer: More... (grey) opens three questions and "Back (fewer questions)"; Escape there closes it.
  7. Long lists: vanilla pages show crates 1-5 with Previous (greyed) / Next, no Back until a crate is picked; SF_Pages shows 3 a page with Back on every page, Escape picks Back.

(h) Layouts and fonts (More > Layouts and fonts)
  1. Pick the layouts one after another, without Default in between: Wide (no picture; the text keeps its left edge and runs across), Focus (text in the middle), Tall (the options move down a little), Cinema (short band, picture shown), Custom size (the text 200 wider on both sides, the picture 100 further right, still on screen). Each one's line wraps at its own width.
  2. "Fonts, static and default": Orbitron, Victor, small; comm static flickers; Default puts everything back.
  3. Back, then "Leave the demo": normal menu, picture and layout.

(i) Exchange and document (More > Exchange and document)
  1. Exchange: "You are given 3 scrip", full-screen panel with cross-fading pictures and five offers.
  2. Ration crates (2 scrip): balance 1, "(2 left)", "Gained 20 supplies" behind. Hound: "Not enough scrip".
  3. Hand in supplies until you can buy the Hound; buy it: in your fleet, button "Sold out". Harpoon pods with too little fuel: "Missing items".
  4. Escape: "Offers taken this visit: N. Scrip left: M." Reopen, save/load, reopen: kept.
  5. Document: page 1 with the broker's portrait and your name; Next / arrow keys; Previous greyed on page 1, Next on page 3; Escape: "You put the log away."

(j) Other mods
  Ctrl+F9 profiles "(j) ..." (EditorScratchpadMod) move the fleet next to each market; dock there.
  1. UAF: New Aurora, Lunamun, the EVA-01 Star Fortress, Favonius: each opens with its usual picture, text and options; the market screens work.
  2. Vanilla: Jangala, Chicomoztoc, Sindria: the same.
  3. No SagaLib errors in starsector.log while docking.

(k) Card game test (a separate demo: the station's option "SagaLib card game test"; devMode on)
  1. Open it: the bar banner (165 high), the bartender's line, and the options Deal a hand, Slip an ace up your sleeve, Leave the table. Escape leaves.
  2. Deal a hand: a dark stage covers the text (the dialog does not move) and four cards are dealt in one by one, sliding up across the width under the banner: three face down (blue backs) and the Ace of Spades, dimmed. The option list shows only Fold.
  3. Hover each face-down card: it lifts a little, its outline brightens, and the line under the cards reads "Face down: Pick a card. The highest of the three wins."
  4. Hover the dimmed ace: no lift; the line reads "Ace of Spades: you'd need an ace up your sleeve first" in red, and a red glow appears on the bartender's face in the banner (he noticed); moving away removes the glow. Clicking it plays the refusal sound and nothing else.
  5. Click a face-down card: it turns over (squeezes to an edge and opens on its face) and its title changes to the card's name; half a second later the other two turn over, then the two you didn't pick dim.
  6. About two seconds after the pick the text comes back with "Your card: <name>." and "The house turns over <name> and <name>.", the result line (win: a glass on the house; lose: better luck; tie: a draw) and the first menu again. The log line "SF_Cards edi96cg_hand (dev): picked ..." gives the values and the result; check it matches the cards.
  7. Deal a few more hands: the cards differ each time (shuffled), and wins, losses and ties match the cards.
  8. Fold during a hand: the text comes back with "You push the cards back across the table." and the first menu.
  9. Slip an ace up your sleeve (the menu now offers Put the ace back), then Deal a hand: the ace is bright, lifts on hover, and hovering it still shows the red glow on the bartender.
  10. Play the ace: the three face-down cards turn over and dim, then "Your card: Ace of Spades." and the bartender's line about not remembering dealing that one; the ace is gone from your sleeve (the menu offers Slip an ace again).
  11. Leave the table: the station's menu again, with the game's own picture.
```

## Dynamic visuals (prototype, 2026-12-01, mods\CardTableLab)

The user's extreme case (a mock-up of a poker table: two players' portraits, names and chips, their
cards, the pot, the board): how far a visual can follow the game. Decided with the user:
- The **game is a plugin** (the mod's Java): a dialog node shows the table; an option runs a Plugin
  node that plays the round and writes the board's state into memory; the visual shows that memory.
  The editor does what is normal; randomness and rules stay in the plugin.
- **Text** in three ways: (a) the game's own labels for most things, fixed or from memory; (b)
  LazyLib's fonts when the mod requires LazyLib (any size); (c) text baked into an image by the
  editor (per language: translations are the editor's), tabled for Images.
- **Fonts**: the game's for now; a font is a key or a path, so a mod's own .fnt can come later
  unchanged.
- Show conditions: the forms of rules.csv's memory conditions only; "or" is the plugin's job (a flag).
- Card changes: fade, flip (a card turning over) and slide in.

Built (FORMAT.md "Dynamic visuals"): text layers, `{$key:format}` in texts and image references,
image sets, `show`, `change`, `rotation`, `flip`; a visual looks at memory five times a second. The
table: Texas Hold'em simplified (automatic dealer, no blinds, ante 10, fixed limit 20/40, 4 bets a
round, a seat needs 490 chips so there are no side pots), you and two random NPCs.

To find in game (the limits; results go here):
- the game's labels drawn inside a visual: placement, colour, fade, clipping (a scissor box), and
  whether they follow the OpenGL rotation and scale; how a font scaled to another size looks;
- LazyLib's renderer next to them (the "to match" line);
- text changing while shown (the clock): flicker, jumps, cost;
- cards flipping and sliding with parallax on; rotated, clipped layers;
- frame time with the table's 25 layers (dev mode FPS).

```
Dynamic visuals (CardTableLab)
  1. Enable SagaLib, CardTableLab (and LazyLib for step 9); devMode on. Load a save or start a new game: Felt is in hyperspace between Corvus and Valhalla (it is added to existing saves).
  2. Dock at The Green Table: the option "Sit down at the card table"; the room picture with rounded corners.
  3. Buy in: 1,000 credits go; the table banner shows: the bar, two NPC seats in the top corners (each one visual, ctl_seat, shown twice with args: portrait with the cards beside it, then name, "1,000 chips" in gold and an empty action line centred under them), their two cards face down and fanned (tilted), the pot 30 with "PREFLOP" beside it, "to match: 0", and at the bottom centre your two cards (tilted), your best hand and "990 chips, <your name>".
  4. Both NPC portraits have a thin border in your UI colour; the right NPC's portrait is mirrored (its border too); nothing pokes out of the banner (rotated cards are clipped at its edge). The tilted cards' edges are smooth, not stair-stepped.
  5. In the text: "Your hand" strip with your two cards (tilted, no corner cut off), your best hand (a pair, or empty) and your chips; options "Check" / "Bet 20" / Fold / the clock (the labels come from memory). After a few moves the strip has scrolled away, but your cards stay on the banner.
  6. Check or bet: the NPCs' lines appear in the text ("Mara: raises to 40."); on the banner their action lines and chips change (a quick fade), the pot grows.
  7. The flop: three board cards slide in from above; the turn and river one each; the street label follows (FLOP, TURN, RIVER). Your best hand on the banner follows ("two pair, ...").
  8. An NPC folds: its cards flip away and "FOLDED" shows over them in red, tilted, outlined.
  9. "to match" (LazyLib's fonts where LazyLib is on): sharp at its size; compare with the pot line (the game's label). Without LazyLib it is drawn by the game's labels (starsector.log says so once).
  10. The showdown: the NPCs still in turn their cards over (a flip each); "WINNER" over the winner's portrait, the result in gold under the pot (in place of "to match"); your chips change.
  11. Next hand: the banner is shown fresh, the text cleared; Cash out returns your chips as credits.
  12. (test) Start the clock: "clock 1, 2, 3..." counts on the banner, left of the pot, while you wait (no choice made); stop it again. Note any flicker or jump.
  13. Text quality: "Your hand" in the strip is insignia 25 scaled up to 30; the pot (orbitron 24 bold), names (insignia 17) and chips (15) are drawn at their files' own sizes. Does the scaled one look soft? Screenshot.
  14. Move the mouse: the banner's background moves a little (parallax 3); the texts and cards stay put.
  15. starsector.log (devMode): "visuals (dev): ctl_table text layer ...: game renderer, ..." lines, "ctl_seat shown inside ctl_table" lines, no image or font errors; note the FPS shown at the top right during a hand.
```

### Nested visuals, bars and icons (2026-12-01, EditorScratchpadMod `edich_*`)

Built (FORMAT.md "Nested visuals", "Bars and icons"): a layer showing another visual with args,
format `free`, gauges (bar, icon row) with cut-out shapes, borders, colour/gradient/image fills,
image icons. The test is the user's character-card mock-up: the officer picture with a status panel
(name, a health bar filled with an image, hearts as shapes, stars as images). Open questions:

- the heart's border at its top dip and bottom tip (the border is mitred, capped at 3 × its width);
- how a tilted nested visual looks (its own layers aren't clipped to its box while turned);
- whether the gauges' one-pixel smoothing is enough at 25 px icons;
- the stencil buffer (one dev line in the log): if the screen has one, whole visuals could fill curved shapes later.

Played 2026-12-01 (steps 2–10):
- Card, bar glide, hearts and stars: as planned ("slides smooth"). Values above the max or below 0
  show as full or empty; memory itself isn't capped (vanilla's `++` has no limit). That is the job
  of whatever sets the value (a plugin, or a rule's condition); noted for the editor.
- The heart's points overlapped (the user: "like square ends on points overlapping"). Cause: the
  classic heart curve has a cusp at its top dip, and a border moved in from a cusp crosses itself.
  Fixed: the heart is two round lobes and straight sides (the dip opens about 90°, the tip about
  80°), and a moved outline can't fold back on itself any more; a test checks heart, star, pill,
  circle and diamond at 27 × 25 with a 3 px border. Not yet seen in game.
- The strip's sides were cut and the tilted Rival overlapped Ilse's panel: the strip is about 480
  wide and the test layout was too wide. Rearranged (portrait, panel, Rival side by side).
- **The screen has 8 stencil bits** (1920 × 1080, the user's PC): masks into curved shapes are
  possible. That could later let a whole visual fill a curved gauge, and clip the layers of a turned
  nested visual to its own box.
- The free visual on its own: refused, one log line, as planned.
- Retest after the fixes (same day): the user, "everything looks fine": the rebuilt hearts are
  clean, the strip fits (portrait, panel, tilted Rival side by side, nothing cut). Passed.

### Monster battle (2026-12-01, EditorScratchpadMod `edimb_*`)

The user's test idea: a one-on-one monster battle (their chibi art: the front view is the enemy,
the back view ours; a generated arena). The game is the scratchpad's plugin
`lastai.scratchpad.MonsterBattle` (its first jar: `bash build.sh` in the mod); everything on
screen reads `$global.edimb_*`. Built for it in SagaLib: **reactions** (shake, flash, bump, pop,
enter) and **delays** on changes and reactions, so the enemy's answer plays after your move though
the plugin works out the whole turn at once; bars coloured by value (`gradient: "value"`). Found
while building: layers couldn't be smaller than 16 px, and `"change": "none"` was refused (both fixed).
Open questions: does the timing read well (your move, then the enemy's at about 1 s); does the
flash read as a hit; how does a nested status panel look sliding in.

Played 2026-12-01: the user, "works great, the animations and battle numbers are great". Passed.
The user called all of these explorations (dynamic visuals, nested visuals, bars and icons,
reactions) successes; next is the editor side.

```
Monster battle (EditorScratchpadMod)
  1. Close the game first if it runs (SagaLib's new jar goes in then; the scratchpad now has a jar of its own). Enable SagaLib and EditorScratchpadMod; devMode on. Dock at the Test Range 67 station with the demos.
  2. The option "Monster battle (test)": a banner (300 high) with a dusk arena; your monster (back view) slides in from the left onto the near platform, the enemy (front view) from the right onto the far one; a moment later the two status panels slide in (enemy top left, yours bottom right): name, Lv, a green HP bar, HP numbers, mend diamonds. The text: "A Wild/Feral/Stray/Rogue Capelet (level N) blocks the way."
  3. Strike: your monster lunges towards the enemy at once; about 0.25 s later the enemy shakes and flashes, a yellow "-N" (or MISS) rises over it and fades, and its HP bar glides down. About 1 s after your move the enemy answers (if it attacks: it lunges, then you shake and flash, "-N" over you, your bar glides).
  4. As a bar empties its colour moves from green through yellow to red (one colour over the whole bar).
  5. Charge: a blue glow pulses behind your monster; the option now reads "Release the blast!"; picking it releases a stronger hit and the glow goes.
  6. Guard: a pale blue bubble with a border around your monster; an enemy hit says "(guarded)" and does about half. The bubble stays until your next move. The enemy may guard (a bubble around it, from its turn on) or charge (an orange glow).
  7. Mend: a green "+N" rises over your monster at once; one mend diamond empties; the option says how many are left. With none left: "No mends left." and the enemy doesn't act.
  8. Win: the enemy fades out after its last hit; options Battle again / Leave. Battle again: the text clears, a new enemy slides in, the panels slide in again, the bars are full.
  9. Lose: your monster fades out a moment after the enemy's hit; Try again / Leave. Run: back to the station's options.
  10. Look closely: the status panels' rounded borders, the pill bars and the diamonds are smooth; the HP numbers change when the bar starts to move (not before).
  11. starsector.log (devMode): no errors from SagaLib or lastai.scratchpad; SF_RunPlugin lines with the results (your_turn, won, lost).
```

```
Nested visuals, bars and icons (EditorScratchpadMod)
  1. Enable SagaLib and EditorScratchpadMod; devMode on. Go to Test Range 67 and dock at the station with the demos.
  2. The option "Character card (nested visuals, bars, icons)": the officer in a portrait card (rounded, border); at the bottom the status panel: "Cmdr. Ilse Varga" right-aligned, a health bar (rounded, dark blue border, a striped blue fill growing from the right, white for the empty part, about 72% full), 5 hearts (3 full in pink on the right, 2 empty outlines on the left), 4 gold stars.
  3. Health to 25: the bar glides down (about half a second) and nothing else moves. Health to 100: it glides up and is full.
  4. One more heart / one heart less: the hearts fill and empty from the right. Hearts to 2.5: the middle heart is half full (cut straight down its middle).
  5. More, then One star less: the leftmost full star turns into the empty-star image; one more: back. Past 4 nothing more shows (max 4).
  6. Look closely (screenshot at 100% and zoomed): the heart outlines and the bar's rounded ends are smooth, not stair-stepped; the heart's border at its top dip and bottom tip looks right (not a thick blob).
  7. (More) Show the panel in the text: a strip with the portrait, the same panel (height 110, the name "Ilse (72 hp)" from memory in an arg), and a smaller tilted "Rival" panel (35 hp, 1.5 hearts, 2 of 5 stars) on the right. Back, change health again: the strip's panel follows too.
  8. The tilted Rival panel: its bar, hearts and stars turn with it; nothing of it pokes out of the strip.
  9. (More) Show a free-size visual on its own: nothing appears; starsector.log has one SF_Visual line saying format free goes inside another visual.
  10. starsector.log (devMode): "edich_status text layer name" lines (a nested visual without pictures of its own has no "shown inside" line); one line "the screen has N stencil bits"; no errors. Note N.
```
