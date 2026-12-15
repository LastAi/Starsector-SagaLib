# Changelog

## 1.5.0 (2026-12-14)

- **0.98.5a-RC10** joins the checked game versions (no "not one SagaLib was checked against" warning
  there): Heliopolis and Vanguard Compact loaded and played without errors on RC10 (release check, #101).
- **Shared plugins: another mod's plugin, visuals and images** (Saga Forge, 2026-12-14): a visual may
  carry `modsWith` / `modsWithout` / `modsAny`; when they don't hold with the mods enabled now it is
  left out with one info line (`skipped visual …`), so a visual that nests an optional mod's visual
  (or shows its image set) gives no nesting error when that mod is off (`Content.Source.modEnabled`,
  ContentTests.visualWithModsWithSkippedWhenModOff). FORMAT.md "Shared plugins": running another mod's
  plugin, guarding an optional one, its keys belonging to its mod, and the `data/sagaforge/plugins.json`
  description Saga Forge exports for other mods' editors.
- **`SF_Visual save`** (in game, Saga Forge Test 101): saves the place's picture before a conversation
  shows its own (a ShowImageVisual), once until `SF_Visual restore`. Before, SagaLib saved at its first
  panel, by then the conversation's own picture, so the way out put that back (at a different size)
  instead of the place's.
- **Pictures no longer resized by SF_Layout** (in game, Test 101 run 2: the station's picture came back
  nearly 4:3): the game's `showVisualPanel` resizes the picture on screen to a fixed panel size, and
  `SF_Layout default` (every node entry and exit of a conversation with layouts) and SagaLib's panels
  called it every time. Now it is called only to undo SagaLib's own hide (`ui.Placement.hide` /
  `showIfHidden`), and a SagaLib panel never resizes the picture it just saved.
- **Menus from quests, and their words translatable** (Saga Forge task #100): `SF_Menu <menu> [trigger]`
  takes the trigger to fire on closing (Saga Forge's Open menu node gives each opening its own, so one
  menu opened from two places goes on from each); a menu's `labels` replace its own words (Close,
  Previous / Next, "Page {page} of {pages}", "You have {amount} {currency}", the offer line, the buttons
  and their reasons), so a translation translates them like its other texts (PresentationTests.menuLabels,
  TranslationTests.menusAndCardSetsAreTranslated; menus and card sets added to the shared `test/textkeys.json`).
