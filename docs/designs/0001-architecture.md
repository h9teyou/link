# Aurora — Architecture and M1 Design

- **Status:** Draft for review
- **Date:** 2026-11-26
- **Owners:** Aurora contributors
- **Target:** Minecraft Java Edition 1.21.8, Fabric, client only
- **Related:** `docs/PROJECT_PLAN.md`, `AGENTS.md`

---

## 1. Context

Aurora is a client-side Fabric mod that improves the visual experience of
Minecraft 1.21.8 without changing gameplay. The first release focuses on two
areas chosen by the project owner: **HUD** and **camera**. Atmosphere and
post-processing are planned for later milestones but must not be designed out.

The project is developed by two people, each with an AI coding agent. The
architecture must therefore be easy to explain, easy to review, and easy to
split into independent work packages.

## 2. Goals

1. A stable foundation that can host HUD, camera, atmosphere, and post-processing
   features without rewrites.
2. A single config file with validation, migration, and atomic writes.
3. Features that can be enabled and disabled at runtime without restarting.
4. No measurable performance regression on the default preset.
5. Compatibility with Sodium, Iris, ModMenu, and YACL.
6. Clear ownership boundaries so two developers can work in parallel.
7. A design workflow (EGM) that catches missing assumptions before code.

## 3. Non-goals

- Server-side content: blocks, items, entities, recipes, packets.
- Gameplay advantages: X-Ray, freecam through walls, auto-aim, reach changes.
- A custom shader pack ecosystem in M1.
- A full HUD replacement that breaks resource packs or accessibility.
- NeoForge support in M1.
- Supporting Minecraft versions other than 1.21.8 in M1.

## 4. Constraints

- Java 21 source/target. Gradle and Loom 1.19 run on JDK 25.
- Official Mojang mappings; Fabric API 0.136.1+1.21.8.
- Client-only entrypoint; `environment: "client"`.
- No `@Overwrite`; narrow client mixins only.
- The config file is user-editable JSON; it must never prevent startup.
- The default preset must be safe on a mid-range GPU at 1080p.

## 5. System overview

```
AuroraClient (composition root)
 ├─ ConfigManager ── AuroraConfig (JSON, validation, migration)
 ├─ FeatureManager ── Feature[] (state, lifecycle, tick)
 ├─ HudManager ────── HudElementRegistry (replace/attach)
 ├─ CameraService ─── FOV / bob / zoom / shake state (M1)
 ├─ UiManager ─────── settings screen, HUD editor (M1)
 └─ Compat ────────── Sodium / Iris / ModMenu detection
```

Dependency direction:

```
ui, hud, camera, atmosphere, post
        ↓
     feature
        ↓
      config
```

`config` has no Minecraft render dependencies. `feature` has no knowledge of
concrete effects. `AuroraClient` wires everything.

## 6. Components

### 6.1 Bootstrap

`AuroraClient implements ClientModInitializer`:

1. Load config.
2. Register features.
3. Install HUD layers.
4. Register keybinds.
5. Register client tick callback.
6. Log a single startup line with feature count and config path.

Failure policy: if config load fails, use defaults and continue. If a feature
registration fails, log and continue with the remaining features.

### 6.2 Config

`AuroraConfig` is a Gson-serialized tree:

```json
{
  "schemaVersion": 1,
  "hud": {
    "crosshairStyle": "CROSS",
    "crosshairColor": -1,
    "crosshairScale": 1.0,
    "crosshairGap": 2,
    "crosshairThickness": 1,
    "crosshairLength": 4,
    "crosshairOutline": true
  },
  "camera": {
    "smoothCamera": false,
    "disableViewBobbing": false,
    "zoomEnabled": true,
    "zoomFovMultiplier": 0.25
  },
  "features": {
    "custom_crosshair": true
  }
}
```

`ConfigManager`:

- resolves `FabricLoader.getInstance().getConfigDir().resolve("aurora.json")`;
- writes to `aurora.json.tmp`, then atomic-moves;
- validates and clamps on load;
- migrates `schemaVersion`;
- on parse failure: logs, resets to defaults, rewrites the file.

The `features` map is the source of truth for on/off state. A feature absent from
the map gets its default and is written on the next save.

### 6.3 Feature registry

`Feature` is an abstract class with:

- `id()`, `category()`, `defaultEnabled()`, `isEnabled()`;
- `setEnabled(boolean)` — idempotent, calls `onEnable`/`onDisable` exactly once;
- `onEnable()`, `onDisable()`, `tick(Minecraft)`.

`FeatureManager`:

- `register(feature)` — rejects duplicate ids; applies config state;
- `setEnabled(id, value)` — updates state, config, saves;
- `tick(client)` — ticks only enabled features;
- `get(id, type)` — typed lookup for HUD/UI.

Rules:

- `onDisable` must fully undo the feature's effect.
- Features must not read the config file directly; they receive their settings
  object or the config at construction.
- Features must not own global state that outlives the world; reset on unload.

### 6.4 HUD

`HudManager` uses Fabric's `HudElementRegistry`:

- `replaceElement(VanillaHudElements.CROSSHAIR, original -> replacement)`.
- The replacement checks `CrosshairFeature.isEnabled()`. If disabled, it delegates
  to `original.render(...)`, preserving the vanilla hidden-HUD condition.
- Future HUD elements use `attachElementBefore/After` where possible.

Why not a mixin: the Fabric API already exposes a stable registry and preserves
vanilla render conditions. Fewer mixins means fewer conflicts with HUD mods.

`CrosshairFeature` renders with `GuiGraphics.fill`. It uses GUI-scaled dimensions
from `Window#getGuiScaledWidth/Height`. No allocations per frame.

### 6.5 Camera (M1)

`CameraService` owns:

- current zoom factor and target;
- smooth-camera yaw/pitch offsets;
- shake amplitude and decay;
- saved FOV/bob state for restore.

Integration points (to be confirmed with `genSources` before coding):

- `GameRenderer#getFov(...)` for zoom and FOV override;
- `GameRenderer#bobView(...)` or the camera setup path for view bobbing;
- mouse turn path for smooth camera;
- world unload/respawn events for reset.

Every mixin is `@Inject` with `cancellable = true`, a comment naming the target
and the fallback, and a feature check. No `@Overwrite`.

### 6.6 Atmosphere and post-processing (M2/M3, not M1)

Design constraints now, implementation later:

- Sky/fog effects live in `atmosphere/`, not scattered across mixins.
- Post effects are data-driven: `assets/aurora/post_effect/*.json` plus
  `assets/aurora/shaders/post/*.vsh|.fsh`.
- A spike must confirm the 1.21.8 API for applying a post effect from code
  before the design commits to a class name.
- If Iris has an active shader pack, Aurora post effects are disabled or yielded.
- Every post effect has an off switch and a quality preset.

### 6.7 UI

M1 uses a vanilla-widget settings screen:

- feature toggles;
- crosshair style cycle;
- later: sliders, color picker, HUD editor.

YACL replaces the layout in M2/M3 once the feature count justifies it. The
config and feature APIs stay the same; only the screen changes.

### 6.8 Compatibility

- **Sodium:** do not mixin into Sodium classes. Use Fabric events and vanilla
  hooks. Test every release.
- **Iris:** detect an active shader pack; yield post effects. Do not assume
  vanilla render targets.
- **ModMenu:** optional `modmenu` entrypoint and badge.
- **YACL:** optional dependency for the settings UI.
- **First-person mods:** do not touch hand rendering in M1; test camera changes.
- **Zoom mods:** avoid default keybind collisions; document the key.

## 7. Data flow

```
user edit config file ─┐
                       ├─> ConfigManager.load() ─> AuroraConfig ─> FeatureManager
settings screen ───────┘                                      │
                                                              ├─> Feature.onEnable/onDisable
                                                              └─> Feature.tick()
HUD frame ─> HudElementRegistry ─> replacement ─> CrosshairFeature.render()
Camera frame ─> GameRenderer mixin ─> CameraService ─> FOV/bob/zoom
```

## 8. Failure modes

| Failure | Detection | Response |
| --- | --- | --- |
| Config missing | `Files.exists` | Write defaults, continue |
| Config malformed | Gson exception | Log, defaults, rewrite |
| Config out of range | validation | Clamp, save on next write |
| Feature throws on tick | try/catch at manager boundary | Disable feature, log once |
| Mixin target missing | Mixin apply error | Crash is unacceptable; test on target version, keep mixins minimal |
| Sodium/Iris conflict | user report / test | Disable offending effect, add compat check |
| World unload with zoom active | event | Reset service state |
| Window resize | render callback | Recompute GUI dimensions, no cached framebuffer size |

## 9. Performance

- HUD: ≤ 0.3 ms CPU, no allocations.
- Camera: ≤ 0.2 ms CPU.
- Post FX: ≤ 2 ms GPU on Medium at 1080p.
- Total default preset: ≤ +10% frame time.
- Quality presets: Low / Medium / High / Ultra.
- Measure with Spark before and after each render feature.

## 10. Security and privacy

