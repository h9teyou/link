# 0007 — Telegram-style two-pane menu

- **Status:** implemented (2026-12-01); follows the five-review pass on the draft
- **Date:** 2026-11-30 (draft), 2026-12-01 (implementation)
- **Supersedes:** `0003-menu-ui.md` for window layout, palette, search and
  motion. `0003` still owns the row grammar, the config flow and the settings
  screen contract.
- **Depends on:** `0003-menu-ui.md`, `0006-world-markers.md` (row grammar and
  localisation precedent), `AGENTS.md` rules 1–10
- **Reuses:** `MenuFont` (IBM Plex Sans), `Draw` (primitives, no textures),
  `MenuTheme`, `MenuWidget`, `ConfigManager`, `FeatureManager`,
  `AuroraMenuScreen#rebuildTabs`
- **Reference:** `references/menu.jpg` (Telegram Desktop, dark theme)

## 1. Why

The previous menu was one flat list of rows. Every feature, setting and section
label had the same visual weight, so a tab with forty rows read as a wall. The
reference client shows a better information architecture: a narrow rail of
destinations, a search field at the top of the rail, and a content pane of
expandable cards where the primary control is a large switch. That shape fits
Aurora's data: a feature has a name, a one-line description, an on/off state and
optional settings.

This is a visual and structural rewrite. It changes no config field, no feature
id and no gameplay behaviour.

## 2. Scope

In:

- two-pane window (rail + content well) with a Telegram dark palette;
- search over card names, descriptions and child settings;
- expandable feature cards with a large switch;
- a hamburger popover for config actions;
- restyled existing controls (slider, choice, colour, chip, action, info);
- descriptions for every feature in `en_us` and `ru_ru`.

Out:

| Deferred | Why |
| --- | --- |
| Profiles, per-server configs | A second config file and a migration; not needed for the visual slice |
| Drag-to-reorder tabs or cards | UI state that would need persistence to be useful |
| Inline text input for colours or names | The picker and the search field are the only text surfaces the menu needs today |
| Keyboard focus traversal of every control | The menu is pointer + search; a full focus ring is a separate accessibility slice |
| Animated tab content cross-fade | The existing lift-and-nudge already reads as motion; a cross-fade doubles draw cost |
| Custom icon font | The rail uses letter badges, which survive every language and need no asset |

## 3. Visual contract

### 3.1 Palette

Telegram dark, with one deliberate accessibility change: text on the bright blue
primary button is dark ink, not white. White on `#2AABEE` is about 2.6:1; dark
ink is about 7:1.

| Token | Value | Use |
| --- | --- | --- |
| `WINDOW` / `CARD` | `#17212B` | rail, card surface |
| `CONTENT` | `#0E1621` | content pane behind the cards |
| `SELECTED` | `#2B5278` | selected rail row |
| `ACCENT` | `#2AABEE` | switch on, slider fill, primary button, focus |
| `ACCENT_HOVER` | `#54BEF5` | hover of the primary button |
| `TEXT` | `#FFFFFF` | names, selected labels |
| `TEXT_SOFT` | `#C9D5DF` | child labels |
| `MUTED` | `#7C90A5` | descriptions, counts, secondary labels |
| `DIM` | `#4E6072` | hints, disabled ink |
| `SEARCH` | `#242F3D` | search field |
| `TRACK` | `#3A4A5A` | switch track off |
| `CARD_HOVER` | `#1E2A36` | card header hover |
| `BODY` | `#131D28` | expanded settings well |
| `PANEL` | `#1C2733` | hamburger popover |
| `TEXT_ON_ACCENT` | `#0E1621` | label on the primary button |

Contrast, measured against the surface behind the text: white on `#17212B`
16.3:1; white on `#0E1621` 18.2:1; `#7C90A5` on `#17212B` 4.96:1 and on
`#0E1621` 5.5:1; white on `#2B5278` 7.7:1; `#0E1621` on `#2AABEE` 7.0:1.
Decorative hairlines and disabled ink are exempt.

The first draft used Telegram's `#708499` for muted text. Measured on the card
surface it is 4.2:1, below AA for the descriptions, so it was lightened one step
to `#7C90A5`. This is the only colour that differs from the reference.

### 3.2 Metrics

The window is a share of the GUI, not a fixed pixel size. At 1280×720 with GUI
scale 2 (640×360 GUI units) it is 358×223, which is 35 % of the screen area. A
separate uniform scale (`ui.menuScale`, presets 70–130 %) zooms the whole
composed window, so a player who wants a smaller menu shrinks the window, the
text and the controls together instead of squeezing the cards. The caps stop it
from becoming a page on a 4K display at GUI scale 1; the floor is the available
space when the GUI is very small.

