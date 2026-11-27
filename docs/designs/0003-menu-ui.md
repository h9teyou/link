# 0003 — Custom menu and Aurora mark

- **Status:** Implemented in `feat/m1-hud-camera`; redesigned as a centred
  graphite window in `feat/white-menu`
- **Date:** 2026-11-26, revised 2026-11-27
- **Depends on:** `0001-architecture.md` §7.6, `docs/reference/Menu.jpg`
- **Supersedes:** the YACL screen described in revision 1 of `0001`; the
  transparent top-anchored four-column grid of the first `feat/white-menu`
  revision

## Why

The menu has to look like a modern desktop panel, not a Minecraft screen, and it
has to stay usable now that the mod exposes far more than four settings. Two
requirements decided the shape:

1. **A separate window, not a page.** The player asked for a centred panel that
   does not fill the screen, with the world still visible behind it. The panel is
   a graphite-glass window over the world; the blur is a single vanilla pass and
   the only full-screen treatment.
2. **One list, many tabs.** A four-column grid stopped scaling once the mod grew
   past crosshair, HUD and camera settings: labels clipped at GUI scale 2 and the
   page needed a global scroll. A left tab rail plus a single scrollable column
   keeps every label readable at every window size and lets the feature set grow
   without touching the layout.

The vanilla pixel font, bevelled buttons and grey `#C6C6C6` surfaces are still
avoided: Aurora keeps its own typeface, flat pills and no bevels.

## Layout

```
 ┌───────────────────────────────────────────────────────────┐
 │  ▮ AURORA                                            ESC  │
 ├────────────┬──────────────────────────────────────────────┤
 │ Crosshair  │  [toggle]                                    │
 │ HUD        │  [choice]                                    │
 │ Camera     │  [colour]                                    │
 │ Visuals    │  [slider]                                    │
 │ Interface  │  ...                                         │
 │ About      │                                        ▐     │
 ├────────────┴──────────────────────────────────────────────┤
 │  ( Reset to defaults )                    ( Done )        │
 └───────────────────────────────────────────────────────────┘
```

- **Window.** `min(640, width - 2·margin) × min(440, height - 2·margin)`,
  centred. `margin` is `clamp(width / 40, 10, 24)`. The cap is what keeps the
  panel a window instead of a page on a 4K display.
- **Header** is `clamp(panelHeight / 8, 40, 56)` tall: the Aurora mark, tracked
  `AURORA`, and `ESC` on the right.
- **Tab rail** is `clamp(panelWidth / 4, 86, 136)` wide with six tabs (Crosshair,
  HUD, Camera, Visuals, Interface, About). Tab height is
  `min(28, (available - gap·(n-1)) / n)` with a 4 px gap (2 px when the rail is
  tight) and a 12 px floor, so all six fit without their own scroll down to
  320×180 GUI units.
- **Content column** starts 14 px right of the rail and is
  `panelWidth - rail - 28` wide. It is the only scrollable region; a 2 px
  scrollbar appears only on overflow and the rows are clipped by a scissor.
- **Footer** is `clamp(panelHeight / 9, 36, 46)` tall with Reset on the left and
  Done on the right.
- Row metrics: rows 24 px, sliders 30 px, stacked choice 38 px, HUD chips 21 px,
  info rows 21 px, subheaders 15 px, buttons 24 px, 3 px gap.
- Every dimension is recomputed from the GUI-scaled window each frame, so GUI
  scale 1–4 and live window resizing need no special case.

## Palette and type

`MenuTheme` is the only source of colour. The window is a vertical graphite
gradient `#1E1D1B → #181716` at 95 % opacity, with a `#33FFFFFF` hairline border,
a soft drop shadow and `#1AFFFFFF` dividers. The screen behind it gets a
`#33000000` veil so the blurred world does not compete with the panel.

Controls inside the window stay light, so they read as raised cards on a dark
surface: rows are `#F1EEE8`, enabled rows `#E8E4DC`, and hover turns the whole
row dark graphite `#3A3733` with `#F8F6F2` text. Tracks are `#DCD7CE` /
`#C9C3B8`. The active tab is a `#F8F6F2` pill with charcoal text; inactive tabs
are `#B8B2A9` and brighten on hover.

