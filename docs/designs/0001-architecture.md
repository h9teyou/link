# Aurora — Architecture and M1 Design

- **Status:** Approved for M1 (revision 2)
- **Date:** 2026-11-26
- **Owners:** Aurora contributors
- **Target:** Minecraft Java Edition 1.21.8, Fabric, client only
- **Related:** `docs/PROJECT_PLAN.md`, `docs/designs/0002-camera-spike.md`, `AGENTS.md`
- **Revision 2:** rewritten after an EGM review by four independent reviewers. The
  review record and the resolution of every blocker are in §15.

---

## 1. Context

Aurora is a client-side Fabric mod that improves the visual experience of
Minecraft 1.21.8 without changing gameplay. M1 ships the two areas the owner
asked for: **HUD** and **camera**.

The project is developed by two people, each with an AI coding agent. The
architecture must therefore be easy to explain, easy to review, and easy to
split into independent work packages.

## 2. M1 release scope

This table is the contract. `docs/PROJECT_PLAN.md` §6 M1 must match it.

**Ships in 0.2.0:**

| Feature id | What the player gets |
| --- | --- |
| `custom_crosshair` | Nine shapes, colour, scale, gap, thickness, length, outline |
| `hit_marker` | Short fade-out mark on a successful attack |
| `hud_visibility` | Hide hotbar, health, hunger, armour, air, XP bar and level, mount health, boss bar, held-item tooltip |
| `zoom` | Hold-to-zoom with a smooth FOV change |
| `no_bob` | View bobbing off, damage shake kept |
| `hurt_cam` | Damage shake scaled from 0 % to 100 % of vanilla |

Plus one custom settings menu — a dark navy glass panel with animated tabs,
a sliding selection pill, sliders, a colour picker and reset-to-defaults — with
RU/EN strings. It replaces the vanilla-widget screen and does not use YACL.

**Deferred, with the reason:**

| Deferred | Reason |
| --- | --- |
| HUD editor, anchors, positions, profiles | Nothing in M1 is movable except the crosshair, which is centred by definition. There is no element to drag. |
| Dynamic crosshair spread | Needs per-tick gameplay state and a spread model; independent of the rest. |
| Hotbar animations | Requires a mixin into `Gui`, the riskiest HUD surface, for a cosmetic win. |
| Smooth camera | Needs a mouse-turn mixin; collides with first-person mods. Own spike after 0.2.0. |
| Cinematic mode, letterbox | Depends on smooth camera. |
| Screen shake | Depends on a gameplay event bus we do not have. |
| Third-person offset | Camera-transform work; needs the same spike as smooth camera. |
| FOV override | Vanilla `options.fov()` already covers it. |

## 3. Goals

Each goal is an acceptance test, not an aspiration.

1. `./gradlew build` is green and CI passes on Ubuntu and Windows.
2. Every feature in §2 toggles at runtime, without a restart, and the toggle
   survives a restart.
3. A corrupted or missing config never prevents startup and never loses the
   user's last valid file.
4. Default preset adds at most **+3 % frame time** at 1920×1080 on the dev
   machine, measured with Spark (1 % low, not average FPS).
5. The manual matrix passes on vanilla, Sodium, Iris, and Sodium + Iris.
6. Every M1 feature has a reviewed design note before code lands.

## 4. Non-goals

- Server-side content: blocks, items, entities, recipes, packets.
- Gameplay advantages: X-Ray, freecam through walls, auto-aim, reach changes.
- Shaders, post-processing, sky and weather (M2/M3).
- A full HUD replacement that breaks resource packs or accessibility.
- NeoForge support, or Minecraft versions other than 1.21.8.

## 5. Constraints

- Java 21 source/target. Gradle and Loom 1.19 run on JDK 25.
- Official Mojang mappings; Fabric API 0.136.1+1.21.8.
- Client-only entrypoint; `environment: "client"`.
- No `@Overwrite`. Every mixin is `@Inject` or `@ModifyReturnValue`.
- The config file is user-editable JSON; it must never prevent startup.
- The default preset must be safe on a mid-range GPU at 1080p.

## 6. System overview

