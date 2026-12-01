# 0004 — Reference parity roadmap (Nursultan 1.21.11 → Aurora 1.21.8)

- **Status:** Stage 0, stage 1, the stage 1.5 follow-ups (block outline,
  swing animation, stats HUD, keystrokes, clear weather, hide hand, item physics,
  inventory highlighter, jump circle, conical hat, vanilla crosshair size, 62 %
  menu), the stage 2 HUD editor and two stage 4 slices (the aurora band and the
  world markers) implemented in `feat/white-menu`; later stages proposed
- **Date:** 2026-11-27, revised 2026-11-30
- **Depends on:** `0001-architecture.md`, `0003-menu-ui.md`
- **References:** `references/nursultan` (decompiled 1.21.11 client),
  `references/func/w1ld-deliverable` (decompiled 1.21.8 client with Yarn names),
  `references/arr` (decompiled 1.21.8 client, obfuscated names),
  `references/rock` (decompiled 1.21.4 client, the world-marker survey)

## Why

The reference client is a useful catalogue of visual and quality-of-life ideas:
HUD composition, menu structure, module settings, camera effects and small
rendering tricks. Aurora can grow faster by studying it, but it cannot consume it
as source code.

This note fixes the rules for that work and the order in which features land.

## Version gap

The reference targets **1.21.11 with Yarn names**; Aurora targets **1.21.8 with
official Mojang mappings**. Three consequences:

1. **No copy-paste.** Class names, method names and several rendering
   signatures differ (`DrawContext` vs `GuiGraphics`, changed widget and
   `Screen` APIs). Every idea is re-implemented against the 1.21.8 sources and
   verified with `genSources`.
2. **No binary reuse.** Mixins and accessors are written for Aurora's own target
   classes, never lifted from the reference.
3. **Ideas still transfer.** Layout, interaction models, module taxonomy and
   visual treatment are version-independent. That is what we take.

The version gap is therefore an inconvenience, not a blocker. A feature is
scheduled only after its 1.21.8 API is confirmed.

## Licensing and scope

The reference is a third-party closed-source client. Treat the decompiled tree as
**all rights reserved**: read it for behaviour and architecture, do not reproduce
its code, names, assets or strings. Aurora ships original implementations.

Cheats stay out of scope, as required by `AGENTS.md`: no AimAssist, AttackAura,
ChestStealer, Scaffold, Tracers, ESP, Backtrack, FreeCamera through walls,
reach or movement changes. The filter is simple: if the server can observe a
different player, it is not a visual feature.

## Stages

### Stage 0 — Menu shell (done)

- Centred graphite window on 62 % of the GUI, capped at 560×340, over a lightly
  blurred world, six tabs on a left rail with a sliding indicator, one scrollable
  content column, Reset/Done footer.
- Own typeface, flat rows, no cards, one light accent, no vanilla furniture.
- Anti-aliased corners: inset table for small radii, half-pixel arc sampling for
  the window and the picker.
- Revisions after reading the 1.21.8 reference's ClickGUI (behaviour only, no
  code): a build tag behind a hairline divider in the header, a list that nudges
  in from the side of the rail a tab came from instead of cutting, a smootherstep
  entrance, and a secondary footer action on a flat ghost surface instead of
  being invisible until hover. Its 686×462 window, 3×210 card grid and bottom tab
  strip were deliberately not taken: the rail plus one column is what keeps
  Aurora readable as the feature set grows.
- Acceptance: GUI scale 1–4, windowed and fullscreen, vanilla and Sodium/Iris.

### Stage 1 — Visual parity (done)

Fair-play modules taken from the reference catalogue, each re-implemented for
1.21.8 and gated by a feature flag:

- **World:** time of day preset, fullbright, fog colour and density.
- **Camera:** view-model offset and scale, aspect ratio presets plus a custom
  value.
- **Particles:** density multiplier.
- **Removals:** fire overlay, water overlay, vignette, pumpkin overlay,
  scoreboard.
- **HUD modules:** watermark, active effects, armour durability, death
  coordinates.
- **Privacy:** streamer mode hides nametags.