| Metric | Value |
| --- | --- |
| Window | 56 % of width × 62 % of height; floor 300×200; cap 720×440 |
| Menu scale | presets 70–130 % in 10 % steps, default 90 %; config clamp 0.6–1.3 |
| Rail | 32 % of the window, clamped 96–168 px; also leaves 160 px of content |
| Rail top | hamburger 20 px + 8 px gap + search 18 px + 8 px |
| Rail tabs | height `(available - gaps) / count`, clamped 12–32 px, gap 2 |
| Content well | inset 4 px from the window on all sides but the rail seam |
| Content header | 40 px, shrinking to 30 px in a short window |
| Content footer | 36 px, shrinking to 28 px |
| Content inset | 12 px left, 8 px scroll gutter |
| Card | radius 10, padding 14 × 10, gap 8 |
| Setting group | plain rows flush, one `CARD` surface radius 10, dividers inset 10 |
| Switch | 40×22 track, 8 px knob radius, 18 px travel |
| Primary / ghost button | 96×24 and 84×24, radius 7 |

The rail compacts before the content does: below 48 px of search width the
search field hides and the tabs take the space. The hamburger remains, so the
popover is always reachable. Text is trimmed with an ellipsis; descriptions wrap
to as many lines as the card needs.

The scale is a pose zoom about the screen centre, where the layout already
centres the window, so no metric is recomputed and nothing drifts when the value
changes. Mouse positions are converted back through the inverse transform in
every handler, which keeps hover, clicks, drags and the wheel aligned at any
preset. On a GUI too small for the chosen zoom the effective scale is capped by
what still fits, so the window never leaves the screen. The setting is a row of
presets rather than a slider: dragging a slider changes the scale, which moves
the slider itself under the cursor, so the thumb would chase the mouse.

### 3.3 Type

One typeface, IBM Plex Sans, in regular and bold. Hierarchy comes from weight
and ink, not from a second font size: a card name is bold white, its
description is regular muted, a child label is regular soft, a section label is
bold muted with 1 px tracking. Minecraft's font renderer cannot scale a font
without blurring, so there is no per-element size ladder; the window-level scale
in §3.2 zooms the composed result for players who want a smaller menu.

## 4. Layout

```
┌──────────────────────────────────────────────────────────┐
│ ☰  [ search… ]        │  Visuals            2 features    │
│                       │ ─────────────────────────────────│
│ ● Visuals             │  ┌────────────────────────────┐  │
│ ○ Camera              │  │ ▸ Fog              [  on  ] │  │
│ ○ HUD                 │  │   Tints distance with…      │  │
│ ○ Crosshair           │  └────────────────────────────┘  │
│ ○ Interface           │  ┌────────────────────────────┐  │
│ ○ About               │  │   Aurora band      [ off  ] │  │
│                       │  │   A slow ribbon…            │  │
│ v0.3.0 · Esc          │  └────────────────────────────┘  │
│                       │        Reset          Done      │
└──────────────────────────────────────────────────────────┘
```

- The window is one rounded `WINDOW` surface. The rail is painted on it; the
  content is a rounded `CONTENT` well inset by 4 px on the top, right and
  bottom. That gives the two panes a seam without a per-corner radius
  primitive, and the well follows the window radius at every size.
- The hamburger sits at the top-left of the rail; the search field fills the
  rest of the row. Below it are the tabs, each with a letter badge, a label and
  a rounded `SELECTED` fill for the active one.
- The content header repeats the tab name in bold and a muted count
  (`2 features` / `5 results`). The footer is a ghost Reset on the left and a
  solid blue Done on the right, both 24 px tall.
- The content is a scrollable column of cards with an 8 px gap. Section
  subheaders sit between groups as small muted labels, not cards. Run of plain
  setting rows (a slider, a toggle, a choice) share one card surface: they sit
  flush with a hairline divider so a one-row section such as "Vanilla
  crosshair" reads as a card rather than a row floating on the well.
- The rail bottom holds the build tag and the `Esc` hint on every supported
  size: the 220 px window floor leaves the 26 px rail reserve they need.
- The viewport fades into the well on the side that still has content: a 22 px
  gradient whose last 4 px are fully opaque, so a card scrolled half out never
  shows the tops of sliced glyphs.

### 4.1 Layout contract