There is no hue accent: charcoal `#2C2A27` does the work of the accent and
`#4A4640` is its hover step. Text is `#23211E` / `#4F4B45` / `#8B857B` /
`#B6B0A6` on light surfaces and `#F8F6F2` on the window.

Radii are 20 px on the window, 15 px on rows and 22 px on the colour-picker
popup. Every control is at least as round as it is tall, so rows read as pills.

The typeface is **IBM Plex Sans** (Regular and SemiBold), shipped as a
resource-pack font under `assets/aurora/font/` with its SIL OFL licence next to
it. It is a neutral grotesque with Cyrillic coverage, which is what makes the
menu read as an interface instead of a Minecraft screen. Providers are `ttf` at
size 10 with 4× oversample, so glyphs stay sharp at GUI scale 4.

`MenuFont` resolves the two `FontSet`s through a `FontAccessor` mixin
(`@Invoker("getFontSet")`, package-private in `Font`), builds a `Font` bound to
each set, and rebuilds it when a resource reload swaps the set. Any failure —
missing asset, unapplied accessor — is logged once and falls back to the vanilla
font, so the menu is never unreadable.

## Blur

`AuroraMenuScreen` overrides `renderBackground`:

- **In a world** it calls `GuiGraphics#blurBeforeThisStratum()` and nothing else.
  The call blurs the world that was drawn into the same render target, which is
  exactly the vanilla menu-blur path; asking for it explicitly keeps the frosted
  look even when the player has turned vanilla's menu blur off.
- **No world** (title screen) it delegates to `Screen#renderBackground`, so the
  panorama still renders behind the window.

The blur is applied once per frame by construction: the override replaces the
vanilla call, and `GuiRenderState` throws if a second blur is requested. The
window veil and the panel are drawn in the post-blur stratum.

## Motion

- The window fades and slides in over 240 ms with a quintic ease-out; the
  content column starts 18 px lower and settles. Rows never animate their
  geometry, only the window does, so a long list does not spend the animation
  off-screen.
- Tab switches are instant: the row list is already laid out and the scroll
  offset is per tab, so switching back restores the previous position.
- Switch knobs and slider fills ease with the frame delta; hover changes fill and
  text colour only.
- All animation uses `System.nanoTime()` deltas clamped to 50 ms, so a lag spike
  cannot teleport the window.

## Widgets

| Class | Role |
| --- | --- |
| `Draw` | Rounded rectangles, outlined surfaces, gradients, circles, rings, rotated bars, tracked text, trimming |
| `MenuTheme` | Palette, radii, open duration |
| `MenuFont` | IBM Plex Sans regular/bold with a vanilla fallback |
| `MenuWidget` | Base row: stable base position, placed position, fractional box |
| `ToggleRow` | Pill switch, whole row clickable, grey fill when on |
| `ChipToggle` | Compact HUD element chip, two per chip row, grey fill when on |
| `SliderRow` | Thin draggable track, snapped values, cached formatted value |
| `ChoiceRow` | Previous/next selector; stacks under the label in narrow columns |
| `ColorRow` + `ColorPickerPopup` | HSV picker overlay with saturation/value square and hue strip |
| `InfoRow` | Read-only label/value pair on the same pill as an interactive row |
| `SubheaderRow` | Uppercase tracked group heading on the window surface |
| `MenuButton` | Light primary pill, soft grey secondary pill |
| `Logo` | Aurora monogram with a dark shadow pass |
| `UiSound` | One click/toggle sound for every widget |

`AuroraMenuScreen` owns two private helpers: `Tab` (cached label and widget list
plus scroll state) and `TabBuilder` (a fluent cursor that assigns each row a
stable base Y and height). No widget allocates per frame. `ColorPickerPopup`
caches the hex string and only recomputes it when the colour changes;
`CrosshairRenderer` caches its mask separately (see `0001` §7.4).

## Input

- `Right Shift` opens the menu; `Escape` closes the picker first, then the menu.
- Clicking a tab switches the content list; the mouse wheel scrolls only while
  the cursor is over the content column.
- Clicks outside the picker close it. The picker is modal while open.
- `isPauseScreen()` is `true`: vanilla behaviour, so in singleplayer the world
  pauses instead of letting mobs hit a player who cannot move. The world remains
  the background because only a weak blur and veil are drawn.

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
Contexts: 16 px menu mark, 16–64 px mod icon, light and dark backgrounds.