```
AuroraClient (composition root)
 ├─ ConfigManager ── AuroraConfig (JSON, validation, migration, backup)
 ├─ FeatureManager ── Feature[] (state, lifecycle, tick, error isolation)
 ├─ HudManager ────── HudElementRegistry (replace / attach)
 ├─ CameraService ─── FOV factor, bob gate, damage-tilt factor (M1)
 └─ AuroraMenuScreen (custom menu, no YACL)
```

There is no `UiManager` and no `Compat` class. `AuroraClient` opens screens; the
compatibility rules in §9 are code constraints, not a runtime service.

Dependency direction:

```
ui, hud, camera, mixin
        ↓
     feature
        ↓
      config
```

`config` has no Minecraft render dependencies. `feature` has no knowledge of
concrete effects. `AuroraClient` wires everything. `AuroraClient.get()` is the
single permitted static accessor and mixins may use it; they must no-op when it
returns `null`.

## 7. Components

### 7.1 Bootstrap

`AuroraClient implements ClientModInitializer`:

1. Load config.
2. Construct `CameraService`.
3. Register features.
4. Install HUD layers.
5. Register keybinds.
6. Register the client tick callback.
7. Log one startup line: feature count and config path.

If a single feature fails to register, log it and continue with the rest. If the
config fails to load, use defaults and continue.

### 7.2 Config

One file, `config/aurora.json`, owned by `ConfigManager`.

```json
{
  "schemaVersion": 2,
  "hud": {
    "crosshairStyle": "CROSS",
    "crosshairColor": -1,
    "crosshairScale": 1.0,
    "crosshairGap": 2,
    "crosshairThickness": 1,
    "crosshairLength": 4,
    "crosshairOutline": true,
    "hitMarkerColor": -1,
    "hitMarkerDurationMs": 300
  },
  "camera": {
    "zoomFovMultiplier": 0.25
  },
  "hudVisibility": {
    "hotbar": true,
    "health": true,
    "hunger": true,
    "armor": true,
    "air": true,
    "experience": true,
    "mountHealth": true,
    "bossBar": true,
    "heldItemTooltip": true
  },
  "features": {
    "custom_crosshair": true,
    "hit_marker": true,
    "hud_visibility": false,
    "zoom": true,
    "no_bob": false
  }
}
```

**Single source of truth for on/off.** The `features` map is the only place a
feature's enabled state lives. `hud.*`, `camera.*` and `hudVisibility.*` hold
parameters only. Revision 1 contradicted this by keeping
`camera.zoomEnabled`, `camera.smoothCamera` and `camera.disableViewBobbing`;
those fields are deleted in schema 2.

**Schema 2 migration.** `ConfigManager.migrate()` runs before validation:

- `schemaVersion < 2`: if `camera.disableViewBobbing == false` and
  `features["no_bob"]` is absent, seed `features["no_bob"] = false`.
- if `camera.zoomEnabled == false` and `features["zoom"]` is absent, seed
  `features["zoom"] = false`.
- drop `camera.zoomEnabled`, `camera.smoothCamera`, `camera.disableViewBobbing`
  (Gson ignores unknown fields, so this is a no-op on disk after the first save).
- `schemaVersion = 2`.

**Write policy.**

- Saves are debounced: at most one write per 500 ms, flushed on screen close and
  on game shutdown.
- Before overwriting a file that failed to parse, the original is copied to
  `aurora.json.bak`. The user is told in the log; no data is silently destroyed.
- When the settings screen opens, `ConfigManager.reloadIfChanged()` compares the
  file's modification time with the last load. If the file changed on disk, it
  is re-read, validated and applied before the screen renders. Edits made outside
  the game therefore win over in-memory state.
- Values are clamped in `validate()` on every load, not on every save.

### 7.3 Feature registry

`Feature` (abstract):

- `id()`, `category()`, `defaultEnabled()`, `isEnabled()`;
- `setEnabled(boolean)` — idempotent; calls `onEnable`/`onDisable` exactly once;
- `onEnable()`, `onDisable()`, `tick(Minecraft)`.