`AuroraMenuScreen#layout` runs before input and at the start of every frame. It
recomputes the window, rail, well, header, footer, tab bounds and the content
column from the current GUI size. It then places the active view with a running
cursor:

```
cursor = contentTop + lift + nudge - scroll
for each widget in view:
    gap = sameGroup(previous, widget) ? 0 : 8
    height = card.heightFor(contentWidth)
    widget.place(contentX, round(cursor + gap), contentWidth, height)
    if card: card.placeChildren()
    cursor += gap + height
```

"Same group" means both widgets are plain setting rows; feature cards always
keep the card rhythm and subheaders always separate groups. Heights are
recomputed each frame because a card's height changes while it animates. The
cursor, not a stored y, is the contract: no stale row positions and no
per-frame allocation. `measure(view)` runs the same loop to derive `maxScroll`.

## 5. Card model

### 5.1 Anatomy

A card is a `FeatureCard` with:

- an optional feature id and a switch (features only);
- a name (`feature.aurora.<id>`) and a description
  (`feature.aurora.<id>.desc`);
- an optional list of child rows (slider, choice, colour, toggle, chip,
  action, info);
- an optional action for standalone cards (HUD editor);
- an expansion state and an eased 0..1 amount.

The header is one click target: chevron + name + description. The switch is a
separate target inside the header. Clicking the header expands or collapses a
card that has children; a card without children toggles the feature. Clicking
the switch always toggles the feature. The chevron is a filled triangle that
rotates from right (collapsed) to down (expanded); cards without children have
no chevron.

The expanded body is a slightly darker well (`BODY`) inset by 8 px, with a
hairline divider above it. Child rows lose their own card surface and sit on
the well; their hover is a rounded `CARD_HOVER` at the row bounds. This is the
same grammar as Telegram's inline settings.

A child row is interactive only when its parent feature is on and its own
`enabledWhen` condition holds. The switch keeps working even when the body is
closed.

### 5.2 Accordion and animation

One card per tab is open at a time. Opening a card closes its siblings in the
same view through the card's `onOpen` callback; both animate, so the height
change is continuous. Expansion eases with `Draw.approach(..., 16, dt)` and a
smoothstep applied to the 0..1 value, about 180 ms. The body is clipped to the
animated height with a nested scissor, so children never paint over the next
card.

Card height is a pure function of the wrapped description and the open amount:

```
header = padTop + nameLine + (descLines > 0 ? gap + descLines * lineHeight : 0) + padBottom
body   = inset + padTop + sum(childHeight) + gaps + padBottom
height = header + round(smoothstep(open) * body)
```

Description wrapping is cached by width and text. Child heights are constants,
so a frame never measures a string unless the content width changed. The switch
knob animates with a separate `approach`, so toggling is visible even when the
card is collapsed.

### 5.3 Search mode

Search is a mode of the same cards, not a second widget type:

- A card matches if its name, description or any child label contains the
  query. The concatenated search text is cached per card.
- A matching card is shown forced open with all of its children. There is no
  per-card matching-subset state and no second expansion flag: the query is a
  mode, and clearing it restores the previous accordion state.
- The chevron and the header cannot collapse a card in search mode; the switch
  and the child rows still work.
- Results are grouped by tab with the tab's section header. The search view
  holds the live card objects, so a result stays in sync with the config.
- `searchTab` and a normal tab never render in the same frame, so sharing a
  card object is safe.

The empty state is a single muted `InfoRow` with a title and a hint, not a bare
blank pane.

The first draft proposed a matching-children subset and a chevron that toggled
it. Five reviews called that a second state machine for little value; the
implemented rule is simpler and easier to reason about.

## 6. Hamburger popover

The hamburger opens a text-only popover anchored under the button, 196 px wide,
28 px rows, `PANEL` surface, 12 px radius and a soft shadow. It slides down 6 px
and fades in over about 160 ms. Items:

| Item | Action |
| --- | --- |
| Reload from disk | `ConfigManager#load`, `FeatureManager#reloadFromConfig`, `applyConfig`, rebuild the menu |
| Save now | `ConfigManager#flush` |
| Open config folder | `Util.getPlatform().openPath(configManager.path().getParent())` in a try/catch |
| Copy config path | `KeyboardHandler#setClipboard`; a chat message confirms |
| Config path | muted, trimmed, read-only line at the bottom |

There is no Reset in the popover: the footer's ghost Reset is the single reset
surface, and duplicating it in the drawer was a review finding.

The popover flips above the button when the window has no room below, clamps
inside the window horizontally, and takes input precedence over the rail,
content and footer. Clicking outside or pressing Escape closes it. The colour
picker and the popover are mutually exclusive. Every action is guarded: a
failure logs once and leaves the menu open.

