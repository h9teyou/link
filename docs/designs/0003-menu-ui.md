# 0003 — Custom menu and Aurora mark

- **Status:** Implemented in `feat/m1-hud-camera`; partially superseded by
  `0007-telegram-menu.md` for window layout, palette, search and motion. The
  row grammar, config flow and settings-screen contract below still apply.
- **Date:** 2026-11-26, revised 2026-11-27 and 2026-11-28
- **Depends on:** `0001-architecture.md` §7.6, `docs/reference/Menu.jpg`
- **Supersedes:** the YACL screen described in revision 1 of `0001`; the
  transparent top-anchored four-column grid of the first `feat/white-menu`
  revision; the 640×440 raised-card window of the second

## Why

The menu has to look like a modern desktop panel, not a Minecraft screen, and it
has to stay usable now that the mod exposes far more than four settings. Three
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
3. **Small and quiet.** The first window revision was 640×440 with a raised card
   per row, a drop shadow and 15 px pill radii. At that size the menu read as a
   form, not as a tool. The revision in this document halves the footprint, drops
   the cards and keeps one accent: the control that is on.

The vanilla pixel font, bevelled buttons and grey `#C6C6C6` surfaces are still
avoided: Aurora keeps its own typeface, flat surfaces and no bevels.

## Layout

```
 ┌──────────────────────────────────────────────┐
 │  ▮ AURORA  │ v0.2.0                   ESC  │
 ├──────────┬───────────────────────────────────┤
 │ Crosshair│  HUD ELEMENT                      │
 │ HUD      │  ─────────────────────────────    │
 │ Camera   │  Hit marker            [switch]   │
 │ Visuals  │  Colour               ▪ #RRGGBB   │
 │ Interface│  Duration  ──────●──────    400ms │
 │ About    │  ...                        ▐     │
 ├──────────┴───────────────────────────────────┤
 │  Reset                              Done     │
 └──────────────────────────────────────────────┘
```

- **Window.** `clamp(0.62·width, 300, 560) × clamp(0.62·height, 190, 340)`,
  then capped by `width - 2·margin` and `height - 2·margin`, centred. `margin`
  is `clamp(min(width, height) / 28, 8, 18)`. The 62 % share keeps the panel the
  same relative size on the screen the player actually uses (640×360 GUI units
  give 397×223); the caps stop it from becoming a page on a 4K display and the
  floor keeps the rows readable at GUI scale 4 on a small window.
- **Header** is `clamp(panelHeight / 9, 28, 34)` tall: a 14 px Aurora mark,
  tracked `AURORA`, then a hairline divider and the build tag (`v0.2.0`) in the
  dimmest ink, with `ESC` on the right. The tag is what fills the space between
  the wordmark and the close hint and names what is actually running; it yields
  to the hint instead of overlapping it when the window is narrow. A hairline
  separates the header from the content and stops at the rail.
- **Tab rail** is `clamp(panelWidth / 5, 72, 104)` wide with six tabs (Crosshair,
  HUD, Camera, Visuals, Interface, About), no background and no per-tab pill. The
  active tab is marked by a 2×14 px indicator bar that slides between tabs.
  Tab height is `min(20, (available - gap·(n-1)) / n)` with a 2 px gap (1 px when
  the rail is tight) and a 12 px floor, so all six fit down to 320×180 GUI units.
- **Content column** starts 12 px right of the rail and leaves a 10 px gutter for
  the scrollbar, so it is `panelWidth - rail - 22` wide. It is the only
  scrollable region; a 2 px scrollbar appears only on overflow and the rows are
  clipped by a scissor.
- **Footer** is `clamp(panelHeight / 10, 26, 34)` tall with Reset on the left and
  Done on the right, above a full-width hairline. Done is the only solid fill in
  the window; Reset is a flat `#12FFFFFF` ghost surface that brightens on hover,
  so it reads as a control without borrowing the primary's weight or adding the
  only inner outline in an otherwise borderless layout.