- **Document pages that give and act** (Saga Forge task #100, the user's pirate-log scenario): a page's `gift`
  (blueprints as vanilla's blueprint items, items, ships, credits; with a button on the page or on first
  read) and `read` steps (the world events' quiet ops, run the first time the page is shown), each once per
  playthrough, remembered in `$global.sagaforge_menu_<menu>_<page>_gift` / `_read`. Quiet ops can now print
  into a dialog's text (`QuietRunner.run(…, text)`); `GameEffects.blueprint` (PresentationTests.documentPagesGiveAndAct).
  Exchange offers sell blueprints too: an offer's `blueprints` (the same `kind:id` entries), named in its
  line, the blueprint's icon when it has no picture; `Exchange.Wallet.addBlueprint` (PresentationTests.exchangeTakesPaysAndRunsOut).
- **Card titles aligned** (Saga Forge task #99, after in-game test 99 (e)): the game's paragraph label
  centres a multi-line title only as a block (its lines all start at the block's left edge) and wraps it
  a few px inside each side, so a card set's titles are now laid out by SagaLib, one label a line
  (`core/TextWrap`): wrapped with the font's own measure to the title box less `titlePad` (default 4),
  each line `titleAlign` left / center / right, starting at the top of their room (a row's titles all start
  on one line; a title too long runs down past the card); `detailAlign` for the detail line. Centred by
  default, with real centred lines and a little more width. Falls back to the old paragraph (one log line) if a game version's
  labels can't be placed one by one. (The game measures a glyph as its xoffset plus its xadvance, about
  1 px a letter more than the advances alone: "Ace of Spades" is 98 and wraps on a 104-px card.)
- **`SF_Visual restore`** (Saga Forge task #99, in game: leaving a card table left its banner over the
  station's menu): SagaLib saves the dialog's picture before its first visual or cards in the visual
  panel (`saveCurrentVisual`, as vanilla's bar events do), and `SF_Visual restore` puts it back.

For Starsector **0.98a and 0.98.5a**. Format 1, all additive: content without the new keys behaves
exactly as with 1.4. Dialog presentation, from the research task "new in-game dialog layouts and
menus" (#94) and its working version (#96); findings in `docs/PRESENTATION.md`, contract in
`docs/FORMAT.md` ("Presentation"), in-game demo in EditorScratchpadMod. **The in-game demo run is
still open** (task #96's test list in `docs/PRESENTATION.md`).

- **`SF_Layout tall` grows upward** (Saga Forge #98, in game): the text panel grows into the room above the dialog and the options stay where the game puts them (before, +150 centred pushed them down 75, off a 1280 × 800 screen with 7 options). It grows up to 150, less on small screens (100 at 800 high, 84 at 768).
- **`SF_Visual` keeps a visual already on screen** (Saga Forge #98, the user's pick of the #97 clock note): when the visual panel shows that visual now (the newest placed there, drawn in the last 0.15 s), it isn't built again, so a node that loops back to it keeps its clock, layer swaps, focus and gliding hands; its layout (banner, `bannerText`, `widenText`) is set again and its `clearText` doesn't run. New word `restart` (`SF_Visual <id> restart`) builds it afresh. Inline visuals are always new.
- **Pivots, turning and growing from memory, dial hands and faces at an angle** (Saga Forge #97, "the clock"; core.Pose, PoseTests): image layers get an `origin` (the point they sit on, turn and grow around), `turn` and `grow` read from memory and gliding over `ease` seconds the `turnWay` round (short, clockwise, counter, exact). New layer type `hand`: an image turned by value / max of a dial (`start`, `sweep`, `points`). `plane` lays a layer on a face seen at an angle (its 12 and 3 o'clock), so a hand follows the face's ellipse and is foreshortened with it. Drawing only: no extra texture memory.
- **`SF_Add <key> <amount> [min <n>] [max <n>]`** (Saga Forge #97, from the character card test: hearts went past 5 and below 0): adds to a number in memory and keeps it between limits (core.AddOp; ValueTests.adding). It reads the key as written (in game: an unset key was turned into "" by the usual argument reading, so nothing was added).
- **Whole numbers read "2", not "2.0", in exported texts** (core.WholeNumbers, in TextTokens; in game: "Hearts: 2.0"). Rules keep numbers as floats; a `$global.x` / `$player.x` … token whose value is whole is written as the number before the game fills the rest. 2.5, text and unset keys are left to the game (ValueTests.wholeNumbers).
- **Dynamic visuals** (prototype, CardTableLab): text layers (the game's labels, or LazyLib's fonts
  where it is enabled; fonts by key or path, alignment, shadow, outline), memory in texts and image
  references (`{$key:format}`), image sets (`set:<id>/<key>`), layers that show only while conditions
  hold, changes when memory changes (fade, flip like a card, slide in), rotation, and flipped images.
  A visual follows memory while shown. Rotated images have smoothed (anti-aliased) edges; an empty
  text draws nothing, and a layer that fails doesn't stop the others.
- **Nested visuals**: a layer can show another visual (`"type": "visual"`) with `args` it reads as
  `$arg.<name>`, so one visual (a seat, a status panel) is used in many places. New format `free`
  (any width × height) for visuals that only go inside others. At most 2 deep; load errors for
  unknown visuals and loops.
- **Bars and icon rows** (`"type": "bar"`, `"icons"`): a value and max from memory, cut-out shapes
  (rounded, pill, circle, star, heart, ...) with borders, filled with a colour, a gradient or an
  image, the empty part a colour, an image or nothing; the fill glides when the value changes.
- Image layers can have a `border`.
- **Reactions** on layers (`react`): shake, flash, bump (a lunge), pop (a damage number that rises
  and fades) and enter, played when a memory value changes or when the visual appears, with a
  delay. Changes can wait too (`change.delay`), so one side's answer plays after the other's.
- Bars: `gradient: "value"` colours the whole fill by how full it is (green to red).
- Fixed: `"change": "none"` (the short form) was refused; layers can be smaller than 16 pixels.
- **Views**: an image reference ending in `#x,y,w,h` shows only that rectangle of the image (in
  visuals, layers and cards; sheet animations, fit, parallax and blur work inside it). Saga Forge
  writes its crops this way: crops share one texture, move without a new file, and a part of the
  game's own illustration shows without a copy.
- **Visuals** (`data/sagaforge/visuals/*.json`, content.csv type `visuals`): named illustrations
  in a **format**: standard, square (300 × 300, where a 512 × 512 file matches a standard picture's
  sharpness), portrait 2:3, letterbox, a banner across the dialog's top (the text moves down; its
  height can be set, e.g. 248 or 165 for more text room; after any layout change the text scrolls
  to its end at the new size; `bannerText` puts the text under a banner across its whole width or
  on the picture column's side, and `SF_Cards <set> column` puts option cards in the side the text
  leaves empty), the picture column's full height, or a
  strip in the text; narrower pictures
  align centred, at the outer edge or by the text, and `widenText` gives the text their room (the mock-up's backdrop behind the text doesn't work in game and was dropped). **Frames** on any format: rounded corners, soft edge, border,
  tint; fit cover / contain / stretch (the soft edge scales with the picture's size and takes at most a quarter of a side). **Layers**: transparent images over the background with
  position, anchor, scale, opacity, normal or additive blending, their own animation and parallax
  with the mouse (`parallaxMode`: around the options, the default; around the window's middle; or
  by mouse movement, drifting back over `parallaxReturn` seconds; `parallaxStyle` camera, the
  default, moves the background with the layers, pivot against them). **Animations**: frames, sprite sheet, pan and zoom, slideshow, pulse. `SF_Visual
  <id> [visual|text]` and `SF_Show visual <id>`.
- **`SF_Layer <visual> <layer> <image|visual|hide|show|reset> [<seconds>]`**: swaps one layer of a
  visual on screen, cross-faded (an expression, a light).
- **Blur and depth of field** (experimental): `blur` on a visual or layer, `depthOfField` (the
  layers' parallax is their depth; blur grows with the distance from the focus; `follow` points let
  the mouse drive the focus, the same way it drives the parallax) and
  **`SF_Focus <visual> <layer|background|depth|mouse|off> [<seconds>]`** for focus pulls. A GLSL shader;
  drawn sharp, with one log line, where shaders don't work.
- **Images**: an image the game already has is never loaded again (the game's texture map is
  checked); in dev mode each visual reports its images' load times. Images stay loaded for the
  session, as the game's own do (unloading was built, measured and parked: `docs/parked/unloading`).
- **Image references** `person:<id>` (a person's portrait as it is now; `person:player`),
  `item:<id>` (a commodity's or special item's icon) and `ship:<id>` (a hull's sprite).
- **The prototype's cut-out shapes are gone** (circle, hexagon, …: parked in
  `docs/parked/cutout-shapes/`); the key `shape` is reported as an error.
- **Option cards** (card sets in the visuals files, `SF_Cards <set> [visual|text]`): the dialog's
  options as clickable picture cards, or as an **icon bar** (`style: icons`) just above the option
  list; the option list stays as it is, a click goes through the dialog plugin like a click on the
  option.
- **`SF_OptionPicture <option> <image|visual> [<w> [<h>]]`**: a picture in an option's tooltip
  (an icon, a portrait, a ship, an animated visual).
- **`SF_Pages`**: vanilla's `PaginatedOptions` with a number per page, options on every page (Back)
  and an Escape option. Option colours (`SetOptionColor`) and a "More…" drawer stay plain rules.
- **Layouts** (`SF_Layout`): presets (wide, focus, tall, cinema, banner), text panel size and offset relative
  to the dialog's default (`more300`, `less50`, `x1.5`, `same`, `base`: words, since the game's rules refuse
  an unquoted `+` or `=` in a command line; presets are whole layouts and can follow each other,
  `wide` keeps the text's left edge, `text` without an x stays centred), panels shown/hidden, the text font, comm static;
  `default` restores.
- **Card dialogs and games** (card sets): `replace` (the cards stand in for their options; the
  list keeps the rest), a card stage (`SF_Cards <set> stage`: the cards across a banner, over the
  text), cards dealt in one by one, lift on hover, a detail line, locked cards (`requires`), a
  hover that changes the scene (`hover`: a layer of a visual), and face-down cards from a shuffled
  deck that turn over when picked (`reveal`; the outcome to memory: value, title, win/lose/tie).
  Also fixed: no card showed at all (the game's `optionHasConfirmDelegate` answers true for every
  option, so every card was dropped as a story-point option).
- **`SF_ClearText [all]`**: clears the dialog's text but keeps the rule's own text (vanilla's
  `ClearText` in a rule wipes that rule's text too, since the text comes before the script); a
  visual's `clearText` does the same when it is shown.
- **Menus** (`data/sagaforge/menus/*.json`, content.csv type `menu`, `SF_Menu <id>`): a full-screen
  exchange (credits, an item or a `$global` number as currency; item costs, items, ships, redeem
  offers, stock) or document reader over the dialog; closing fires `<id>_closed` with
  `$sagaforge_menu_taken`.

Fixes (no separate 1.4.1: they ship with 1.5.0). The MagicLib fix passed its in-game check on
0.98.5a-RC5 with MagicLib 1.6.1 (2026-11-28; Saga Forge `docs/INGAME-CHECKS.md`, "Task #88"); the
scatter fix isn't checked in game (no content uses it since Heliopolis dropped that criterion):

- **`SF_StartBounty` works with MagicLib 1.5.8 and later** (task #88). MagicLib 1.5.8 changed
  `ActiveBounty.acceptBounty` (its credit argument is gone; the credits are worked out when the bounty
  is created), so a SagaLib built against 1.5.6 threw `NoSuchMethodError` when a quest started a
  bounty under a current MagicLib. SagaLib now looks up whichever form the installed MagicLib has
  (`core/BountyAccept`), so one jar works with old and new MagicLib; with MagicLib 1.5.8 or later (by
  its mod version) only the new form is used, and the first accept logs which form. Checked against MagicLib 1.5.6
  and 1.6.1 (bounties and achievements). `build.sh` builds the MagicLib bridge against the newest
  `MagicLib*` folder and says which; the other jars of a bridge come from that same folder.
- **A scatter with "Within / Farther than N light-years" no longer crashes at new game** (task #84).
  With no quest giver these measure from the player fleet, which doesn't exist yet when a new game's
  scatters are placed; such a criterion is now skipped with a warning in starsector.log.

## 1.4.0 (2026-11-24)

For Starsector **0.98a and 0.98.5a**. Format 1, all additive: content without the new keys behaves
exactly as with 1.3. Built for Saga Forge tasks #75, #77, #79 (plugins, one-name characters) and #67
(fights, quiet ops, encounter outcomes, hails, mixed fleets, versions by gender or setting). In-game
checks on 0.98a-RC8 (Saga Forge `docs/INGAME-CHECKS.md`): #75 passed in vanilla, with
Industrial.Evolution and with AoTD ToT (2026-11-19); #77 and #79 passed. **Released as a
pre-release:** #67's checks ("Task #67", (a)–(n)) are still open.

- **Encounter outcome actions** (Saga Forge #67 U46): an encounter file's `outcomes` may carry
  `defeatedActions` / `avoidedActions` (quiet ops, as progress stages), run by its `defeated` /
  `avoided` trigger (`SF_enc_<id>_defeated` / `_avoided`, a quiet trigger like `SF_event_`). When an
  encounter has its own trigger and a quest lists it too, **both** fire now, the encounter's first
  (before, the encounter's own replaced the quest's).
- **Fleets that hail and let go** (Saga Forge #67 U43): `SF_Despawn` without an encounter id
  despawns the fleet the dialog is with (a comm dialog's "let them go"). Encounter flags (hostile,
  aggressive, allow and prevent disengage) are set with the reason `sagaforge`
  (`Misc.setFlagWithReason`), so rules can lift them per reason, and a fleet that withdraws clears its
  block on leaving.
- **Mixed fleets** (Saga Forge #67 U40): an explicit fleet's `randomPoints` adds ships drawn by vanilla's
  FleetFactoryV3 for that many points (scaled by `sizeScale` like fleet points), and any fleet's
  `extras` (`[{"chance": 0.3, "pick": "all" | n, "ships": ["variant" | {"variant", "weight"}]}]`) may
  add ships at each spawn: a group joins with its chance and adds all its ships or n drawn by weight.
- **Versions by the player's gender** (Saga Forge #67 U37): `settingsWith: ["player_gender=FEMALE"]`
  (or `MALE`). The player's gender is recorded once per save, when the game starts (before versions
  are chosen), and never changes; a person, quest, encounter, system, event scheduler or pool can
  have a version for a male or a female player (a female John Starsector for a female captain).
- **Commodity targets** (docs/FORMAT.md, "Commodity targets"): a random target with the pick
  `commodity`, a commodity at a market, through vanilla's `pickCommodity()`. 13 new criteria
  (`cm…`: not personnel, legal / illegal, tags, base price, and yes/no only for production,
  shortage and surplus, plus "at least N in stock"); `commodity.which` = the 18 vanilla goods
  (default), any economy commodity, or a list; `commodity.amount` in economy units (× the
  commodity's `econUnit` when picked, optionally × the market's size) or cargo units.
- Stored with the market's facts: `_commodity`, `_commodityId`, `_amount`, `_basePrice`, `_value`
  (whole numbers).
- **`SF_TargetCommodity <quest> <var> has|take|give|credits [mult]`**: the cargo check, taking or
  giving the goods, and credits as a multiple of base price × amount.
- A reward's **`targetCredits`** (`{"var", "mult"}`): credits for a commodity target's goods.
- A scatter with the pick `commodity` is a load error.
- **AoTD Vaults of Knowledge research** (task #77; docs/FORMAT.md, "Vaults of Knowledge research"):
  a fourth optional bridge, `src-optional/vok` (`VokBridge`, compiled against VoK 5.0.7's `Vok.jar`;
  build.sh says "built vok"). **`SF_GrantResearch <techId>`** gives the player's faction a tech as
  researched (VoK's own `research_tech` steps, a "Research completed" line in the dialog);
  **`SF_HasResearch <techId> [faction]`** asks VoK. Without VoK granting does nothing (logged once)
  and the condition is false. The dev menu's Mods page shows the bridge's state.
- build.sh: `JAR_OUT` builds the jar elsewhere (tests), and a **jdeps step** fails the build when a
  class outside `src-optional` names another mod's class.
- **Plugins: a content mod's own Java** (task #79; docs/FORMAT.md, "Plugins"): the stable API
  `lastai.sagalib.api.SagaPlugin` (`String run(SagaPluginContext ctx, Map<String,String> args)`) and
  `SagaPluginContext` (quest and node ids, rule id, the dialog and memory map, `addText`).
  **`SF_RunPlugin <className> ["quest=<q>" "node=<n>"] ["key=value" …]`** (each pair quoted: the game refuses an unquoted `=` in a command line at load) creates the class fresh each call
  (vanilla's `getInstanceOfScript`), runs it, and stores its result in `$global.<q>_<n>_result`
  (`$sagaforge_plugin_result` without quest and node). A missing class, a class that isn't a plugin
  or an exception in it logs one error line and counts as no result; the game keeps running.
  Golden case `test/golden/plugins.json`.
- **One-name characters** (task #79; docs/FORMAT.md, "One-name characters"): a person file's
  `"oneName": true` keeps the one name in the last-name slot. For any one-name active person (first
  name blank, last name not: any mod's) the new token generator `OneNameTokens` fills
  `$personFirstName` and `$PersonFirstName` with the one name, where vanilla leaves them empty; it is
  registered in `onGameLoad`, after vanilla's, so its value wins. A one-name person's blank
  `$<id>_firstName` phrase falls back to the one name. Golden case `test/golden/names.json`.
- **Fights** (Saga Forge #67 U3; docs/FORMAT.md, "Fights"): **`SF_Fight <quest> <node>`** fights the
  fleet of the quest's new optional `fights` entry in the open dialog, the way vanilla's salvage
  defenders are fought (vanilla's fleet-interaction plugin with SalvageDefenderInteraction's config,
  no Omega / derelict AI-core extras), then fires the fight's `won` trigger (a win; no rule: back to
  the place's menu) or `left` trigger (left or lost; no rule: the dialog closes) in the same dialog.
  A damaged fleet the player left is kept for 10 days under the place's
  `$sagaforge_fight_<quest>_<node>` (new saved script class `lastai.sagalib.game.FightFleetScript`).
  `fleet` has an encounter's fleet shape (shared parser `EncounterDef.parseFleet`, shared builder
  `EncounterManager.build`); a win counts a named fleet's defeats and may retire its captain.
  `size: "template"` with `variants` is read as `explicit` (encounters too).
- **Quiet ops** (Saga Forge #67 U12; docs/FORMAT.md, "Quiet ops"): a world event entry's
  `start` / `end` and a progress stage's or outcome's `actions` may be an op list (`set`, `unset`,
  `credits`, `item`, `rep`, `spawn`, `despawn`, `placeEntity`, `removeEntity`, `startQuest`,
  `storyPoints`, `xp`, `progress`, `plugin`). SagaLib runs it itself, without the dialog that
  flashed open and shut, through the same methods as the rule commands; gains and losses show as
  vanilla campaign messages. Without the list the trigger fires in a dialog as before. A failing op
  is logged and the others run. `Memory` got `set(key, value, days)`.
- **Versions by a setting fixed at new game** (Saga Forge #67 U18; docs/FORMAT.md, "Versions by
  installed mods" and "Mod settings"): a version's **`settingsWith: ["<id>=<value>"]`** needs that
  value of one of the content mods' LunaLib settings, compared with the value **recorded when the
  game started**: `$global.sagaforge_setting_<fieldID>` (text: `true`, `Hard`, `5`), written once
  per save for every value field (at a new game before versions are chosen; on the first load of a
  save from before 1.4, with the values then) and never changed, so a change in LunaLib's menu later
  doesn't switch the save's versions (`$global.<fieldID>` still follows the menu). Inside SagaLib the
  need is the token `setting:<id>=<value>`, so the stored choice reads e.g.
  `mod1+setting:sfa_hard=true` and a quest gets `$global.sfv_<quest>_setting_<id>_<value>`.
  Specificity counts `settingsWith`. An entry without `=` or with `+` is a load error and that
  version never applies; a setting no content mod has (nothing recorded) never holds, logged once.
  The limit of 6 mods per item becomes at most 64 combinations once setting values are named. Dev
  menu › Mod settings shows each value at the start of the game. Golden case `versions.json` has
  steps `recordSettings` (a new `Settings.record`).

## 1.3.0 (2026-11-19)

For Starsector **0.98a and 0.98.5a**. Format 1, all additive (docs/FORMAT.md, "Other mods and mod
conditions"): content without the new keys behaves exactly as with 1.2. Tested in game on 0.98a
(Saga Forge `docs/INGAME-CHECKS.md`, "Task #60", "Task #64", "Task #59" and "Task #61", 2026-11-17/18;
"Task #70", 2026-11-18; "Task #69", 2026-11-19).

- **The mod's list of other mods** (`data/sagaforge/mods.json`, type `mods`): required, optional
  and incompatible mods, with reasons.
- **The start record**: the first time SagaLib sees a content mod in a save, it records which of
  its optional and incompatible mods are enabled. Every mod condition uses it: a mod counts only
  if it was enabled when the game started and still is.
- **`SF_HasMod <id…>`** (all of them count) and **`SF_HasAnyMod <id…>`** (one does): rule
  commands, and conditions in phrase cases, `requires` and pool entries.
- **`modsWith` / `modsWithout` / `modsAny`** on quests, people, systems and their entities,
  encounters, roaming fleets, event schedulers, progress events, pools, scatter, starting
  relations and scripted faction changes. A skipped item logs one info line per game.
- **Notices**: an incompatible mod enabled, or an optional mod added or removed since the save
  started: a log warning on every load and a one-time dialog per save and change.
- **Scripted faction change `hideFromIntelTab`** (`FactionAPI.setShowInIntelTab(false)`), for a
  faction that only matters with an optional mod.
- **Dev menu › Mods**: each content mod's list, its start record and what is enabled now, and
  everything skipped for its mod conditions, with why.
- A person listed in a market's `people` is no longer created there when their own conditions
  don't hold.
- **Versions by installed mods** (docs/FORMAT.md, "Versions by installed mods"; task #64): a
  quest, person, system, encounter, pool, event scheduler, progress event, scatter or
  `factions.json` may have `versions`: fields changed when some optional mods count. Each item's
  version is chosen once per save from the start record (`$global.sagaforge_ver_<kind>_<id>`;
  quests also set `$global.sfv_<quest>_<mod>`) and never switches. Every combination is parsed at
  load (at most 6 mods per item). Golden case `test/golden/versions.json`.
- **text.json versions**: item names, descriptions, icons and prices follow the mods enabled at
  startup.
- **Faction setters** (scripted changes): `set` the display names, logo, crest, secondary colour
  and doctrine fields; `add` known ships, weapons and fighters; `add` / `remove` illegal
  commodities; `showInIntelTab`. Ops and paths are checked at load (also `remove`'s lists).
- **Sector snapshot** (dev mode): Dev menu › Write sector snapshot writes the sector's systems,
  places, markets and people to `saves/common/sagaforge_snapshot.json.data` for Saga Forge.
- **Dev menu › Versions**: each versioned item, the mods it mentions and its version in this game.
- **MagicLib bounties from quests** (docs/FORMAT.md, "MagicLib bounties"; task #59): the first
  optional bridge (`src-optional/magiclib`, checked against MagicLib 1.5.6), loaded only when
  MagicLib is enabled; SagaLib still needs nothing but the game. **`SF_StartBounty <bounty>`**: the
  player takes a MagicLib bounty, as if accepted on its board. **`SF_BountyState <bounty> <state…>`**:
  `unavailable`, `offered`, `active`, `succeeded`, `failed`, `expired`, `dismissed` or `ended`,
  read from MagicLib's own memory keys. Without MagicLib every bounty is unavailable and starting
  one only logs why. Dev menu › Mods says whether the bridge is ready. Golden case
  `test/golden/bounties.json`.
- **Waiting for a MagicLib bounty's end** (quest `bountyWaits`; task #69): while the quest is at
  the step before a Wait node, SagaLib watches the bounty's memory keys and fires
  `<quest>_<node>_succeeded` / `_failed` / `_expired` / `_dismissed` in its own dialog, also when
  the bounty ended before the quest got there. Works for any mod's bounty, no MagicLib class.
  Golden case `test/golden/bountywait.json`.
- **Quest-ended keys**: `$global.sagaforge_success_<quest>` / `$global.sagaforge_fail_<quest>`
  (true/false), set when a quest ends (and on load for quests that ended before), for what can't
  test the state string, such as MagicLib's bounty triggers.
- **Places a quest needs, markets changing owner** (docs/FORMAT.md, same title; task #61; no
  bridge, works with Nexerelin's invasions):
  - **A quest isn't offered or started while a place or person it needs doesn't exist** (its
    contact, `$id ==` in its start conditions, stage markers, Arrive places): logged once.
  - **`ownerChange`** on quests: the owners of their markets are remembered at the start and
    compared once a day; `keep`, `fail` or `stage` (with a trigger), always with
    `$global.<quest>_ownerChanged` and `$global.<quest>_newOwner`.
  - **`protectFromInvasion`** on markets: `$nex_uninvadable` in the market's memory.
  - **Dev menu › Change a market's owner**.
  - Golden case `test/golden/places.json`.
- **Presence by the market's owner** (docs/FORMAT.md, "Presence"; task #70): a person's
  `presence` (`faction`, `atLeast` a RepLevel or `notHostile`, optional `elsewhere`) makes them
  present only while their market's owner gets on with that faction. Checked once a day, on load
  and after the dev menu's owner or relation change, so a new owner, a war or peace all count:
  `$global.sagaforge_away_<person>` true/false, their comm-directory entry hidden while away
  (`setHidden`, save-safe), listed at `elsewhere` if set, their quests not offered (logged once).
  - **`SF_FactionRep <factionA> <factionB> <level>`**: a condition between two factions (either may
    be `$faction.id`), for dialog, Branch cases, phrase cases and `requires`.
  - **Dev menu › War or peace** for presence people's market owners and factions.
  - Golden case `test/golden/presence.json`.
- **Mod settings (LunaLib)** (docs/FORMAT.md, "Mod settings (LunaLib)"; task #62): a content mod's
  `data/config/LunaSettings.csv` (content.csv type `settings`) is read without LunaLib, and every
  value field (Boolean, Int, Double, Radio, String) becomes `$global.<fieldID>` on every load: its
  default, or the player's value from LunaLib's menu through the second optional bridge
  (`src-optional/lunalib`, checked against LunaLib 2.0.5), loaded only when LunaLib is enabled. A
  change saved in the menu during a campaign applies at once. Values are shared by every save;
  nothing is saved by SagaLib.
  - **`creditsScale`** on a reward and **`fleet.sizeScale`** on an encounter (`size: fp`): scale by a
    setting (`per`, or `factors` by value), clamped to 0..100; credits rounded, a fleet keeps at
    least 1 point.
  - **Dev menu › Mod settings**: each value now, LunaLib or default, and the bridge's status.
- **Starting relations left to Nexerelin** (docs/FORMAT.md, "Factions runtime"; task #63):
  `factions.json` may list `nexerelin` factions, whose relations the mod also ships in a Nexerelin
  faction config. With Nexerelin enabled (and the config file really in the mod), SagaLib leaves
  their relations without mod conditions to Nexerelin, which applies them in both sectors and
  randomizes them only when the player asks; SagaLib no longer overwrites them (its new-game hook runs
  after Nexerelin's). Relations with mod conditions, and everything without Nexerelin, are set as
  before.
  - Golden case `test/golden/settings.json`.
- **Nexerelin quest skip** (docs/FORMAT.md, "Nexerelin quest skip"; task #65): the third optional
  bridge (`src-optional/nexerelin`, checked against Nexerelin 0.12.2d), **`SagaQuestSkipPlugin`**,
  named as the plugin of the quest chains a content mod writes into
  `data/config/exerelin/questSkip.json`, so only Nexerelin loads it. Nexerelin sets a skipped quest's
  memory flags only through a plugin; this one also gives the skipped ending's rewards after the new
  game's time pass (a quest's new **`skip`** section: `rewards`, `unhide`), once, and sets
  **`$global.sagaforge_skipped_<quest>`**.
- **MagicLib achievements** (docs/FORMAT.md, "MagicLib achievements"; task #65):
  **`SF_Achievement <id>`** unlocks an achievement of an enabled mod's `magic_achievements.csv`
  through the MagicLib bridge (`MagicAchievementsBridge`), with MagicLib's notice in the dialog.
  Without MagicLib (or with its achievements turned off) it does nothing and logs why once.
- **A quest's own icon is loaded** before the game draws it (the intel list, the dialog's journal
  lines): the game only draws loaded textures and nothing loaded a mod's own icon file. A file that
  can't be loaded is logged once and falls back to the giver's portrait (or the default icon).

## 1.2.0 (2026-11-17)

For Starsector **0.98a and 0.98.5a** (one jar; the release has a zip for each, differing only in
`mod_info.json` `gameVersion`). Includes 1.1.0, which wasn't released on its own. Every part was
tested in game on 0.98.5a with throwaway test mods (Saga Forge `docs/INGAME-CHECKS.md`, Phases 7–8).


Format 1, with a new content type and command (docs/FORMAT.md, "Pools"). Content without them
behaves exactly as with 1.1.

- **Random pools** (`data/sagaforge/pools/<id>.json`, type `pool`) and **`SF_RollPool`**: pick
  one entry by weight (or nothing), with conditions and limits (once per playthrough or per
  object, cooldown days, at most N times). Stable: the same object and pool give the same pick
  after a reload. In dev mode a test profile can force a pick.
- `core/Pools.java`: the picker every later random feature uses (loot, random encounters,
  scatter), pure and tested; the editor's Play mode rolls exactly the same numbers (golden case).
- **Random targets** (quest `targets`): a system, planet, entity or market picked with vanilla's
  own `HubMissionWithSearch` (56 of its require/prefer criteria) when the quest is offered (or
  starts); nothing found = not offered. The pick and its name, system, distance and faction are
  in `$global` memory. Stage markers, arrivals and entity flags can name the target; new condition
  **`SF_IsTarget <quest> <var>`**.
- **At the target**: details for conditions (decivilised, ruins and their size, themes, black
  hole, hostile, …), a **person** at a picked colony (vanilla's `findOrCreatePerson`), and
  **`SF_SpawnAtTarget`** (vanilla's mission spawning: a cache, probe or derelict near the target,
  removed when the quest ends). Encounters can spawn at a target; `SF_IsTarget` also takes
  `person` and `spawned`; a system target is marked by its centre.
- **Phase 7e**: encounter pools (random encounters through vanilla's `EncounterManager`, at its
  encounter points), salvage `loot` and `defenders` on system entities, `protectFromDeciv` on
  markets, `$global.sagaforge_deciv_<market>` when a colony decivilises, and **scatter** (objects
  placed at new game, or in an existing save, in places picked with vanilla's search).
- **Progress events** (`data/sagaforge/progress/<id>.json`, type `progress`): vanilla's event bar
  (BaseEventIntel) for a mod's own event: start conditions, monthly factors, stages that run rules
  (`SF_progress_<event>_<stage>`, or a random outcome's), repeat or end; **`SF_Progress`** adds
  one-time points. Saved classes SagaProgressEvent, SagaMonthlyFactor, SagaOneTimeFactor, SagaStage.
  Their stage actions run quietly, like world events'. docs/FORMAT.md "Progress events".
- **Roaming fleets**: `spawn.when: "roaming"` sends an encounter's fleet from `at` to `to` (and back)
  on vanilla's routes, every `days` on average, at most `max` at once; a real fleet only near the
  player (`SagaRouteSpawner`, a saved class). docs/FORMAT.md "Roaming fleets".
- **World events**: event schedulers (`data/sagaforge/events/<id>.json`, type `events`) keep
  between min and max of their events running, start one by weighted pick (the pool picker:
  conditions, once, max, cooldown) every interval, end it after its days; start and end run the
  rules on `SF_event_<event>_start` / `_end`; an optional news item in the intel screen
  (`SagaNewsIntel`, a saved class). State in global memory. docs/FORMAT.md "World events".
- **Translations**: a translation mod ships one CSV (content type `translation`) that replaces
  the mod's texts at runtime: dialog through tokens (`$sft-<rule>-<part>-`, new token generator
  TextTokens, texts in `data/sagaforge/text.json`, type `strings`), quest/people/system texts
  before they are read, item names and descriptions on application load, faction names and the
  names the save keeps (systems, places, markets) on every load. Lines made for an older original
  are skipped (fingerprints). docs/FORMAT.md "Translations".
- Fixed: phrase texts with a literal `$` or `\` broke or lost characters (the game uses token
  values as regex replacements); values are quoted now.
- Quest rewards can roll drop groups (`loot`), with vanilla's salvage roller and "Gained" lines.
- Planets can keep their ruins unexplored (`ruinsUnexplored`) in a system with a colony, which
  vanilla otherwise marks explored at new game.
- **Fix:** new systems are cleared of hyperspace's storm clouds around them, as vanilla's own systems
  are (its sector generator runs before mods build theirs); systems an older SagaLib built are
  cleared once on the next load.
- **Fix:** a quest fleet beaten but not destroyed breaks off and leaves instead of chasing the player.
- Dev tools: a test profile's `startAt` also works from the Ctrl+F9 dev menu mid-game (it moved
  the fleet only at a new game before); the menu closes after the move. Test mods use it to take
  the player to their testing area.

Tested: 94 Java tests and the golden cases (including `pools.json`, shared with Saga Forge).

## 1.1.0 (2026-11-15, released as part of 1.2.0)

Format 1, with optional new fields (docs/FORMAT.md, "SagaLib 1.1 additions"). Content without
them behaves exactly as with 1.0; saves keep working (new memory keys only).

- **Systems without a star**: an empty centre with a light colour.
- **Planet conditions** on uncolonised planets and moons, and their survey level.
- **Objects that appear when a quest reaches a stage** (`appears`, optionally `replaces` another
  object), and `SF_PlaceEntity`.
- **Objects removed during a quest** (`removals`, any entity), and `SF_RemoveEntity`. An object
  with a market is only removed with `decivilize`.
- **Encounters that spawn when the player is near** (`spawn.when: player-near`, `spawn.range`).
- `loot` reserved on entities and rewards.
- **Entity flags** during quest steps (`entityFlags`): the place a quest waits at is marked and
  stands out on the map while the quest is there.

- **Named fleets**: ship names and the flagship of an explicit fleet; defeats counted per fleet
  template; a captain may die with the fleet.
- **People who are gone** (`SF_RemovePerson`, or a captain who died): removed for good, never
  recreated or placed, never a captain again.

- **Starsector 0.98.5a**: the same jar runs on 0.98a and 0.98.5a; `0.98.5a-RC5` joins the game
  versions SagaLib was checked against (no "not one SagaLib was checked against" warning there).

Tested: 61 Java tests (511 checks) and the golden cases. In game (2026-11-15, user): a quest mod
built by hand in Saga Forge, played on 0.98a-RC8 and, migrated, on a new 0.98.5a-RC5 game
(including Survival Mode). The 1.1-only features not used by that mod (starless systems, objects
that appear or are removed, named fleets, player-near spawns) are still untested in game.

## 1.0.0 (2026-11-11)

First release, for Starsector 0.98a. Runtime format 1 (docs/FORMAT.md). From 1.0 on the save
format is frozen: saved class names and fields, and the memory keys, never change.

- **Quests**: one generic mission class for every quest (contacts' `person_missions.csv` and
  `bar_events.csv`), steps kept as string ids in memory, journal text and map markers per step,
  time limits, abandon, rewards (`SF_Reward`: credits, reputation, items, XP, story points).
- **Rule commands**: `SF_Start`, `SF_Step`, `SF_End`, `SF_Reward`, `SF_AddShip`,
  `SF_RemoveShip`, `SF_BackToMenu`, the displays `SF_Show…`, the conditions `SF_AtStep`,
  `SF_QuestDone`, `SF_QuestState`, and `SF_Spawn` / `SF_Despawn`.
- **People and phrases**: characters placed at markets (replacing the generated holder of the
  same post), contacts, and phrase tokens whose wording follows the situation.
- **Factions**: starting relations and scripted changes.
- **Star systems**: built on new game, and once in existing saves when the file asks for it;
  additions to existing systems with existence checks; entities removed by play (e.g. salvaged)
  stay removed.
- **Encounters**: quest-stage fleets with their own comm dialog, defeated/avoided outcomes,
  quest timers.
- **Save safety**: reconciliation on load (renamed steps via `renamedFrom`, removed steps marked
  "changed by an update").
- **Dev mode**: test profiles on new game, and Ctrl+F9 to apply a profile, jump a quest to a
  step, or reload the JSON.
- JSON errors are logged with the prefix `[SagaLib]`, the file and the JSON path; the bad object
  is skipped.

License: MIT (changed from CC BY 4.0 on 2026-11-11, the release day).

Tested: 56 Java tests (471 checks), the golden cases shared with Saga Forge's Play mode, and the
Vanguard Compact walkthrough in game (12 steps, 2026-11-11, with 126 mods enabled).