`FeatureManager#applyConfig()` now seeds missing ids from `defaultEnabled()` and
applies stored on/off states without saving, so a reload no longer leaves stale
feature states. No separate `reloadFromConfig` method is needed.

## 7. Input

- Escape closes the picker, then the popover, then clears the search, then
  closes the menu.
- Backspace edits the query; typing anywhere with the search field visible
  filters. Control/Alt/Super combinations are not text.
- Wheel scrolls the content under the pointer; the scroll target eases at 24/s.
- Clicking a tab clears the search and switches the view with the existing
  directional nudge.
- The whole card header is clickable; the switch is a separate hit target with
  a 4 px grace area. The popover takes precedence over everything else.
- No new keybind and no new gameplay input.

## 8. Localisation

Every visible string is a translation key in both `en_us.json` and
`ru_ru.json`. New keys in this slice:

- `feature.aurora.<id>.desc` for all 41 features;
- `menu.aurora.header.features.{one,few,many}`,
  `menu.aurora.header.results.{one,few,many}` — English repeats the plural for
  `few` and `many`; Russian uses the 2–4 form. The header counts feature cards,
  not settings rows, and hides the badge on a tab with no cards (About);
- `menu.aurora.menu.reload`, `.save`, `.folder`, `.copy_path`, `.copied`,
  `.path`;
- `menu.aurora.search.empty.hint`.

The footer's reset button is labelled `Reset` / `Сброс`, not "Reset to
defaults": the 84 px ghost button was trimming the longer label.

Descriptions are one sentence, under about 90 characters in English, and are
written to survive a 30 % expansion in Russian. The key sets must stay
identical: `MenuLanguageTest` fails the build if they diverge or if a feature
has no description. Current counts: 275 keys per language, 41 descriptions.

## 9. Performance

- No per-frame allocation in `render`, `layout` or input: description lines,
  search strings, popover labels and the scissor stack are cached or
  preallocated.
- A frame draws at most the visible cards plus one expanded body. Rounded
  rectangles are the existing `Draw` bands; no texture, shader or render target
  is added.
- Scissor push/pop uses a fixed int stack in `Draw` (depth 64) and is reset at
  the start of every frame; nested clips intersect. No `int[]` per card.
- Hover, expansion, scroll, toggle knob and the rail indicator all use
  frame-rate-independent `Draw.approach`.
- The card wrap cache invalidates only when the content width changes.

## 10. Failure modes

| Failure | Behaviour |
| --- | --- |
| Missing description key | `Language#has` returns false; the card draws no description and shrinks |
| Unknown feature id | Getter reads false, setter logs once and leaves the state; the card stays usable |
| Config reload fails | `ConfigManager` backs up and falls back to defaults; the menu rebuilds from the new tree |
| Open-folder fails | Caught, logged once, menu stays open |
| Window too small | Metrics clamp; search hides; tabs compact; text trims; no negative sizes |
| Scissor imbalance | `Draw.resetScissor()` at frame start; card body uses try/finally |
| Picker open + popover | Opening either closes the other |
| Very long Russian label | `Draw.trim` with ellipsis; descriptions wrap and the card grows |

## 11. Tests

- `MenuLanguageTest#keySetsAreIdentical` — `en_us` and `ru_ru` expose the same
  keys.
- `MenuLanguageTest#everyFeatureHasADescription` — every
  `feature.aurora.<id>` has a `<id>.desc` in English.
- The card math is checked manually against the reference; pure layout helpers
  (`Draw.wrap`, `Draw.smoothstep`, `Draw.clamp01`) are exercised through the
  menu and the existing `Draw` usage.
- Visual checks follow the manual matrix in `docs/PROJECT_PLAN.md`: vanilla,
  Sodium, Iris, Sodium + Iris; GUI scale 1, 2, 3 and 4; English and Russian;
  window resized to the floor and to the cap.

## 12. Files