**Category clichés to avoid.** Literal aurora curtains, snowflakes, a generic "A"
in a circle, a gradient used to rescue a weak shape.

| Concept | Type | Idea | Result |
| --- | --- | --- | --- |
| **A — Meridian A** | Monogram | Two beams form the A; three bars underneath are the aurora horizon | **Chosen.** Reads at 16 px, owns the name, one idea |
| B — Polar arc | Abstract | Two open rings form a lowercase "a" / aurora band | Distinct, but closes into a power/reload symbol at 16 px |
| C — Prism | Pictorial | A beam enters a prism and splits into three | Best story, worst small-size behaviour; becomes a warning sign |

The three concepts were rendered as SVG and inspected at 96/48/24/16 px
(`.dev/docs/logo/`, gitignored). A won on the small-size test and on relevance.

**Final mark.** A light "A" monogram over three 2 px beams in
`#F8F6F2 / #D8D3CA / #A9A399`. It is drawn twice — a dark copy one pixel
down-right as a shadow, then the light mark — which keeps it readable on the
graphite header. It is drawn with `fill` and rotated bars, not a texture, so it
stays crisp at GUI scale 4 and adds no asset pipeline.

## Performance

- No textures, shaders or framebuffers; everything is `fill` / `fillGradient`.
- No allocation in `render`: strings are cached in rows, masks in the renderer,
  glyph arrays in the tabs and the title. `SliderRow` and `ColorRow` recompute
  their formatted value only when the number changes.
- The menu only draws while open; it does not touch the in-world HUD path.
- The heaviest parts are the two 24-band colour squares in the picker (only while
  it is open) and the corner rounding. Corners come from a static inset table and
  are drawn as one band per distinct inset, so a 15 px corner costs nine quads
  instead of thirty-one; a whole frame stays under a thousand fills.
- Layout is O(tabs + rows) per frame, with six tabs and roughly forty widgets in
  the default configuration.

## Failure modes

| Failure | Response |
| --- | --- |
| Custom font missing or provider broken | `MenuFont` logs once and returns the vanilla `Font` |
| `FontAccessor` not applied | Same fallback; the menu stays readable |
| Resource reload replaces font sets | `MenuFont` rebuilds `Font` when the `FontSet` identity changes |
| Font or window size changes | Layout is recomputed every frame from GUI-scaled dimensions |
| Window too small for the rail | Rail shrinks to 86 px, tabs shrink to 12 px with 2 px gaps, rows keep their labels, the content column scrolls |
| Content taller than the viewport | Scissor + per-tab scroll + scrollbar; no widget is drawn outside |
| Config replaced by an external edit | `reloadIfChanged()` runs before the menu opens and re-binds features |
| Picker opened on a row near the edge | The popup is clamped into the screen, flipping above the row if needed |
| Feature throws while toggled | `FeatureManager` disables it once and logs once; the menu stays usable |
| GUI scale 4 / 4K | Everything is in GUI-scaled units; the window is capped at 640×440 |

## Acceptance

- `./gradlew build` is green.
- Menu opens on `Right Shift`, animates in, and closes on `Escape` / `Done`.
- The window is centred, capped at 640×440 and never fills the screen; the world
  behind it is blurred only slightly.
- All six tabs render at 480×270, 720×405, 1280×720 and 1920×1080 GUI units
  without clipping a label or a tab.
- Every setting is reachable in its tab and applies without a restart.
- Sliders snap to their step, the colour picker edits colours live.
- Reset restores defaults and re-seeds the feature map.
- RU and EN strings exist for every key, including the six tab labels and every
  subheader.
- The vanilla font never appears: if it does, the fallback fired and the log
  says why.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| YACL | Cannot express the panel and tab rail; extra dependency and visual language |
| Vanilla `Button` / `AbstractSliderButton` widgets | Bevels, fixed palette and pixel font fight the strict look |
| Vanilla font | Instantly reads as a Minecraft screen; no tracking, no SemiBold weight |
| Transparent four-column grid (previous revision) | Labels clipped once the feature set grew; no room for Visuals |
| Full-screen settings page | The player explicitly asked for a separate window, not a page |
| Strong background blur | Turns the world into mush and reads as a loading screen |
| Texture-based logo | Adds an asset and a blit path for a mark that is four primitives |
| Per-frame `String.format` for values | Allocates; values are cached until the underlying number changes |