Excluded on purpose: aim assist, attack aura, chest stealer, scaffold, tracers,
ESP/block ESP, freecam, reach or movement changes, custom capes, shaders,
custom skyboxes, jump/kill effects, item release, shulker preview, projectile
arrows. A colour tint over the vanilla sky is not a custom skybox and lands in
Stage 1.5. The reference implementations of the excluded modules are
documentation only.

### Stage 1.5 — Reference follow-ups (done)

Modules from the Wild, Ghost and arr catalogues that stage 1 did not cover, plus
three fair-play additions the survey did not contain:

- **Block outline.** Own colour, opacity, thickness and an optional glide
  between blocks. 1.21.8 has no usable line width — `RenderSystem#lineWidth`
  stores a value no pipeline reads and the core profile clamps lines to one
  pixel — so every edge is drawn as a camera-facing quad whose width scales with
  distance. Full cubes may glide; stairs, fences and panes are drawn exactly,
  because interpolating a voxel shape would put edges where the block has none.
  The outline is submitted in the same pass vanilla uses, so it can never be
  painted twice or show through a wall.
- **Swing animation.** Four presets (vanilla, smooth, swipe, spin) plus size and
  speed. The presets replace the transform inside `swingArm` with the vanilla
  offsets and a different rotation curve, so the hand always returns to the
  place the vanilla pose pop expects. Speed scales
  `LivingEntity#getCurrentSwingDuration` for the local player only: the attack
  cooldown and everything the server sees stay untouched.
- **Stats HUD.** FPS, ping, coordinates and facing in the bottom-right corner,
  the one HUD area vanilla leaves empty. Lines are rebuilt on the client tick
  and only when their value changed, so a still player allocates nothing.
- **Item physics.** A dropped item that is resting on a block is drawn flat and
  without the hover bob, so it reads as lying on the ground instead of standing
  in the air. Airborne items keep the vanilla tumble. The ground flag rides on
  the render state through a one-boolean duck interface, because 1.21.8 renders
  from an extracted state and no longer passes the entity.
- **Inventory highlighter.** A tint behind items in container slots, resolved
  from the stack (elytra, totem, potion, golden apple, ender pearl, shulker,
  firework, enchanted), with fill, glow and gradient styles, one shared opacity
  and a colour per category. It runs at the head of `renderSlot`, so it can
  never cover an icon or a stack count, and it works in every container without
  slot-index assumptions.
- **Jump circle.** An expanding ring left at the take-off point when the local
  player jumps, drawn as a flat quad strip in the entity pass through the
  existing debug-quads pipeline. The ring does not follow the player, so it
  reads as a shockwave on the ground; colour and radius are configurable.
- **Vanilla crosshair size.** A 0.5–3× scale applied to `GuiGraphics#pose()`
  around the GUI centre while the custom crosshair is off, so players who want
  the vanilla shape can still resize it. The row is dimmed while the custom
  crosshair is on.
- **Conical hat.** A cosmetic cone and brim above the local player's head in
  third person, tilted by the head's pitch and shaded against a fixed
  world-space light. It is drawn in the entity pass from a static angle table,
  never appears in first person, spectator mode or while invisible, and sends
  nothing to the server.
- **Wings.** A pair of five-feather fans on the local player's back in third
  person, built from the yaw basis so the feathers stay behind the body instead
  of turning with the camera. Each feather is a flat quad emitted with both
  windings, because a single winding disappears when the camera orbits to the
  other side, and a small rotation around the spine axis gives the flap. It is
  off in first person, spectator mode, invisibility and elytra flight, and sends
  nothing to the server.
- **Keystrokes.** WASD, both mouse buttons and the space bar as chips on the
  middle of the left edge, with an optional CPS readout. Key state is read from
  the key mappings every frame, so a chip cannot drift from what the game
  thinks is held; clicks come from `MouseHandler#onPress` and are counted only
  while no screen is open. A pressed chip is the same light accent the menu uses
  for an on control, so the block reads at a glance without colour coding.
- **Clear weather.** `Level#getRainLevel` returns zero on the client while the
  feature is on. Thunder, `isRaining`, sky and cloud darkening, fog and the rain
  particles all derive from that value, so one injection clears the whole
  weather stack. The `ClientLevel` guard keeps the integrated server's weather
  untouched, and nothing is sent to the server.
