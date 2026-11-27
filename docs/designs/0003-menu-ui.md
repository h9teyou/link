# 0003 — Custom menu and Aurora mark

- **Status:** Implemented in `feat/m1-hud-camera`; restyled in `feat/white-menu`
- **Date:** 2026-11-26
- **Depends on:** `0001-architecture.md` §7.6, `docs/reference/Menu.jpg`
- **Supersedes:** the YACL screen described in revision 1 of `0001`

## Why

The requested design is a quiet, warm-white sheet with fully rounded controls,
a descending entry animation and a monochrome type system. YACL cannot express
that layout without fighting its widget model, and adding it would introduce a
second visual language plus a runtime dependency. M1 therefore ships a small
custom menu drawn directly on a `Screen`.

Two constraints shaped the final look:

1. **No Minecraft furniture.** The vanilla pixel font, its bevelled buttons and
   its grey `#C6C6C6` surfaces are the strongest "this is a mod screen" signal.
   Aurora uses its own typeface, flat surfaces and hairline borders instead.
2. **The world stays visible.** The panel is an in-game overlay, not a
   full-screen page, so it is compact and the surroundings stay readable.

The reference for the tab rail is `docs/reference/Menu.jpg`: a Telegram-bot menu
with a grey pill on the selected tab and a per-tab icon. Aurora keeps the pill
and the per-tab icon, but draws the icons procedurally because a texture sheet
would need a second asset per tint.

## Layout

```
┌──────────────────────────────────────────────────┐
│  AURORA                                 [ logo ] │  header 44
│  VISUAL CLIENT                                   │
├────────────────────────────────────┬─────────────┤
│  CONTENT                           │ ● Crosshair │
│  ┌──────────────────────────────┐  │   HUD       │  rail 136
│  │ row                          │  │   Camera    │  tab 30
│  │ row                          │  │   About     │
│  └──────────────────────────────┘  │             │
├────────────────────────────────────┴─────────────┤
│  CHANGES ARE SAVED AUTOMATICALLY  [Reset] [Done] │  footer 36
└──────────────────────────────────────────────────┘
```

- Panel: `min(window - 40, 560) × min(window - 40, 384)`, centred. On a 1080p
  window at GUI scale 2 that is roughly a third of the screen, so the world
  around the panel stays fully visible.
- Rail on the right, 136 px, tabs 30 px high with a 4 px gap.
- Content rows are 30 px, sections 20 px, HUD chips 21 px in a two-column grid.
- Content is clipped with `enableScissor`; rows scroll independently per tab.
- Every dimension is recomputed from the GUI-scaled window each frame, so GUI
  scale 1–4 and window resizing need no special case.

## Palette and type

`MenuTheme` is the only source of colour. Warm off-white surfaces: backdrop
`#F3F0EA → #E7E3DC` at ~61 % opacity, panel `#F8F6F2 → #F3F0EA`, border
`#E4DFD6`, hairline `#E7E2DA`. There is no hue accent: charcoal `#2C2A27` does
the work of the accent, `#4A4640` is its hover step and `#DDD8CF` is the enabled
fill. Text is `#23211E` / `#4F4B45` / `#8B857B` / `#B6B0A6`, with `#F8F6F2` on
dark surfaces.

Interaction is carried by value, not colour. A hovered row becomes dark graphite
`#3A3733` and its label turns white; an enabled toggle or chip sits on
`#E8E4DC`. There are no gradients on controls, no glows and no translucency:
depth comes from a 1 px border and a slightly lighter fill. Radii are 22 px on
the panel and 12–15 px on rows and controls — every control is at least as round
as it is tall, so rows and buttons read as pills.

The typeface is **IBM Plex Sans** (Regular and SemiBold), shipped as a
resource-pack font under `assets/aurora/font/` with its SIL OFL licence next to
it. It is a neutral grotesque with Cyrillic coverage, which is what makes the
menu read as an interface instead of a Minecraft screen. Providers are
`ttf` at size 10 with 4× oversample, so glyphs stay sharp at GUI scale 4.