Timers live in `tick` (20 Hz). Anything that must be smooth — zoom easing, hit
marker fade — is computed at render time from the remaining time or the frame
delta, so it does not stutter with the tick rate.

`FeatureManager`:

- `register(feature)` — rejects duplicate ids, seeds the default into
  `features`, applies the state;
- `setEnabled(id, value)` — updates state, config, schedules a debounced save;
- `tick(client)` — iterates an array snapshot, so registering during iteration
  is impossible;
- `get(id, type)` — typed lookup for UI.

**Error isolation.** `onEnable`, `onDisable`, `tick` and `renderTick` are wrapped
in `try/catch` at the manager boundary. On the first failure: log once with the
feature id, call `setEnabled(id, false)`, remember the id in a `failed` set, and
never call that feature again in this session. `onDisable` runs inside
`finally`-style handling so a throwing feature cannot leave the camera modified.

**Config propagation.** Features hold a reference to their validated config
sub-object (`AuroraConfig.Hud`, `AuroraConfig.Camera`). `ConfigManager.reload()`
replaces those objects and calls `FeatureManager.applyConfig()`, which re-binds
each feature. UI edits mutate the live object and are clamped by the UI control
itself; `validate()` remains the final gate on load.

### 7.4 HUD

`HudManager` is a one-shot installer, not a runtime registry:

- `replaceElement(VanillaHudElements.CROSSHAIR, original -> replacement)` — the
  replacement draws the Aurora crosshair when `custom_crosshair` is on and calls
  `original.render(...)` otherwise;
- `attachElementAfter(VanillaHudElements.CROSSHAIR, id, hitMarker)` — the hit
  marker draws after the crosshair;
- `replaceElement(id, original -> guarded)` for every element in
  `hudVisibility` — the guard skips `original.render(...)` when the player hid
  that element.

**Render conditions are preserved by the registry, not by us.** Fabric wraps the
vanilla call site (`Gui#renderCrosshair`, `Gui#renderHotbar`, …) with a
`@WrapOperation`, so the vanilla guards that decide *whether* the call happens —
hidden HUD (F1), spectator, third person, `options.hideGui` — run before our
element is reached. Verified in
`fabric-rendering-v1-12.6.0` → `InGameHudMixin`. We must not re-implement those
guards, and we must not call `renderCrosshair` ourselves.

Addressable elements confirmed in `VanillaHudElements`:
`HOTBAR`, `HEALTH_BAR`, `FOOD_BAR`, `ARMOR_BAR`, `AIR_BAR`, `INFO_BAR`,
`EXPERIENCE_LEVEL`, `MOUNT_HEALTH`, `BOSS_BAR`, `HELD_ITEM_TOOLTIP`,
`STATUS_EFFECTS`, `CHAT`, `PLAYER_LIST`, `SUBTITLES`, `SCOREBOARD`, `TITLE_AND_SUBTITLE`,
`OVERLAY_MESSAGE`. M1 exposes only the nine rows listed in §7.2.

`CrosshairFeature` draws with `GuiGraphics.fill` only, at GUI-scaled dimensions,
with no allocation per frame.

`HitMarkerFeature` keeps an `int remainingMs` and a colour; it is set by a
`MultiPlayerGameMode#attack` injector (`require = 0`) and fades with
`renderTick`. No event bus, no allocation.

### 7.5 Camera

`CameraService` is the only writer of camera state. Constructed in
`AuroraClient`, reachable from mixins through `AuroraClient.get().cameraService()`.

```java
void  tick(Minecraft client);   // client thread, samples key state only
float fovFactor();              // render thread, pure, eased, no allocation
boolean noBobActive();
void  reset();                  // onDisable, world unload, respawn
```

**FOV is multiplied, never saved.** Vanilla recomputes FOV every frame from
`options.fov()` plus sprint, potion, underwater and `fovEffectScale` modifiers.
`CameraService` therefore never stores a base FOV and never restores an absolute
value: the injector multiplies the value vanilla already computed. "Restore"
means the factor returns to exactly `1.0`. This is what prevents FOV drift and
stuck zoom.

Confirmed 1.21.8 signatures (see `0002-camera-spike.md`):