| File | Change |
| --- | --- |
| `ui/menu/FeatureCard.java` | New card widget: header, switch, children, animation, search mode, `onOpen` |
| `ui/menu/MenuPopover.java` | New hamburger popover: items, path line, placement, fade |
| `ui/menu/MenuTheme.java` | Telegram palette, card/switch/button metrics, `MUTED` contrast fix |
| `ui/menu/Draw.java` | Nested scissor stack, chevron, word wrap, soft shadow, `smoothstep`/`clamp01` |
| `ui/menu/AuroraMenuScreen.java` | Window/rail/well layout, header, footer, cards, search, popover, input |
| `ui/menu/MenuButton.java` | Ghost Reset and solid Done, dark ink on accent |
| `ui/menu/ToggleRow.java`, `SliderRow.java`, `ChoiceRow.java`, `ColorRow.java`, `ActionRow.java`, `ChipToggle.java`, `InfoRow.java`, `SubheaderRow.java` | Child-row styling on the new palette |
| `ui/menu/ColorPickerPopup.java`, `HudEditorScreen.java` | Panel colours and accent |
| `feature/FeatureManager.java` | `applyConfig()` seeds missing ids and applies states without saving |
| `src/main/resources/assets/aurora/lang/en_us.json`, `ru_ru.json` | 153 new keys each (275 total) |
| `src/test/java/dev/aurora/client/ui/menu/MenuLanguageTest.java` | Key parity and description coverage |
| `CHANGELOG.md`, `README.md`, `AGENTS.md`, `docs/PROJECT_PLAN.md` | Record the slice |

No config schema change. No new mixin. No server code. No new dependency.

## 13. Phases

Delivered in this order, each buildable:

1. Theme + `Draw` helpers.
2. `FeatureCard` + `MenuPopover` (not yet referenced).
3. Screen layout, rail, header, footer, popover.
4. `TabBuilder` switched to cards; search switched to cards.
5. Row and button restyle; picker and HUD editor colours.
6. Lang keys, `MenuLanguageTest`, key-count check.
7. `./gradlew build`, `runClient`, screenshots, docs.

## 14. Acceptance

- `./gradlew build` passes with JDK 25 (compile, tests, remap).
- The window is 35 % of the GUI area whenever the caps do not bind, and fits at
  GUI scale 1, 2, 3 and 4 without clipping. At GUI scale 1 on a 1080p screen
  the 720×440 cap deliberately keeps it compact; a wider card column would be
  unreadable.
- Every scale preset shrinks the window, text and controls together, and mouse
  hover and clicks stay on the drawn control at each preset.
- The rail, search, cards, switches, footer and popover match the palette and
  spacing in §3; no graphite remnants remain.
- One card per tab expands smoothly; children are clipped during the animation;
  the switch animates its knob and colour.
- Search finds a feature by name, by description and by a child setting; the
  result opens the right card; clearing restores the previous state.
- The hamburger reload, save, folder and copy actions work; a failure does not
  close the menu.
- `en_us` and `ru_ru` key sets are identical; every new key is present in both.
- No per-frame allocation in the menu path; Spark shows no new hotspot.
- The manual matrix is checked with vanilla, Sodium, Iris and Sodium + Iris.

## 15. Alternatives considered

| Alternative | Why not |
| --- | --- |
| Keep the flat list and only recolor it | The flat list is the readability problem; colour alone does not create hierarchy |
| Telegram light theme | The reference is dark; a light menu over a dark world would glare and fight the HUD |
| A separate screen per tab | More navigation, not less; the reference keeps destinations and content visible together |
| A real drawer that covers the rail | The window is only ~422 px wide; a 196 px popover is enough and leaves context visible |
| White text on the blue primary button | Fails contrast at 9 px; dark ink keeps the Telegram hue and stays readable |
| A second font size for card names | Minecraft's font renderer would blur or need another asset; weight and ink carry the hierarchy |
| Matching-children subsets in search | A second expansion state machine, and a user could not see the setting that matched |
| Icons in the config popover | A hand-drawn icon set costs more than the panel; text rows are unambiguous |

## 16. Review resolutions

Five reviewers (design, implementation readiness, comprehension, zoom-out,
structural) read the draft. The implementation changed in these places:

| Finding | Resolution |
| --- | --- |
| Stored card positions break while heights animate | Per-frame running cursor; §4.1 is the contract |
| Search needs a matching-subset state | Matched cards are forced open with all children; no subset |
| Popover duplicates auto-reload and reset | Four actions only; the footer owns Reset |
| Global scissor state is risky | Fixed 64-level intersecting stack, reset per frame, `try/finally` |
| `MUTED` is below AA on cards | `#708499` → `#7C90A5` (4.96:1) |
| Two switch sizes in the draft | One 40×22 switch everywhere |
| No tests for the new rules | `MenuLanguageTest`; the layout stays a manual matrix |
| `0003` still describes the old menu | Superseded for layout, palette, search and motion |
| Window share acceptance ignored GUI scale | Restated in GUI units with the cap/floor behaviour |
| Drawer reset button duplicated the footer | Removed from the drawer |
