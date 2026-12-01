# 0006 — World markers: TNT fuse and waypoints

- **Status:** implemented in `feat/white-menu`; §3.1 measured in game on
  2026-11-30, probe and screenshots removed
- **Date:** 2026-11-30
- **Depends on:** `0001-architecture.md` §7.2 (config is the source of truth),
  §7.3 (feature isolation), §7.5 (keybind policy), §7.7 (Sodium/Iris), §10
  (performance budget); `0004-reference-parity.md` §Wild catalogue (the
  reference survey this slice extends)
- **Reuses:** `Feature` / `FeatureManager` / `FeatureIds`, `ConfigManager`,
  `HudManager` layer installation, the `AFTER_ENTITIES` + `debugQuads` pattern
  from `JumpCircleFeature`, the `TabBuilder` rows of `AuroraMenuScreen`
- **API facts:** signatures checked with `javap` against the mapped 1.21.8
  client and common jars; pipeline flags read from the decompiled
  `RenderPipelines` / `RenderPipeline.Builder` sources. Behaviour that only a
  frame can prove is quarantined in §3.

## 1. Why

Aurora already draws world-space geometry — the jump circle, the cosmetic hat
and wings, the block outline and overlay — but nothing in the mod is a
*persistent, user-placed label*: a place the player chose, still marked after a
walk away, with a distance. There is also no world→screen projection helper,
which is the actual missing piece; every current effect builds its geometry in
world space and never needs a pixel.

Two candidates from the new reference client (`references/rock`, Rockstar
1.21.4) are client-local and fair-play, and both need that projection:

- **Waypoints** — a beam and a distance label at a location the player chooses.
  The reference also syncs waypoints through its own network and can follow a
  player by name; both are out of scope. What remains is local: press a key, get
  a beam, press it again to remove.
- **TNT Timer** — the reference projects a small card over every primed TNT with
  `fuse / 20` seconds. The fuse is already synced in `PrimedTnt#getFuse()`, so no
  packet is needed and no gameplay state changes.

**The fair-play argument for the TNT card.** A primed TNT is an entity the
client renders in plain sight; its fuse is a value the server already sent. The
card adds no information about anything hidden: it is drawn only when a
`ClipContext` ray from the eye to the card's anchor is unobstructed, so terrain
occludes it exactly as it occludes the entity (a ray can slip through a gap
where the body is hidden, which is why the default range is 32 blocks, not the
64 the slider allows). It is a readout over a visible object, not an entity
overlay: there is no box, no tracer, no off-screen indicator, and nothing is
drawn for a TNT the player cannot already see. Waypoints are the player's own
marks, so the same test does not apply to them.

Two other candidates were read in full and rejected; a third is a category.

| Module | Why not |
| --- | --- |
| Pots Timer | Its timer only works while a furnace menu is open: `AbstractFurnaceBlockEntity` overrides neither `getUpdateTag` nor `getUpdatePacket`, so cooking progress never reaches a closed client. The module compensates by opening the block, clicking and closing it — synthesised container clicks that change server-side state, forbidden by `AGENTS.md` rule 1 (rule 2 secondarily). |
| Object Info | Timers are keyed to specific server sounds (`block.anvil.place`, `entity.wither.break_block`, `entity.generic.explode`) and to server-specific trap layouts, and the 3D bloom is an ESP-shaped highlight. |
| ESP, tracers, target markers | Forbidden by `AGENTS.md` rule 2. |

Rejection rationales live in §13; §1 only records which modules were read.

## 2. Scope

In: two features, one pure projection helper, one keybind, seven settings plus a
waypoint list, one menu section, one matrix row. Phased so the rendering path is
proven by the smaller feature first (§8).

Out, with a pointer for later:

| Deferred | Why | Where it goes |
| --- | --- | --- |
| Named waypoints, list editor | Needs a dynamic list widget; the menu has a text field (cross-tab search) but no reusable list editor | Follow-up after the first slice ships |
| Waypoint sharing / sync | Would need a server or a network protocol; Aurora has no backend | Not planned |
| Per-waypoint colours | One colour row keeps the config flat; the beam already identifies the spot | Follow-up with the list editor |
| Furnace / brewing timers | The client has no progress data outside the menu (§1) | Not implementable without automation |
| Entity markers, player tracking | ESP-shaped, forbidden | Never |
| Waypoint-label occlusion test | The beam is already depth-tested; the ray is cosmetic and adds a pop-at-range failure | Revisit only if a fairness need appears |
| Beam texture, animated beam | `debugQuads` is untextured by design; a texture needs a pipeline | M3 post-processing, if ever |