- `GameRenderer#getFov(Camera, float, boolean) → float`
- `GameRenderer#bobView(PoseStack, float) → void`

```java
// GameRendererMixin — FOV
@Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
private void aurora$zoomFov(Camera camera, float partialTick, boolean useFovSetting,
                            CallbackInfoReturnable<Float> cir) {
    float factor = AuroraClient.get().cameraService().fovFactor();
    if (factor == 1.0F) {
        return;
    }
    cir.setReturnValue(Math.max(1.0F, cir.getReturnValueF() * factor));
}
```

```java
// GameRendererMixin — view bobbing
@Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
private void aurora$noBob(PoseStack poseStack, float partialTick, CallbackInfo ci) {
    if (AuroraClient.get().cameraService().noBobActive()) {
        ci.cancel();
    }
}
```

`bobHurt` is deliberately untouched: removing damage feedback is a gameplay
change, not a visual one.

**Zoom.** Hold-to-zoom. `tick` reads `KeyMapping.isDown()` and sets the target
factor; `fovFactor()` eases towards it with a frame-rate-independent exponential
(`factor += (target - factor) * (1 - exp(-dt / 0.05))`), so 95 % is reached in
about 150 ms at any frame rate. The factor is clamped to `[0.05, 1.0]` and the
resulting FOV never drops below `1.0°`.

**Keybinds.** `key.aurora.zoom` defaults to **unbound**: `C` is used by
OptiFine and Zoomify, `Z` by several zoom mods. The settings screen shows the
binding row and a button that opens the vanilla controls screen. `key.aurora.open_config`
keeps `Right Shift`. Both live in `key.category.aurora`.

**Reset.** `reset()` is called from `onDisable`, from
`ClientPlayConnectionEvents.DISCONNECT`, and on respawn. After a reset the factor
is exactly `1.0` and the crosshair, FOV and bob are vanilla.

### 7.6 UI

M1 uses a **custom menu**, `AuroraMenuScreen`, drawn on a plain `Screen` with
`GuiGraphics`. YACL was evaluated and rejected: the requested design (animated
tab rail, sliding pill, custom sliders and colour picker) is not expressible
through YACL's widget set, and YACL would add a dependency plus a second visual
language.

The style is strict minimalism: flat near-black surfaces, one blue accent,
hairline borders, 2–4 px radii, no glows and no glass. The menu also refuses the
vanilla furniture — IBM Plex Sans ships as a resource-pack font (`MenuFont`,
resolved through a `FontAccessor` on `Font#getFontSet`) instead of the pixel
font, and every control is drawn from primitives instead of vanilla widgets.
The panel is compact (560×384 max) so the world stays visible around it.

The menu is split into `MenuTheme` (palette, radii, metrics, timings),
`MenuFont` (typeface and fallback), `Draw` (rounded rectangles, outlined
surfaces, gradients, text tracking), `MenuIcon` (procedural tab glyphs),
`MenuWidget` and its row subclasses, `ChipToggle`, `ColorPickerPopup`, `Logo`
and `AuroraMenuScreen` (layout and input). Everything except the font atlas is
built from `fill` and `fillGradient`; there are no shaders and no per-frame
allocations. State is written into the live `AuroraConfig` and saved through the
debounced writer, so the menu and the file share one path.

Tabs: Crosshair, HUD, Camera, About. The selection pill animates with a
critically damped spring; tab icons scale on press. Layout is recomputed every
frame from `Window#getGuiScaledWidth/Height`, so resizing and GUI scale 1–4 work.
`isPauseScreen()` is `true`: vanilla behaviour, so the world pauses instead of
letting mobs hit a player who cannot move. `Escape` closes the colour picker
first, then the menu.

ModMenu integration (optional entrypoint, config button) is deferred to 0.3; the
menu is reachable from the `Right Shift` keybind.

### 7.7 Compatibility rules

- **Sodium:** never mixin into Sodium classes; use Fabric events and vanilla
  hooks. Test every release.
- **Iris:** M1 has no post effects, so nothing to yield yet. Do not assume vanilla
  render targets in M2/M3.