- Row metrics: rows 20 px, sliders 26 px, choices 22 px, HUD chips 18 px, info
  rows 18 px, subheaders 14 px, buttons 22 px, 2 px gap.
- Every dimension is recomputed from the GUI-scaled window each frame, so GUI
  scale 1–4 and live window resizing need no special case.

## Palette and type

`MenuTheme` is the only source of colour. The window is one flat graphite
surface `#1A1917` at 96 % opacity with a `#26FFFFFF` edge and a single
`#0FFFFFFF` highlight along the top — a gradient on a panel this size reads as
a smudge, not as depth. The screen behind it gets a `#50000000` veil, faded in with
the window, so the blurred world does not compete with the panel.

There are no raised cards. Rows are transparent, hover adds `#10FFFFFF`, and a
row that is on adds `#07FFFFFF`. Text is `#F3F0EA` (primary), `#C6C1B8`
(secondary), `#8B857C` (muted) and `#5B564F` (disabled). Tracks are `#22FFFFFF`
and brighten to `#33FFFFFF` on hover.

The accent is light, not a hue: `#EDE9E2` for an enabled track, the slider fill
and the active-tab indicator, with `#1A1917` ink on top. A hue accent would have
to be picked per theme and would compete with the colour swatches, which are the
only places in the menu where colour carries meaning.

Radii are small on purpose — 12 px on the window, 10 px on the picker, 6 px on
rows and fields, 4 px on chips. A short arc cannot show a staircase, so the
cheap integer-inset rounding is enough; the larger window radius uses the
half-pixel path described under *Anti-aliasing*.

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

## Anti-aliasing

The world renderer would solve this with a signed-distance shader, but a 1.21.8
GUI is render-state based: `GuiGraphics#fill` submits a `ColoredRectangleRenderState`
whose colour is fixed at submission time, so a custom fragment shader cannot read
a per-quad radius or tint. Aurora therefore anti-aliases geometrically:

- Radii below 7 px use a static inset table, one quad per distinct inset, drawn
  narrowest-first with the remaining height. Six quads for a 6 px corner, and the
  steps are shorter than the shape.
- Radii of 7 px and up are drawn in half-pixel space: `pose().scale(0.5, 0.5)`,
  the arc sampled every half GUI pixel, and the outermost cell of each band
  blended with the coverage it actually has (`ceil(inset) - inset`). At GUI scale
  2 and above one half GUI pixel is one physical pixel, so the corner lands where
  it should and the remaining seam is a single blended column.
- Circles use the same trick above a 4 px radius.

Both paths merge consecutive rows with an identical inset, so a 12 px window
corner costs a few dozen quads rather than one per pixel row.

## Motion

- The window fades and slides in over 180 ms with a smootherstep curve; the veil
  fades with it and the content column starts 10 px lower and settles. Rows never
  animate their geometry, only the window does, so a long list does not spend the
  animation off-screen. Smootherstep is used instead of a cubic ease-out because
  it has no velocity corner at either end, which is what makes 180 ms feel
  weighted rather than snappy.
- A tab change nudges the whole list 10 px in from the side of the rail it came
  from (`+1` for a tab further down, `-1` for one above) and eases it home at
  ~18 s⁻¹, so the switch reads as movement instead of a cut. The nudge and the
  entrance lift share one cursor offset, so they can never fight over the same
  pixel; hit testing uses the same offset, so a row is clickable where it is
  drawn.
- Tab switches keep the rail indicator easing to the new tab at ~22 s⁻¹ and each
  tab keeps its own scroll offset, so switching back restores where the player
  was.
- Scroll eases towards a wheel target at ~24 s⁻¹, so one notch glides instead of
  jumping and a fast flick still lands immediately.
- Hover is eased per widget at ~20 s⁻¹, so a row lights up instead of switching;
  switch knobs, slider fills and buttons ease with the frame delta.