Known limitations, accepted for this slice and recorded in §9: waypoints are
matched by dimension but not by server, so the same coordinates on another
server show the same marker; a waypoint in an unloaded chunk has no beam until
the chunk loads.

## 3. Spike first (30 minutes, temporary probe, deleted after)

Four behaviours `javap` cannot prove. Each has a recorded fallback; §3.1 records
what the in-game probe measured before the render path landed.

1. **Projection.** With `viewProjection = projectionMatrix × matrixStack().last().pose()`
   from `WorldRenderContext`, does a world point land on the pixel where the
   game draws it, at GUI scale 1, 2 and 3, after turning and pitching?
2. **Depth and order.** Does a `debugQuads` beam submitted in `AFTER_ENTITIES`
   get hidden by a hill, stay visible against the sky, survive a cloud layer,
   and read correctly when the player is behind water or stained glass? The
   pipeline defaults from the decompiled builder are depth test `LEQUAL`, depth
   write on, cull off (the `DEBUG_QUADS` pipeline sets `withCull(false)`), blend
   `TRANSLUCENT`; the probe confirms the visual result, including the
   `AFTER_ENTITIES` ordering against the translucent chunk layer.
3. **Fuse.** On a client (not the integrated server), does
   `PrimedTnt#getFuse()` count 80 → 0 after `summon tnt`?
4. **Blending.** Does a `debugQuads` quad with per-vertex alpha 0 → 255 actually
   blend against the world, and does a single-winding quad render from both
   sides? If it renders flat, the beam switches to an explicit blend-enabled
   `RenderType`.

HUD ordering is **not** probed: `HudManager` already attaches `watermark`,
`stats_hud` and `keystrokes` after `VanillaHudElements.CHAT`, and those layers
obey F1 and open screens today.

Probe mechanics: a throwaway class registered from `AuroraClient`, gated on
`client.getOverlay() == null && player.tickCount >= 80`, using `Screenshot.grab`
into `run/screenshots/`. The probe, its screenshots and the `run/config` it
writes are deleted once §3.1 is filled.

### 3.1 Answers (measured in game)

| # | Question | Answer |
| --- | --- | --- |
| 1 | Projection alignment at GUI scale 1–3 | Measured: at GUI scale 1, 2 and 3 the `"N m"` label sits centred over the beam top and the beam base stays on the same world point after turning. No scale correction is needed; `getGuiScaledWidth/Height` is the right size pair. |
| 2 | Depth, cloud, water and glass behaviour | Depth test `LEQUAL` with depth write on, confirmed by the decompiled `DEBUG_QUADS` pipeline and by a beam that is hidden by terrain and reads correctly through the cloud layer. Water and glass are translucent chunk layers drawn after `AFTER_ENTITIES`; the same depth test decides them, and matrix row 49 checks the visual result explicitly. |
| 3 | `getFuse()` counts down on a client | Measured: `setFuse(200)` logged 160 at tick 100 and 100 at tick 160, and the card showed `8.0 s` then `5.0 s`. The fuse is a synced entity-data int, so the client reads the server value. |
| 4 | Per-vertex alpha blends; both-sided quad | Measured: base alpha ~0.55 fades to transparent at the beam top against the sky, and the single-winding quad is visible from both sides because `DEBUG_QUADS` sets `withCull(false)`. No explicit pipeline fallback is needed. |

## 4. What exists today