- **First-person mods:** M1 does not touch hand rendering or the mouse turn.
- **Zoom mods:** zoom is unbound by default precisely to avoid a silent collision.

## 8. Data flow

```
user edits config file ─┐
                        ├─> ConfigManager.reloadIfChanged() ─> validate ─> AuroraConfig
settings screen (custom menu) ─┘                                        │
                                                                 ├─> FeatureManager.applyConfig()
                                                                 ├─> Feature.onEnable/onDisable
                                                                 └─> Feature.tick()/renderTick()
HUD frame ─> HudElementRegistry ─> guarded element ─> CrosshairFeature / HitMarker / visibility
Camera frame ─> GameRendererMixin ─> CameraService.fovFactor() / noBobActive()
```

## 9. Failure modes

| Failure | Detection | Response |
| --- | --- | --- |
| Config missing | `Files.exists` | Write defaults, continue |
| Config malformed | Gson exception | Copy to `.bak`, log, defaults, rewrite |
| Config out of range | `validate()` | Clamp, keep playing |
| Config edited while running | mtime check on screen open | Reload before the screen renders |
| Feature throws | `try/catch` in `FeatureManager` | Disable once, log once, keep the game running |
| Feature throws while disabling | `finally` around camera reset | Camera state is force-restored |
| Mixin target missing | `require = 0` on the injector | Injector does nothing, vanilla behaviour stays; logged once at debug level |
| Mixin class fails to apply | `"required": false` in the mixin config | Loader logs a warning instead of aborting startup |
| Sodium/Iris conflict | manual matrix | Disable the offending effect, document it |
| World unload with zoom active | disconnect event | `CameraService.reset()` |
| Window resize | every frame | GUI dimensions are read per frame, never cached |

Mixin failures cannot be caught at runtime — they happen at class load, before
feature code exists. The honest model is: optional injectors (`require = 0`),
non-required mixin config, a pinned `minecraft: "~1.21.8"` dependency, and a
manual matrix on the target version. §8 of revision 1 claimed otherwise.

## 10. Performance

One budget, one metric:

- **M1 gate:** ≤ **+3 %** frame time at 1920×1080, default preset, measured as
  1 % low with Spark over a 60-second reproducible path.
- Component budgets: HUD ≤ 0.3 ms CPU, camera ≤ 0.2 ms CPU, both allocation-free.
- There is no post-processing and no atmosphere in M1, so there is no preset
  system and no +10 % ceiling; +10 % was an M3 number and is removed from M1.

## 11. Security and privacy

- No network code, no telemetry, no personal data in the config.
- No secrets in the repository.
- The mod reads only its own config file.

## 12. Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| NeoForge | Slower client-render iteration; user chose Fabric |
| Architectury multi-loader | Doubles render work; defer until 1.0 |
| Mixin for the crosshair | Fabric HUD registry is stable and preserves vanilla conditions |
| Absolute FOV save/restore | Breaks sprint/potion/underwater FOV and other zoom mods; multiplier composes |
| Cancelling `getFov` and recomputing | Forces us to reimplement vanilla FOV logic |
| Writing `options.bobView` for no-bob | Persists in `options.txt` and leaks after disable — hidden global state |
| A `Compat` manager in M1 | One future caller; per-effect checks are simpler |
| A `UiManager` in M1 | Two call sites; `AuroraClient` already owns them |
| Hand-rolled sliders and colour picker | Reconsidered: the custom menu is the requested design, so the widgets are ours; YACL is rejected in §7.6 |
| HUD editor in M1 | Nothing movable yet; it is a feature without a user story |

## 13. Test plan

Automated:

- `./gradlew build`, CI on Ubuntu and Windows.
- Unit tests: config round-trip, schema 1 → 2 migration, clamping, feature
  transitions, `fovFactor` easing and clamping.

Manual matrix (`docs/PROJECT_PLAN.md` §9), plus:

- F1 hidden HUD, spectator, third person — the crosshair and hit marker must
  respect all three.
- Zoom: hold, release, respawn, dimension change, world exit.
- Config: missing file, corrupted file (`.bak` created), manual edit while the
  game runs, schema 1 file upgraded.

Performance: Spark, 1 % low, default preset, before/after.