- All animation uses `System.nanoTime()` deltas clamped to 50 ms, and
  `Draw.approach` uses `1 - exp(-rate·dt)`, so a lag spike cannot teleport the
  window and the settle time does not depend on the frame rate.

## Widgets

| Class | Role |
| --- | --- |
| `Draw` | Anti-aliased rounded rectangles and circles, outlined surfaces, hairlines, rotated bars, eased values, tracked text, trimming |
| `MenuTheme` | Palette, radii, open duration |
| `MenuFont` | IBM Plex Sans regular/bold with a vanilla fallback |
| `MenuWidget` | Base row: stable base position, placed position, fractional box, eased hover, searchable label |
| `ToggleRow` | Flat row with a 28×16 switch; whole row clickable |
| `ChipToggle` | Compact HUD element chip, two per chip row, filled when on |
| `SliderRow` | Thin draggable track, snapped values, cached formatted value |
| `ChoiceRow` | Label plus a faint `< value >` field on the same line |
| `ColorRow` + `ColorPickerPopup` | HSV picker overlay with saturation/value square and hue strip |
| `InfoRow` | Read-only label/value pair, no surface |
| `SubheaderRow` | Uppercase tracked heading with a trailing hairline |
| `ActionRow` | Flat row that opens another screen; the muted "Open ›" affordance appears on hover |
| `MenuButton` | Filled primary; secondary is a flat ghost surface, never an outline |
| `Logo` | Aurora monogram with a dark shadow pass |
| `UiSound` | One click/toggle sound for every widget |

`AuroraMenuScreen` owns two private helpers: `Tab` (cached label and widget list
plus scroll state) and `TabBuilder` (a fluent cursor that assigns each row a
stable base Y and height). No widget allocates per frame. `ColorPickerPopup`
caches the hex string and only recomputes it when the colour changes;
`CrosshairRenderer` caches its mask separately (see `0001` §7.4).

## Search

The header carries a field between the build tag and the `ESC` hint: a ring and
handle, the query or a `Search` placeholder, and a hairline that turns into the
accent once something is typed. It is hidden, not shrunk, on a window narrower
than the point where a query would be unreadable, and typing is ignored while it
is hidden so a stray key cannot filter an invisible list.

Typing filters every tab. Results are grouped by source tab with that tab's label
as the group header, and the rows themselves are the live widgets from the normal
tabs, so a result is still a working toggle, slider or colour row. The screen
keeps a `searchTab` pseudo-tab with a parallel `offsets` array: `layout()` places
rows from that array while a query is present, which leaves each row's own
`baseY` untouched, so clearing the filter restores the original column with no
rebuild and no scroll loss. The pseudo-tab also carries its own scroll state, so
the scrollbar, the edge fades and the wheel need no special cases.

A keystroke rebuilds the list (never a frame). The rebuild is two passes over the
rows: count hits per tab, then fill the offset array, so no intermediate
collection or boxing is allocated. An empty result shows one info row; `Esc`
drops the filter and a second `Esc` closes the menu; clicking a tab clears it
too. While the filter is on, the rail and its indicator step back, because the
content column no longer shows the selected tab.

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

## Input

- `Right Shift` opens the menu; `Escape` closes the picker first, then clears the
  search, then closes the menu.
- Typing starts a search; `Backspace` edits it and clicking the field clears it.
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

- No textures, shaders or framebuffers; everything is `fill`.
- No allocation in `render`: strings are cached in rows, masks in the renderer,
  glyph arrays in the tabs and the title. `SliderRow` and `ColorRow` recompute
  their formatted value only when the number changes.
- The menu only draws while open; it does not touch the in-world HUD path.
- The heaviest parts are the two 24-band colour squares in the picker (only while
  it is open) and the anti-aliased corners. A 6 px row corner is six quads from
  the inset table; a 12 px window corner is drawn in half-pixel space and merges
  identical rows, so it is a few dozen quads rather than ninety-six. A whole
  frame stays well under a thousand fills.