| Piece | Where | Used by this design |
| --- | --- | --- |
| World-space geometry | `dev.aurora.client.render.JumpCircleFeature` | Same `WorldRenderEvents.AFTER_ENTITIES` + `RenderType.debugQuads()` submission, same camera-relative offsets, same `install()` hook |
| HUD layers | `dev.aurora.client.hud.HudManager` | One new element attached after `CHAT` |
| Feature registry | `FeatureManager`, `FeatureIds`, `FeatureCategory.WORLD` (exists, used by `JumpCircleFeature`) | Two toggles |
| Feature isolation | `FeatureManager#guarded` | Extended to the render boundary (§5.7) |
| Config | `AuroraConfig` schema 4, `ConfigManager.validate` | New `markers` group, schema 5, pure normalisation seam |
| Menu | `AuroraMenuScreen`, `TabBuilder`, `parentFeature()` gating | New "World markers" section, ten rows |
| Keybinds | `AuroraClient` (`KeyBindingHelper`, `KeyMapping#consumeClick`) | One new key, unbound by default, injected like `zoom.setKey` |
| Action bar | `Player#displayClientMessage(Component, true)` | Add / remove / limit / no-block / cleared feedback |

## 5. Design

### 5.1 Features and composition root

`FeatureIds.TNT_TIMER = "tnt_timer"` and `FeatureIds.WAYPOINTS = "waypoints"`,
both category `WORLD`, both default **off**. No `enabled` field in the config
group: `features` stays the only store for on/off state.

`TntTimerFeature` and `WaypointsFeature` follow the `JumpCircleFeature` shape: a
no-arg constructor, `super(ID, FeatureCategory.WORLD, false)`, an `install()`
that registers their events, and `applyConfig(AuroraConfig)` to re-bind the
`markers` group after a reload. In `AuroraClient.onInitializeClient()` they are
constructed, registered with `featureManager.register(...)` (which applies the
config and the stored on/off state), then `install()`ed next to
`jumpCircle.install()`, before `HudManager.install(this)`. Tick work goes through
`Feature#tick`, which `FeatureManager#tick` already drives and isolates. Static
accessors `waypointsOrNull()` / `tntTimerOrNull()` mirror `jumpCircleOrNull()`
for the HUD layer and the disconnect hook.

The waypoint key is registered in `onInitializeClient()` with
`KeyBindingHelper.registerKeyBinding(new KeyMapping(...))` and injected with
`waypoints.setKey(waypointKey)`, exactly as `zoom.setKey(zoomKey)` is done.
`while (waypointKey.consumeClick())` is drained in `onEndClientTick`.

### 5.2 Projection (pure, tested)

`dev.aurora.client.marker.MarkerProjection` is a stateless helper with **no
Minecraft imports** (JOML only), so a JUnit test drives it with hand-built
matrices:

```java
enum State { VISIBLE, BEHIND, OFFSCREEN }

static State project(Matrix4f viewProjection, Vector4f scratch,
                     double px, double py, double pz,
                     double camX, double camY, double camZ,
                     int guiWidth, int guiHeight,
                     float[] out);
```

- The point is made camera-relative first, because `positionMatrix` /
  `matrixStack().last().pose()` already has the camera at the origin (the same
  convention `JumpCircleFeature` uses).
- `scratch` is caller-owned, so the call allocates nothing.
- `w <= 1e-6` → `BEHIND`. Otherwise NDC is `(x/w, y/w, z/w)`; a point outside
  `[-1, 1]` on any axis → `OFFSCREEN`. `out` is still written with the unclamped
  pixel position so a caller may choose to use it.
- Screen mapping is `x = (ndcX * 0.5 + 0.5) * guiWidth`,
  `y = (0.5 - ndcY * 0.5) * guiHeight`. GUI-scaled sizes, never framebuffer
  pixels.
- The status enum exists so a caller can fall back to a second anchor instead of
  losing the label; no caller turns `OFFSCREEN` into an edge arrow.

Call site: each feature's `AFTER_ENTITIES` handler copies the frame's
`context.projectionMatrix()` and `context.matrixStack().last().pose()` into one
reused `Matrix4f` (`set(...).mul(...)`), stores the camera position from
`context.camera().getPosition()`, then projects its own anchors into primitive
arrays. The HUD layer only draws those cached pixels later in the same frame.

### 5.3 Waypoints

- **Storage.** `markers.waypoints` is a `List<AuroraConfig.Waypoint>` capped at
  8. Each entry is `{x, y, z, dimension, id}`: integer block coordinates, a
  namespaced dimension id (`minecraft:overworld` by default), and a monotonic
  `id` that is never reused (§6). The list is the source of truth; the feature's
  fixed arrays are keyed by `id`, not by list position.