- **Hide hand.** Cancels `ItemInHandRenderer#renderHandsWithItems`, which draws
  only the first-person hands. The held item in the world, other players and the
  HUD are untouched.
- **Sky tint.** `ClientLevel#getSkyColor` and `getCloudColor` return a blend of
  the vanilla colour and a configured sky/cloud colour, at a strength from 0 to
  100 %. The mixin sits on `ClientLevel`, so the integrated server and the
  weather stay vanilla; fog, light and biome blending are separate paths and are
  not touched. A shader pack draws its own sky and may ignore the values, in
  which case the tint is simply inert — the same yield Aurora takes elsewhere.
- **Block overlay.** A translucent fill over the targeted block, sharing the
  outline's `renderBlockOutline` hook. Only the faces pointing at the camera are
  submitted, so a translucent surface is never blended twice by its own back
  side, and the box is inflated by 0.002 blocks so it cannot z-fight with the
  block's own faces. When the custom outline is off the vanilla one is allowed to
  continue; when both are on they are drawn in one pass and the vanilla call is
  cancelled.
- **Hide potion particles.** `ParticleEngine#createParticle` returns null for
  `ParticleTypes.ENTITY_EFFECT`, the coloured swirls of active effects. Other
  particles, including the density multiplier, keep working. `AMBIENT_ENTITY_EFFECT`
  does not exist in 1.21.8, so one type check covers the whole feature.
- **Hide nether-portal overlay.** Cancels `Gui#renderPortalOverlay`, the purple
  wash drawn while `portalEffectIntensity` is above zero. It is a screen overlay
  like the water one, so the world, the fog and the player's portal state stay
  untouched. The nausea overlay is deliberately left alone: it changes how well
  the player can read the screen and sits close to an advantage.
- **Dawn fog.** A warm blend of the fog colour around sunrise (23000) and sunset
  (13000), with a smooth 1600-tick band and a 0–100 % strength. The band is driven
  by the world day time rather than `cos(sunAngle)`, because the vanilla sky
  colour is a non-linear remap of the day fraction, so the cosine would put the
  peak at the wrong tick. When the time changer is on the preset time is used
  instead, so a locked clock does not show a dawn that is not in the sky. The
  blend is skipped indoors and in dimensions without a sky, where a warm horizon
  would read as a bug, and it composes with the custom fog colour instead of
  replacing it.

All are off by default, fail soft through `require = 0`, and are reachable from
the HUD and Visuals tabs.

### Wild 1.21.8 visual catalogue (survey)

The second reference ships a `modules.tsv` that maps every ClickGUI name to a
source file, so its `Visuals` category can be classified without guessing. Of
its 33 entries, these are portable to Aurora because the server cannot observe
them:

| Reference module | Idea worth taking | Where it lands |
| --- | --- | --- |
| `BlockOutline` | Outline colour, thickness and shape of the targeted block | Done (Stage 1.5) |
| `Animations`, `Swing Animation` | View-model swing presets and swing speed | Done (Stage 1.5) |
| `Hands` | Hand FOV, offset and scale beyond the current slider set | Stage 3 |
| `ItemPhysic` | Resting dropped items lie flat instead of hovering upright | Done (Stage 1.5) |
| `VisibleEating` | Eating/drinking animation visibility | Dropped (user decision) |
| `AtmoDawnFog`, `WorldTweaks` | Dawn fog and cloud/sky tweaks | Sky tint and dawn fog done (Stage 1.5) |
| `Hud` | Extra fair HUD modules (ping, FPS, coordinates, potions) | Stats HUD done (Stage 1.5); more in Stage 2 |
| `JumpCircle`, `ChinaHat` | Purely cosmetic, off by default | Both done (Stage 1.5) |
| Highlighter (Modrinth) | Category tint behind inventory items | Done (Stage 1.5) |

Excluded: `AncientXray`, `BlockESP`, `ESP`, `GlowESP`, `TargetESP`, `Chams`,
`NameTags` (see-through / information advantages), `Predictions`, `ProtectInfo`
(combat or server-state information), `Trails`, `Arrows` (projectile tracking),
`Stardust`, `MotionBlur` (own shaders, Iris-hostile), `Screens` (needs a server),
`ColorPlus` and `Menu` (their own UI stack).