## 14. Implementation plan

### Step 1 — M0 foundation (done)

Build, config, feature registry, crosshair, settings screen, localization, EGM,
CI. Acceptance: green build, green CI, client boots.

### Step 2 — Config schema 2 (done in the M1 branch)

Delete the duplicate camera booleans, add `hitMarker*`, `hudVisibility`, bump
`schemaVersion`, implement the migration, add `.bak` and `reloadIfChanged()`,
add the debounced save.

Acceptance: a schema 1 file upgrades in place; a corrupted file produces a
`.bak`; an external edit is picked up when the screen opens; unit tests cover all
three.

### Step 3 — Camera: zoom and no-bob

`CameraService`, `ZoomFeature`, `NoBobFeature`, `GameRendererMixin`, keybinds
(zoom unbound by default), reset hooks.

Acceptance: 95 % of the zoom target within 150 ms; FOV equals the pre-zoom value
within 0.01° after release; factor exactly `1.0` after respawn and world exit;
vanilla bob untouched when the feature is off.

### Step 4 — HUD: visibility and hit marker

`HudVisibilityFeature` with nine rows, `HitMarkerFeature`, the
`MultiPlayerGameMode#attack` injector, the guarded `replaceElement` wrapper.

Acceptance: each row hides exactly its element; F1 and spectator still hide
everything; the hit marker appears on a hit, never on a miss, and fades in the
configured time.

### Step 5 — Settings screen

Custom `AuroraMenuScreen`: dark navy gradient, animated tab rail with a sliding
glass pill, sliders, colour picker, reset-to-defaults, RU/EN strings. No YACL.
The old vanilla-widget screen is deleted.

Acceptance: every config field is reachable from the UI; changes apply without a
restart; reset restores the defaults in §7.2.

### Step 6 — M1 polish

Translations for every new string, `CHANGELOG.md`, full manual matrix, Spark
measurement, tag `v0.2.0`.

Acceptance: §3 goals all pass.

## 15. EGM review record

Four reviewers (design, implementation readiness, zoom-out, comprehension) read
revision 1 with fresh context on 2026-11-26. Every blocker and major finding is
resolved below.

| Finding | Resolution |
| --- | --- |
| M1 scope contradicted `PROJECT_PLAN.md` (4 reviewers) | §2 is now the single scope table; `PROJECT_PLAN.md` §6/§7 were rewritten to match. |
| Two sources of truth for on/off | §7.2: `features` only; camera booleans deleted, schema 2 migration. |
| Absolute FOV save/restore would drift | §7.5: multiplier on the vanilla return value; factor returns to `1.0`. |
| Fail-soft table promised the impossible | §9: `require = 0`, `"required": false`, pinned version, honest wording. |
| No per-frame camera path | §7.5: `fovFactor()` eases with frame delta; `tick` only samples input. |
| No HUD element abstraction for the editor | Editor deferred (§2); M1 uses registry replacement only. |
| HUD API asserted without verification | §7.4: element list and guard behaviour verified in the Fabric API source. |
| Config overwritten with no backup | §7.2: `.bak` before rewrite, mtime reload, debounced saves. |
| Settings UI had no live-apply path | §7.3: features hold validated config objects; `applyConfig()` on reload. |
| Performance gates contradicted each other | §10: one metric, +3 % at 1080p, 1 % low. |
| `UiManager` / `Compat` were speculative | Removed from §6; rules moved to §7.7. |
| Zoom default undecided, fair-play note missing | §7.5: feature on, keybind unbound, documented; AGENTS rule 2 satisfied by FOV-only zoom. |
| Crosshair might ignore F1/spectator | §7.4: guards are at the vanilla call site and preserved by the registry. |
| YACL hand-rolling sliders | Superseded: §7.6 adopts a custom menu; YACL is not a dependency. |

## 16. Open questions

1. Do we publish on Modrinth/CurseForge, and under which license? (MIT is
   provisional.)
2. Do we support 1.21.9/1.21.10 after 1.0, or stay on 1.21.8?
3. Which ModMenu version do we pin when the optional ModMenu entrypoint lands?