- The half-pixel paths push and pop the pose twice per shape; the matrix stack is
  a plain array, so that is cheaper than the extra quads a per-row approximation
  would need.
- Layout is O(tabs + rows) per frame, with six tabs and roughly forty widgets in
  the default configuration.

## Failure modes

| Failure | Response |
| --- | --- |
| Custom font missing or provider broken | `MenuFont` logs once and returns the vanilla `Font` |
| `FontAccessor` not applied | Same fallback; the menu stays readable |
| Resource reload replaces font sets | `MenuFont` rebuilds `Font` when the `FontSet` identity changes |
| Font or window size changes | Layout is recomputed every frame from GUI-scaled dimensions |
| Window too small for the rail | Rail shrinks to 72 px, tabs shrink to 12 px with 1 px gaps, rows keep their labels, the content column scrolls |
| Content taller than the viewport | Scissor + per-tab scroll + scrollbar; no widget is drawn outside |
| Config replaced by an external edit | `reloadIfChanged()` runs before the menu opens and re-binds features |
| Picker opened on a row near the edge | The popup is placed beside the row, then clamped into the screen and flipped above it if needed |
| Feature throws while toggled | `FeatureManager` disables it once and logs once; the menu stays usable |
| GUI scale 4 / 4K | Everything is in GUI-scaled units; the window is capped at 560×340 |
| Very low GUI scale | Radii fall back to the integer-inset path, which needs no half-pixel sampling |
| Search with no hits | One info row replaces the list; `Esc` restores the tab |
| Search on a narrow window | The field is hidden and typing is ignored, so the list never filters invisibly |

## Acceptance

- `./gradlew build` is green.
- Menu opens on `Right Shift`, animates in, and closes on `Escape` / `Done`.
- The window is centred, targets 62 % of the GUI, is capped at 560×340 and never
  fills the screen; the world behind it is blurred only slightly.
- All six tabs render at 480×270, 720×405, 1280×720 and 1920×1080 GUI units
  without clipping a label or a tab.
- Every setting is reachable in its tab and applies without a restart.
- Typing in the search finds every labelled row, grouped by tab, and clearing the
  query restores the tab's scroll and layout.
- A tab change reflows nothing: the rail stays put, the list alone settles, and the
  indicator arrives with it.
- The build tag disappears instead of overlapping `ESC` on a narrow window.
- Sliders snap to their step, the colour picker edits colours live.
- Reset restores defaults and re-seeds the feature map.
- The HUD tab's "HUD editor" row opens the layout editor, and every change it
  makes is in `config/aurora.json` before the editor closes.
- RU and EN strings exist for every key, including the six tab labels and every
  subheader.
- The vanilla font never appears: if it does, the fallback fired and the log
  says why.
- At GUI scale 1 and 2 the window corners show no staircase and rows show no
  visible pixel steps on the switch knob or the slider thumb.

## Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| YACL | Cannot express the panel and tab rail; extra dependency and visual language |
| Vanilla `Button` / `AbstractSliderButton` widgets | Bevels, fixed palette and pixel font fight the strict look |
| Vanilla font | Instantly reads as a Minecraft screen; no tracking, no SemiBold weight |
| Transparent four-column grid (previous revision) | Labels clipped once the feature set grew; no room for Visuals |
| Full-screen settings page | The player explicitly asked for a separate window, not a page |
| Raised-card rows at 640×440 (previous revision) | Read as a form, not a tool; the player asked for smaller and quieter |
| SDF rounded-rect shader (the reference client's approach) | 1.21.8 GUI render states fix the quad colour at submission and expose no per-quad radius uniform; a custom `RenderPipeline` for every row would fight Sodium/Iris |
| MSDF font atlases | The `ttf` provider already renders with 4× oversample and needs no atlas build step |
| Strong background blur | Turns the world into mush and reads as a loading screen |
| Texture-based logo | Adds an asset and a blit path for a mark that is four primitives |
| Per-frame `String.format` for values | Allocates; values are cached until the underlying number changes |