Their menu is not a source of code either: it renders through custom
`RenderPipeline`s and MSDF font atlases, which 1.21.8 GUI render states cannot
express per quad. Only the interaction model — one flat list, a rail, a sliding
selection — was taken.

### Stage 2 — HUD editor (done)

- **Anchors.** Each movable module stores one of six anchors (three rows by two
  columns) plus an offset in GUI pixels. The anchor is resolved before drawing,
  so a bottom-right readout stays bottom-right when the window or GUI scale
  changes. Origins are clamped into the screen, so an offset saved on a larger
  window can never push a module out of reach.
- **Modules.** The watermark, effects, armour, stats and keystrokes blocks
  implement `HudModule`: measure with `hudWidth`/`hudHeight`, draw at an origin
  with `renderAt`. The HUD layer still comes from `HudElementRegistry`, so the
  layout is applied inside the existing lambdas: no new mixin and no change to
  the vanilla render conditions.
- **Editor.** `HudEditorScreen` opens from a flat action row in the HUD tab,
  keeps the world visible and unpaused, and draws every module in place inside a
  thin box. The name appears on a chip only for the module under the pointer, the
  dragged one or the selected one: five permanent chips collide at the top-left,
  where two modules are stacked by default. A module with nothing to draw (no
  armour, no active effect) becomes a stand-in box sized to its own name, so it
  is still visible and draggable. Dragging previews the position and snaps to the
  nearest anchor on release; right-click resets one module, `R` resets all, and
  the arrow keys nudge by one pixel (ten with Shift). Only modules that opt into
  `HudModule` appear; the hit marker and crosshair are centred feedback and stay
  fixed. While the editor is open `HudManager` suspends its own module layers,
  because the editor draws them itself to preview positions the config does not
  have yet; without that every module would be drawn twice.
- **Persistence.** `HudLayout` lives in `AuroraConfig.HudModules`, validated and
  clamped in `ConfigManager`. A config written before the editor gets the
  default layout, and the editor writes the file immediately after a change.

### Stage 3 — Crosshair and hit feedback polish

- Per-style dot, opacity, and dynamic hide while a container is open.
- Hit marker: optional damage-scaled flash.
- All drawing stays in `CrosshairRenderer` with a cached mask.

### Stage 4 — Atmosphere (Iris-aware)

- Sky tint and fog presets beyond the current colour/density pair, isolated in
  `atmosphere/`.
- Aurora band (first slice, done): one ribbon in the northern sky, own texture,
  strength, elevation and two colours; drawn in its own `RenderPass` with the
  celestial pipeline, so it is additive, depth-write-free and always behind
  terrain. See `0005-atmosphere.md`.
- World markers (done): a local waypoint beam with a distance label and a TNT
  fuse card, taken from the Rockstar survey. Both respect depth, so terrain hides
  them; nothing is shared, tracked or sent. See `0006-world-markers.md`.
- Detect Iris/Sodium and yield instead of assuming a vanilla render path.
- Data-driven presets, an off switch and a quality tier.

### Stage 5 — Polish

- Notification toasts for feature changes (optional, off by default).
- Streamer mode extended to the server address in Aurora UI.
- Config export/import as a single JSON file.

## Performance budget

Every stage must hold the existing budget:

- No allocation in `render`, `tick` or mixin hot paths.
- Cache strings, masks and colour conversions; recompute only on change.
- No per-frame `String.format`, no streams in render code.
- One mixin per concern, `require = 0`, fail soft and log once.
- Measure with Spark before claiming an improvement.

## Out of scope

Combat automation, movement automation, ESP/tracers, storage access, packet
manipulation, and anything that changes what the server sees. The reference
modules in those categories are documentation only.

## Acceptance

- `gradlew build` green, unit tests for config and pure math.
- Manual matrix row for every visual feature: vanilla, Sodium, Iris,
  Sodium + Iris; GUI scale 1–4; windowed and fullscreen.
- `en_us` and `ru_ru` updated together.
- `CHANGELOG.md` and this note updated before the PR.