`MenuFont` resolves the two `FontSet`s through a `FontAccessor` mixin
(`@Invoker("getFontSet")`, package-private in `Font`), builds a `Font` bound to
each set, and rebuilds it when a resource reload swaps the set. Any failure —
missing asset, unapplied accessor — is logged once and falls back to the vanilla
font, so the menu is never unreadable.

## Motion

- Panel entry: 340 ms quintic ease-out. The sheet starts fully above the
  viewport and drops to its centred position while the backdrop fades in to
  61 % opacity. No geometry is cached between frames: the panel position is a
  pure function of the eased progress.
- Tab pill: critically damped spring (`v += (target - y) * 260 * dt`,
  `v *= exp(-18 * dt)`), so it settles with a short overshoot.
- Tab icon: a single `sin(π · press)` pulse to 1.18× on click.
- Switch knob and slider fill ease with frame delta; hover changes fill and text
  colour only, never geometry.
- All animation uses `System.nanoTime()` deltas clamped to 50 ms, so a lag spike
  cannot teleport the pill.

## Widgets

| Class | Role |
| --- | --- |
| `Draw` | Rounded rectangles, outlined surfaces, gradients, circles, rings, rotated bars, tracked text, trimming |
| `MenuTheme` | Palette, radii, metrics, open duration |
| `MenuFont` | IBM Plex Sans regular/bold with a vanilla fallback |
| `MenuIcon` | Procedural crosshair / layers / camera / sparkle tab glyphs |
| `MenuWidget` | Base row: stable base position, placed position, fractional column box |
| `ToggleRow` | Pill switch, whole row clickable, grey fill when on |
| `ChipToggle` | Two-column HUD element chip, grey fill when on |
| `SliderRow` | Thin draggable track, snapped values, live formatted value |
| `ChoiceRow` | Previous/next selector for the nine crosshair shapes |
| `ColorRow` + `ColorPickerPopup` | HSV picker overlay with saturation/value square and hue strip |
| `SectionRow`, `InfoRow` | Section headings and read-only label/value pairs |
| `MenuButton` | Charcoal primary pill, soft grey secondary pill |
| `Logo` | Aurora monogram, no badge |
| `UiSound` | One click/toggle sound for every widget |

No widget allocates per frame. `ColorPickerPopup` caches the hex string and only
recomputes it when the colour changes; `CrosshairRenderer` caches its mask
separately (see `0001` §7.4).

## Input

- `Right Shift` opens the menu; `Escape` closes the picker first, then the menu.
- `Left` / `Right` cycle tabs.
- Mouse wheel scrolls the content column; the rail does not scroll.
- Clicks outside the picker close it. The picker is modal while open.
- `isPauseScreen()` is `true`: vanilla behaviour, so in singleplayer the world
  pauses instead of letting mobs hit a player who cannot move. The backdrop is
  translucent and the panel is small, so the paused world is still the
  background of the menu.

## Config flow

The menu writes into the live `AuroraConfig` and calls
`ConfigManager.saveDebounced()`. Feature toggles go through
`FeatureManager.setEnabled()`, which owns `features` and the debounce. Closing
the menu calls `flush()`. Reset calls `ConfigManager.resetToDefaults()` followed
by `FeatureManager.resetToDefaults()`, because the first replaces the config tree
and the second re-binds every feature to the new objects.

## Aurora mark

The mark was designed with the `logo-design` skill (OpenDesign, MIT), fast track:
brief → three concepts → black-first build → 16 px test → recommendation.

**Brief.** Name: Aurora. Audience: Minecraft players who install a visual client
and care about a clean interface. Adjectives: calm, luminous, precise, premium.
Contexts: 24 px menu mark, 16–64 px mod icon, dark background.