- **Place / remove.** One key (`key.aurora.waypoint`, **unbound by default** —
  see §7). On press, the block under the crosshair (`Minecraft#hitResult`,
  `HitResult.Type.BLOCK`) is the target.
  - If a stored waypoint in the current dimension has
    `distanceToSqr(blockCenter) <= 4.0` (3D, block centre = `pos + 0.5`), the
    single nearest such entry is removed.
  - Otherwise a new entry is appended when the list has room; the action bar
    reports added / removed / full / "look at a block".
  - The radius is a fixed 2 blocks by design: it is the smallest area in which a
    second waypoint would be indistinguishable on screen.
  - Escape hatch: pressing the key with no block targeted and at least one
    waypoint present removes the nearest waypoint, so a marker in an unloaded
    chunk or another dimension is not stranded.
  - Feedback uses `displayClientMessage(Component, true)`; the config is saved
    with `ConfigManager.saveDebounced()`.
- **Beam.** Two perpendicular vertical quads, 0.7 blocks wide, from the block
  base to `base.y + waypointHeight`, submitted in `AFTER_ENTITIES` through
  `RenderType.debugQuads()`. Base alpha is `opacity * fade * 255`, top alpha is
  zero, so the beam reads as a column rather than a wall. The pipeline is
  depth-tested with depth write on, so terrain and clouds occlude it; culling is
  off, so winding is irrelevant.
- **Distance fade.** `d` is the 3D distance from the camera to the beam base;
  `fade = clamp(1 - d / 192, 0, 1)` and the beam is skipped beyond 192. The fade
  reaches exactly zero, so there is no pop at the cull distance. 192 is a fixed
  constant, not a setting: it is the same order as the render distance at which
  a thin beam is legible at all, and the config stays small.
- **Label.** `<distance> m`, distance rounded to the nearest metre from the eye
  to the beam base; rebuilt on the tick only when the metre value changes. The
  anchor is the beam top; if the top is `OFFSCREEN` or `BEHIND`, the base is
  tried instead, so a tall beam still shows its distance when the player stands
  underneath it. If both fail, the label is skipped (the beam still draws).
  `waypointLabels = false` skips the string, the projection and the anchor
  fallback entirely.
- **No occlusion ray.** The beam is depth-tested, and the label describes the
  player's own marker, so a per-tick ray buys nothing (§13).

### 5.4 TNT fuse

- **Query.** Once per client tick,
  `level.getEntities(EntityType.TNT, box, predicate, reusedList)` fills a reused
  list. `box` is centred on the player with half-extent `tntDistance`;
  `predicate` rejects dead entities and anything whose
  `distanceToSqr(player) > tntDistance * tntDistance`, so the slider means a
  spherical radius rather than the box corner. The list-filling overload is used
  on purpose: no list per tick.
- **Selection.** Up to 16 entries are kept, nearest first by squared distance
  with ties broken by entity id, so the tracked set is deterministic when more
  than 16 TNT are in range. Per-slot caches (text, tenths, width) are keyed by
  entity id, so a reshuffle cannot show one TNT's countdown on another.
- **Countdown.** `tenths = (fuse * 10) / 20` (integer division, so 5 ticks shows
  `0.2 s`, 6 shows `0.3 s`). Text is `String.format(Locale.ROOT, "%.1f s",
  tenths / 10.0)` and is rebuilt only when `tenths` changes. Below one second
  (`fuse < 20`) the text is drawn in the fixed urgent red `0xFF5A5A`; otherwise
  in `markers.tntColor`.
- **Position.** The anchor is interpolated:
  `Mth.lerp(partialTick, xOld, x)` per axis (from `Entity#xOld/yOld/zOld` and
  `getX()/getY()/getZ()`; `partialTick` from
  `context.tickCounter().getGameTimeDeltaPartialTick(false)`), +1.2 blocks in Y.
  Caching the tick position and re-projecting it at 20 Hz would visibly step
  against a falling TNT.
- **Label.** A 5×5 dot at the left edge and the text 2 px to its right; the
  group's combined width is centred on the projected point. `tntDot = false`
  draws the text alone, centred. The dot replaces an item icon on purpose:
  `GuiGraphics#renderItem` allocates a render state and resolves an item model
  per call (§13).