- No network code in M1.
- No telemetry.
- No personal data in config.
- No secrets in the repository.
- The mod does not read chat, files, or system information beyond the config.

## 11. Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| NeoForge | Slower client-render iteration; smaller overlap with Sodium/Iris; user chose Fabric |
| Architectury multi-loader | Doubles render integration work; defer until 1.0 |
| Yarn mappings | Official Mojang mappings are used by the current 1.21.8 template |
| Mixin for crosshair | Fabric HUD registry is stable and preserves vanilla conditions |
| YACL from day one | Extra dependency before the feature set justifies it |
| Custom shader loader | Vanilla post-effect pipeline is data-driven and sufficient for M3 |

## 12. Test plan

Automated:

- `./gradlew build`.
- Unit tests for config round-trip, migration, clamping, feature transitions.
- CI on Ubuntu and Windows with JDK 25 + toolchain 21.

Manual:

- Matrix in `docs/PROJECT_PLAN.md` §9.
- Vanilla, Sodium, Iris, Sodium + Iris.
- GUI scale 1/2/3, 1080p/1440p/4K.
- Config corruption, missing file, manual edit.
- World unload, respawn, dimension change, window resize.

Performance:

- Spark profile with Aurora on/off.
- 1% low frame time, not only average FPS.

## 13. Detailed Implementation Plan

### Step 1 — Green build (M0)

1. `gradle.properties`: pin Minecraft 1.21.8, Loader 0.20.1, Fabric API 0.136.1,
   Loom 1.19-SNAPSHOT, Gradle 9.8.2.
2. `build.gradle`: `net.fabricmc.fabric-loom-remap`, split source sets, official
   Mojang mappings, Java 21 toolchain.
3. `fabric.mod.json`: client environment, client entrypoint, client mixin config.
4. `Aurora`, `AuroraClient`, `AuroraConfig`, `ConfigManager`, `Feature`,
   `FeatureManager`, `CrosshairFeature`, `HudManager`, `AuroraConfigScreen`.
5. `assets/aurora/lang/en_us.json`, `ru_ru.json`, icon.
6. Run `./gradlew build`; fix compile errors against 1.21.8 mappings.

Acceptance: jar produced; no warnings that indicate wrong API.

### Step 2 — Client smoke test

1. `./gradlew runClient`.
2. Verify the custom crosshair appears in a world.
3. Toggle it in the settings screen.
4. Restart and verify persistence.
5. Corrupt `config/aurora.json` and verify fallback.

Acceptance: all five pass; log has one Aurora startup line and no stack traces.

### Step 3 — Git and CI

1. `git init`, initial commit.
2. `gh repo create aurora --private --source=. --remote=origin --push`.
3. Add `.github/workflows/build.yml` with JDK 21 + 25, wrapper validation,
   `./gradlew build`, artifact upload.
4. Protect `main`; add collaborator.

Acceptance: CI green on `main`; friend can clone and build.

### Step 4 — Camera spike

1. `./gradlew genSources`.
2. Locate `GameRenderer` FOV and bob methods; record exact signatures in
   `docs/designs/0001-architecture.md` or a new ADR.
3. Write a throwaway `@Inject` that logs FOV; verify it fires.
4. Remove the log; implement `CameraService` + `ZoomFeature` + `NoBobFeature`.
5. Add keybinds and config fields.
6. Test with Sodium and Iris.

Acceptance: zoom is smooth, restores on release/unload, no FOV drift, no conflict
with Sodium/Iris.

### Step 5 — HUD editor

1. Define `HudAnchor` (top-left, top-center, ..., bottom-right) and offsets.
2. Add `hud.positions` to config.
3. Implement drag & drop in `HudEditorScreen` with snap-to-grid.
4. Persist positions; apply in `HudManager`.
5. Test at GUI scale 1/2/3.

Acceptance: positions survive restart and resolution changes; no overlap with
vanilla elements by default.

### Step 6 — M1 polish

1. Add translations for every new string.
2. Add `CHANGELOG.md` entries.
3. Run the full manual matrix.
4. Spark profile; move expensive effects to a lower preset if needed.
5. Tag `v0.2.0`.

Acceptance: M1 criteria in `docs/PROJECT_PLAN.md` met.

## 14. Open questions

1. Should smooth camera be a toggle or a slider (strength/speed)?
2. Is zoom allowed on competitive servers by default, or off by default?
3. Do we need a HUD editor in M1, or is a config-only layout enough?
4. Which YACL version/API for 1.21.8 is stable enough to adopt?
5. Do we publish on Modrinth/CurseForge, and under which license?
6. Do we support 1.21.9/1.21.10 after 1.0, or stay on 1.21.8?