**Category clichés to avoid.** Literal aurora curtains, snowflakes, a generic "A"
in a circle, a gradient used to rescue a weak shape.

| Concept | Type | Idea | Result |
| --- | --- | --- | --- |
| **A — Meridian A** | Monogram | Two beams form the A; three bars underneath are the aurora horizon | **Chosen.** Reads at 16 px, owns the name, one idea |
| B — Polar arc | Abstract | Two open rings form a lowercase "a" / aurora band | Distinct, but closes into a power/reload symbol at 16 px |
| C — Prism | Pictorial | A beam enters a prism and splits into three | Best story, worst small-size behaviour; becomes a warning sign |

The three concepts were rendered as SVG and inspected at 96/48/24/16 px
(`.dev/docs/logo/`, gitignored). A won on the small-size test and on relevance.

**Final mark.** A white "A" monogram over three 2 px beams in
`#6FD3FF / #2F6FEB / #8B7BFF`. There is no badge behind it: on the near-black
header a plate would be a second, competing rectangle, and the strict style has
no other raised surfaces. It is drawn with `fill` and rotated bars, not a
texture, so it stays crisp at GUI scale 4 and adds no asset pipeline. The tiny
corner sparkle from the first draft was removed: it disappeared at 16 px and
added noise at 24 px.

## Performance

- No textures, shaders or framebuffers; everything is `fill` / `fillGradient`.
- No allocation in `render`: strings are cached in rows, masks in the renderer,
  glyph arrays in `SectionRow` and the header.
- The menu only draws while open; it does not touch the in-world HUD path.
- The heaviest part is the two 24-band colour squares in the picker, and only
  while it is open. Corner rounding costs one fill per radius row, i.e. a
  handful of quads per control.

## Failure modes

| Failure | Response |
| --- | --- |
| Custom font missing or provider broken | `MenuFont` logs once and returns the vanilla `Font` |
| `FontAccessor` not applied | Same fallback; the menu stays readable |
| Resource reload replaces font sets | `MenuFont` rebuilds `Font` when the `FontSet` identity changes |
| Font or window size changes | Layout is recomputed every frame from GUI-scaled dimensions |
| Row list longer than the column | Scissor + per-tab scroll + scrollbar; no widget is drawn outside |
| Config replaced by an external edit | `reloadIfChanged()` runs before the menu opens and re-binds features |
| Picker opened on a row near the edge | The popup is clamped into the screen, flipping above the row if needed |
| Feature throws while toggled | `FeatureManager` disables it once and logs once; the menu stays usable |
| GUI scale 4 / 4K | Everything is in GUI-scaled units; the logo scales from a 24-unit grid |

## Acceptance

- `./gradlew build` is green.
- Menu opens on `Right Shift`, animates in, and closes on `Escape` / `Done`.
- All four tabs render, the pill follows the selected tab, and icons pulse.
- Every M1 setting is reachable and applies without a restart.
- Sliders snap to their step, the colour picker edits both colours live.
- Reset restores defaults and re-seeds the feature map.
- RU and EN strings exist for every new key.
- No text is clipped at GUI scale 1, 2, 3 and 4, windowed and fullscreen.
- The vanilla font never appears: if it does, the fallback fired and the log
  says why.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| YACL | Cannot express the requested rail/pill design; extra dependency and visual language |
| Vanilla `Button` / `AbstractSliderButton` widgets | Bevels, fixed palette and pixel font fight the strict look |
| Vanilla font | Instantly reads as a Minecraft screen; no tracking, no SemiBold weight |
| `FontManager`-level font registration | The manager is private and its lifecycle is reload-owned; a mixin accessor to `Font#getFontSet` is smaller |
| Texture-based logo | Adds an asset and a blit path for a mark that is four primitives |
| Glow / glass panel | Washed out over bright terrain and clashes with the flat, hairline look |
| Per-frame `String.format` for values | Allocates; values are cached until the underlying number changes |