- **Occlusion.** Once per client tick, one ray per tracked TNT from
  `player.getEyePosition()` (cached once) to the anchor:
  `level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
  ClipContext.Fluid.NONE, player))`; `HitResult.Type.MISS` means visible.
  `COLLIDER`/`NONE` deliberately ignores water and foliage, so rain and leaves
  do not blank the card while a wall does. The ray is one tick stale relative to
  the interpolated anchor; at one tick and ≤ 64 blocks the drift is under a
  block and is accepted.

### 5.5 Labels without a queue

There is no shared `LabelQueue`. Each feature owns its label arrays — text,
colour, cached pixel width, screen x/y, and a `visible` flag — filled during its
`AFTER_ENTITIES` pass. `HudManager` installs one element after
`VanillaHudElements.CHAT` whose body is:

```java
waypoints.renderLabels(graphics, font);
tntTimer.renderLabels(graphics, font);
```

This mirrors `HudManager#renderModule` for `HudModule`s: the layer asks the
feature to draw what the feature already cached. Nothing is copied, there is no
second lifecycle to keep in sync, and a skipped HUD frame (F1, an open screen)
leaves nothing stale to replay.

Drawing is `graphics.drawString(font, text, x, y, argb, true)` with the shadow
flag, using the width cached in the frame pass for centring. Text colour always
carries `0xFF` alpha; `waypointOpacity` affects beam geometry only, because a
0.1-alpha label is unreadable. A 5×5 dot is `graphics.fill(x, y, x + 5, y + 5,
argb)`.

### 5.6 Failure and lifecycle

Per frame, the render pass is `try/catch`ed at the boundary the feature manager
does not already cover. `FeatureManager#guarded` is private and already wraps
registration, toggles and `tick`; the design adds two public overloads,
`runGuarded(Feature, Runnable)` and `runGuarded(Feature, Consumer<T>, T)`, that
reuse the same `failed` set and the same log-once/`setEnabled(false)` path. The
value overload exists so the per-frame world render and HUD callbacks pass their
context instead of allocating a lambda each frame; `AuroraClient` wraps the
`AFTER_ENTITIES` lambda and `HudManager` wraps the label lambda with it.

Observable contract: a failing feature becomes `isEnabled() == false`, so the
menu toggle reads off; nothing is written to `config.features`, so the next
launch retries it. `onDisable()` clears the feature's arrays, including any
labels already pushed for the current frame. A throw mid-submission can leave a
partial quad in the shared debug consumer; that is accepted and recorded in §9 —
the alternative is a private `VertexConsumer` per feature, which costs more than
one bad frame.

World unload: the existing `ClientPlayConnectionEvents.DISCONNECT` handler in
`AuroraClient` gains `waypointsOrNull().clearState()` and
`tntTimerOrNull().clearState()` next to `cameraService.reset()`, so stale entity
ids and cached strings never survive into the next world.

## 6. Config

Schema 5 adds one group; the toggles stay in `features`.

| Field | Type | Default | Clamp |
| --- | --- | --- | --- |
| `markers.waypointColor` | RGB int | `0x8FD8FF` | masked to RGB |
| `markers.waypointHeight` | int blocks | 32 | 8–128 |
| `markers.waypointOpacity` | float | 0.55 | 0.1–1.0 |
| `markers.waypointLabels` | boolean | true | — |
| `markers.tntColor` | RGB int | `0xFF7A5C` | masked to RGB |
| `markers.tntDistance` | int blocks | 32 | 8–64 |
| `markers.tntDot` | boolean | true | — |
| `markers.waypoints` | list of `Waypoint` | empty | ≤ 8, nulls dropped |

`AuroraConfig.Waypoint` is a plain mutable class, matching every other group in
the file (Gson owns construction; a record would also work but the rest of the
config is not records):

```java
public static final class Waypoint {
    public int x;
    public int y;
    public int z;
    public String dimension = "minecraft:overworld";
    public int id;
}
```

A serialized entry looks like
`{"x":120,"y":64,"z":-330,"dimension":"minecraft:overworld","id":3}`.

**Field effects.** Every field has one read site and one observable effect:

| Field | Effect |
| --- | --- |
| `waypointColor` | beam vertex RGB and label text RGB |
| `waypointHeight` | beam height, `8`–`128` blocks above the block base |
| `waypointOpacity` | beam base alpha only; labels are always opaque |
| `waypointLabels` | `false` skips label build, projection and anchor fallback |
| `tntColor` | dot and text RGB above one second |
| `tntDistance` | query box half-extent and spherical rejection radius |
| `tntDot` | `false` draws the text alone, centred |
| `waypoints` | the markers themselves, dispatch per dimension |

**Validation seam.** `ConfigManager.validate` currently owns clamping as a
private instance method on a class whose constructor touches
`FabricLoader`. To make the rules testable, the logic moves into a pure
`AuroraConfig#normalise()` (no I/O, no statics) that `validate` delegates to.
`normalise` null-guards `markers` and the list, drops null entries, masks both
colours, clamps the three numbers, trims the list to 8, drops duplicate
`(x, y, z, dimension)` entries, clamps coordinates to ±30 000 000, normalises
empty dimension strings to `minecraft:overworld`, and assigns sequential ids to
entries with a missing or duplicate id. It never mutates a record — it repairs
the list in place and returns the same config for chaining.

Schema bump: `CURRENT_SCHEMA` becomes 5 and `ConfigManager` stamps it on the
object it loads, so the next save writes `"schemaVersion": 5`. A schema-4 file
needs no branch: the missing `markers` group deserialises to its defaults, which
are exactly the migration.

## 7. UI and localisation

New section `menu.aurora.section.markers`, appended to the Visuals tab. Each
feature toggle precedes its own options, because `placeWidgets` disables a row
whose `parentFeature()` is off:

| # | Row | Widget | Key | Parent |
| --- | --- | --- | --- | --- |
| 1 | TNT fuse | feature toggle | `feature.aurora.tnt_timer` | — |
| 2 | Colour | colour row | `option.aurora.tnt_color` | `tnt_timer` |
| 3 | Range | slider 8–64, step 1 | `option.aurora.tnt_distance` | `tnt_timer` |
| 4 | Dot | toggle | `option.aurora.tnt_dot` | `tnt_timer` |
| 5 | Waypoints | feature toggle | `feature.aurora.waypoints` | — |
| 6 | Colour | colour row | `option.aurora.waypoint_color` | `waypoints` |
| 7 | Height | slider 8–128, step 1 | `option.aurora.waypoint_height` | `waypoints` |
| 8 | Opacity | slider 10–100 %, step 1 | `option.aurora.waypoint_opacity` | `waypoints` |
| 9 | Labels | toggle | `option.aurora.waypoint_labels` | `waypoints` |
| 10 | Clear | action row | `option.aurora.waypoints_clear` | `waypoints` |

The `Clear` action empties `markers.waypoints`, resets the feature's arrays,
calls `saveDebounced()` and reports `message.aurora.waypoints_cleared`; it is a
plain `TabBuilder` action row (the builder already has `action(...)`), no
confirmation, because the list holds at most eight marks and re-adding is one
keypress.

The keybind is **unbound by default** (`GLFW_KEY_UNKNOWN`), following the
precedent set for `key.aurora.zoom`, whose comment names C and Z collisions: a
default-bound world key that mutates persistent state is the highest
collision-risk binding in the mod. The binding lives in vanilla Controls next to
the other `key.aurora.*` entries; the section is the discovery point.

**17 keys**, added to `en_us.json` and `ru_ru.json` in the same edit:

- 1 section: `menu.aurora.section.markers`
- 10 rows (table above)
- 1 keybind: `key.aurora.waypoint`
- 5 messages: `message.aurora.waypoint_added`, `_removed`, `_full`, `_no_block`,
  `message.aurora.waypoints_cleared`

## 8. Files and phases

Each phase leaves the tree buildable; the proving command is
`.\gradlew.bat compileClientJava` unless stated.

| Phase | Path | Change |
| --- | --- | --- |
| A | `src/client/java/dev/aurora/client/marker/MarkerProjection.java` | Created: stateless projection + `State` |
| A | `src/test/java/dev/aurora/client/marker/MarkerProjectionTest.java` | Created |
| B | `src/client/java/dev/aurora/client/config/AuroraConfig.java` | Modified: `markers`, `Waypoint`, `normalise`, schema 5 |
| B | `src/client/java/dev/aurora/client/config/ConfigManager.java` | Modified: delegate to `normalise` |
| B | `src/test/java/dev/aurora/client/config/AuroraConfigTest.java` | Modified: schema-5 and normalisation cases |
| C | `src/client/java/dev/aurora/client/marker/TntTimerFeature.java` | Created |
| C | `src/client/java/dev/aurora/client/feature/FeatureIds.java` | Modified: `TNT_TIMER` |
| C | `src/client/java/dev/aurora/client/hud/HudManager.java` | Modified: label element |
| C | `src/client/java/dev/aurora/client/feature/FeatureManager.java` | Modified: public `runGuarded` |
| C | `src/client/java/dev/aurora/client/AuroraClient.java` | Modified: registration, accessor, disconnect hook |
| D | `src/client/java/dev/aurora/client/marker/WaypointsFeature.java` | Created |
| D | `src/client/java/dev/aurora/client/AuroraClient.java` | Modified: keybind, injection, drain |
| E | `src/client/java/dev/aurora/client/ui/menu/AuroraMenuScreen.java` | Modified: ten rows |
| E | `src/main/resources/assets/aurora/lang/en_us.json`, `ru_ru.json` | Modified: 17 keys each |
| F | `docs/PROJECT_PLAN.md` | Modified: M2 entry, matrix row 49 |
| F | `docs/designs/0004-reference-parity.md` | Modified: stage entry for this slice |
| F | `CHANGELOG.md`, `README.md`, `AGENTS.md` | Modified |

Phase F also records `marker` in the architecture map.

**Package edges.** `marker → feature → config`; `marker` also imports
`net.minecraft` and JOML. `hud` and `AuroraClient` may import `marker`; `config`
imports neither. `MarkerProjection` imports only JOML. The package exists
because it holds the one pure projection helper plus the two world-space
features that use it; the jump circle stays in `render/`.

JUnit 5 and the client test source set are already wired in `build.gradle`, so
phase B needs no build change.

## 9. Failure modes

| Failure | Behaviour |
| --- | --- |
| Projection or draw throws | `runGuarded` disables that feature for the session, clears its labels, logs once; the rest of the HUD is untouched; the menu toggle reads off; the next launch retries |
| Config list null / oversized / has nulls / duplicates | `normalise` repairs it before anything reads it |
| Player changes dimension | Waypoints carry a dimension id; entries for another dimension are skipped, so nothing is drawn at the same numbers in the Nether or End |
| Same coordinates on another server | Accepted limitation: the marker shows there too; there is no server identity in the config |
| World unload / disconnect | The disconnect hook clears both features' arrays; nothing survives into the next world |
| Config reload while running | `applyConfig` re-binds the group and both features rebuild their id-keyed arrays on the next tick, so a cleared or replaced list cannot resurrect labels |
| No block under the crosshair | Nearest-waypoint removal if any exist, otherwise an action-bar hint; no state change |
| More than 8 waypoints | Action-bar limit message, no state change |
| More than 16 primed TNT in range | The nearest 16 are labelled, the rest silently skipped; selection is deterministic |
| TNT unloaded or dead between ticks | Its slot is refilled and its id-keyed text cache is dropped |
| Partially submitted quad after a throw | One frame may show a stray quad; the feature is off afterwards |
| Sodium / Iris | No mixin and no pipeline override: the public Fabric event and the vanilla debug pipeline are used. Compatibility is confirmed by matrix row 49 under vanilla, Sodium, Iris and Sodium + Iris; if a shader pack reroutes the debug pipeline, the beam is hidden and the matrix records it |

## 10. Performance

- Waypoints: ≤ 8 beams × 2 quads = 16 quads, one `VertexConsumer` fetch per
  frame shared by all beams once inside the pass. Labels: ≤ 8 strings rebuilt on
  the tick only when the metre value changes; one frame projection per waypoint,
  plus a second anchor only when the top is off-screen.
- TNT: one box query per tick into a reused list, ≤ 16 rays per tick, ≤ 16
  strings rebuilt on the tick only when the tenth changes. Nothing is raycast
  for waypoints.
- The frame path projects cached doubles into cached pixel pairs; no allocation
  in `AFTER_ENTITIES` or in the HUD element, and the label width used for
  centring is cached in the frame pass rather than looked up per draw.
- Per-tick allocations are one `AABB`, the reused `ClipContext` and its result
  per visible TNT, plus the strings that actually changed.
- A Spark measurement is the only thing that would justify a frame-time claim;
  none is made here.

## 11. Tests

- `MarkerProjectionTest`: the centre of an identity view maps to the screen
  centre; an off-axis point maps right/up; a point with `w <= 0` returns
  `BEHIND`; a point outside the frustum returns `OFFSCREEN` while still writing
  `out`; the result scales with `guiWidth`/`guiHeight` and not with a
  framebuffer ratio; a point exactly on the near plane is not `VISIBLE`.
- `AuroraConfigTest`: `normalise` trims nine waypoints to eight, drops nulls and
  duplicates, masks both colours, clamps height/opacity/distance, assigns ids to
  entries without one, and repairs an empty dimension; a schema-4 JSON fixture
  loads with `markers` defaults; a schema-5 fixture round-trips.
- Manual matrix row 49 (below).

## 12. Acceptance

- `.\gradlew.bat build` is green, both test classes pass, and en/ru key counts
  match (17 each).
- With the TNT timer on, `summon tnt` shows a card counting 4.0 → 0.0 that turns
  red below one second, tracks a falling TNT without stepping, and disappears
  behind a wall.
- 17 primed TNT in range produce 16 stable labels with no flicker.
- **Phase order:** the TNT feature alone is acceptable on its own; the waypoint
  half lands after it.
- Binding `key.aurora.waypoint` adds a beam while looking at a block; pressing it
  again removes it; the action bar reports both; a ninth waypoint is refused; a
  waypoint in an unloaded chunk is removable with the no-target press.
- The beam stands at the block, fades to nothing at 192 blocks, is hidden by
  hills and clouds, and its label sits on its top at GUI scale 1, 2 and 3, after
  turning and pitching.
- Standing under a 128-block beam still shows the distance label (base fallback).
- A waypoint added in one session is still there after a restart; it survives a
  config edit made outside the game and picked up by `reloadIfChanged()`; a
  corrupted config restores defaults with an empty list.
- A waypoint placed in the Overworld draws nothing in the Nether at the same
  numbers.
- Turning either feature off leaves the world pixel-identical to vanilla.
- F1 hides both; an open screen hides both; no key or string reaches the server.
- Manual matrix row 49: "World markers — TNT card counts down, turns red,
  respects range/occlusion/interpolation and the 16 cap; waypoint add/remove,
  beam occluded by terrain, label aligned at GUI scale 1–3 and at 4K; off =
  vanilla; Sodium, Iris, Sodium + Iris: no crash and the beam either renders or
  is documented as hidden".

## 13. Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Shared `LabelQueue` ring between both features | Duplicates state the features already cache and adds a three-point lifecycle that leaks when the HUD layer is skipped; `HudManager#renderModule` already shows the cheaper pattern |
| Full 3D text via `Font#drawInWorld` | Rotates with the camera, so it is unreadable at an angle and unprojectable for TNT; 2D labels are view-aligned and shared by both features |
| Item icon in the TNT card | `GuiGraphics#renderItem` allocates a render state and resolves an item model per call |
| Through-wall beams | That is an ESP of a chosen location; depth-tested beams are honest and still legible |
| Waypoint-label occlusion ray | The beam already carries depth; a ray over up to 192 blocks costs a voxel walk per waypoint per tick and makes labels pop at range |
| Waypoint list editor in this batch | The menu has no dynamic list widget; the keybind covers the core loop |
| Session-only waypoints, no config list | Removes persistence, which is the point of a marker, and voids the schema work |
| Reusing the reference client's waypoint network | Needs their backend and would send data off the client; forbidden by "server sees a vanilla player" |
| Pots Timer display only | No client-side progress data outside an open menu (§1) |
| Default-binding the waypoint key to `B` | Contradicts the project's deliberate unbound-key policy for conflict-prone binds (`0001` §7.5) |
