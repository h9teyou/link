# 0005 — Aurora borealis band

- **Status:** implemented in `feat/white-menu`; spike closed (§3.1), build green,
  verified in game
- **Date:** 2026-11-29
- **Depends on:** `0001-architecture.md` §7.2 (config is the source of truth),
  §7.7 (Sodium/Iris), §10 (performance budget); `0004-reference-parity.md` stage 4
- **Reuses:** `DawnFog` (day curve), `FogRendererMixin` (resolved day time),
  `FeatureManager` / `FeatureIds`, `ConfigManager`
- **API facts:** method names, descriptors and pipeline flags checked against the
  decompiled 1.21.8 client; the three behaviours §3 asked about are answered
  there with what the probe measured

## 1. Why

The night sky is still the vanilla black dome. A single painted aurora band is
the cheapest way to give it depth, it is entirely client-side, and it touches
one vanilla class. Earlier drafts of this note also replaced the star field,
added a milky way, tinted the sunrise sky and gave fog a per-dimension matrix;
the design review cut all four: the stars need a fragile cancel-and-redraw
handshake, and the fog work would have created a second fog system next to the
one that already ships. Each of those gets its own note.

## 2. Scope

In: one feature, one band, one texture, one mixin, four settings, one menu
section, one matrix row.

Out, with a pointer for later:

| Deferred | Why | Where it goes |
| --- | --- | --- |
| Custom stars, milky way | Replacing `renderStars` needs a cross-method handshake; tuning only | Own note after this ships |
| Sunrise sky colour | `dawnFogColor` / `dawnFogStrength` already exist; needs one `DimensionSpecialEffects` hook | Follow-up, one mixin |
| Per-dimension fog | Would duplicate `visuals.fogColor` / `fogDensity` | Own note, as a migration |
| Cloud speed, weather | `CloudRenderer` internals, no clear win | `PROJECT_PLAN.md` M2 sketch |
| Post-processing | M3, Iris-hostile | `PROJECT_PLAN.md` M3 |

## 3. Spike first (30 minutes, temporary probe, deleted after)

The design rests on three behaviours that `javap` cannot prove. The spike
answers them in game before any production code is written:

1. **Pose.** At `HEAD` of `SkyRenderer#renderSunMoonAndStars`, is the
   `PoseStack` already rotated by the celestial angle, or is that applied inside
   the method? Draw one flat quad at `y = +60` and look up at midnight: it must
   sit still relative to the stars, not to the screen.
2. **Depth.** With `RenderSystem.depthMask(false)` around the draw, does a hill
   at 200 blocks hide the band, and do the sun and moon stay on top?
3. **Flush.** Does the band appear with `bufferSource.endLastBatch()` after the
   submission, and disappear without it?

If (1) shows the rotation is applied *inside* the method, the injector moves to
the `INVOKE` of `renderStars` inside it, where the pose is live. If (2) shows
the band punching through terrain, the band radius drops below the terrain
distance and the occlusion row in §10 changes. Either way the answer is written
into this note before coding.

### 3.1 Answers (measured in game, 2026-11-29)

1. **Pose.** The celestial rotation is applied *inside* `renderSunMoonAndStars`:
   the method pushes the pose, multiplies `Axis.YP(-90)` and `Axis.XP(f × 360)`,
   and only then draws. At `HEAD` the pose is identity and the model-view stack
   holds nothing but the view matrix. A band drawn there with no pose applied
   stayed put when the camera turned north and vanished when it turned south, so
   it is fixed in the world and the stars wheel behind it. No call-site injector
   is needed.
2. **Depth.** `RenderSystem.depthMask` does not exist in 1.21.8; depth write is a
   pipeline property. `RenderPipelines.CELESTIAL` already has
   `withDepthWrite(false)` and a `LEQUAL` depth test, which is exactly the
   behaviour the spike was looking for: the band is drawn after the sky disc and
   before terrain, clouds and hills cover it, and the sun and moon — drawn later
   in the same method — stay on top. No radius change, no `finally` restore.
3. **Flush.** Not applicable. The band is not submitted to the sky's
   `BufferSource`; it is a static `GpuBuffer` drawn in its own `RenderPass`, so
   there is nothing queued and nothing to flush. The probe renders it without
   any `endBatch` call.

The probe also caught one bug worth recording: the first attempt built its
scratch `ByteBufferBuilder` in a field, before the class constants that size it
were initialised, and the very first draw crashed the client with
`Maximum capacity of ByteBufferBuilder (0) exceeded`. The builder is now
allocated inside the rebuild, where its size is known.

## 4. What exists today

| Piece | Where | Used by this design |
| --- | --- | --- |
| Day curve and dawn band | `dev.aurora.client.atmosphere.DawnFog` | Refactored into `DayCurve` (see §5.1) |
| Resolved day time | `FogRendererMixin.aurora$dawnFog` substitutes the time-changer preset | Extracted into `AtmosphereTime` (§5.1) |
| ARGB blend | `dev.aurora.client.atmosphere.SkyTint#apply` | Not used: the two stops are baked as vertex colours, so the gradient costs nothing at draw time |
| Feature registry | `FeatureManager`, `FeatureIds`, `FeatureCategory.ATMOSPHERE` | Toggle and menu row |
| Config | `AuroraConfig` schema 3, `ConfigManager.validate` | New group, schema 4 |
| Menu | `AuroraMenuScreen` Visuals tab, "Atmosphere" section | Four new rows |

## 5. Design

### 5.1 Shared day time

Two helpers, both pure and both tested:

- `AtmosphereTime.resolve(long dayTime, boolean timeChangerOn, int presetTime)`
  returns `Math.floorMod(dayTime, 24000L)` or the preset value when the time
  changer is on — exactly what `FogRendererMixin` did inline, moved so the sky
  and the fog cannot disagree. `FogRendererMixin` is switched to call it; that
  is the only change to existing behaviour and it is a no-op by construction.
  The signature takes the three values instead of `ClientLevel` and
  `AuroraConfig` so the class stays free of Minecraft types and is testable.
- `DayCurve.band(dayTime, center, halfWidth)` is `DawnFog`'s existing smoothstep,
  moved to its own class. `DawnFog.strength` keeps its signature and delegates,
  so `DawnFogTest` keeps passing unchanged. `DayCurve.night(dayTime)` is the
  same bump centred on midnight: zero at 13000 and 23000, one at 18000, so the
  aurora is the only thing left in the sky exactly while the dawn fog is absent.

### 5.2 Feature

`FeatureIds.AURORA_BAND = "aurora_band"`, category `ATMOSPHERE`, default **off**
(a night-sky effect is opt-in, like the sky tint). Registered in
`AuroraClient` next to `sky_tint` and `dawn_fog`. No `enabled` field in the
config group: `features` stays the only store for on/off state.

### 5.3 Geometry

- One ribbon around the camera: `SEGMENTS = 96` azimuth columns between `-50°`
  and `+50°` of north, two elevation rows around the configured centre ±14°,
  radius 100 — the same shell the stars use. 96 quads, 384 vertices, 576
  indices.
- Vertices are baked once into a static `GpuBuffer` on the first draw and
  rebuilt only when the elevation or either colour changes. The shape is not a
  function of time, so a normal frame touches no vertex.
- The builder is a `ByteBufferBuilder.exactlySized` allocated inside the
  rebuild, never held as a field: the buffer is a direct allocation and a band
  that never changes its settings would keep it alive for nothing.
- Winding is counter-clockwise as seen from the camera. `RenderPipelines.CELESTIAL`
  culls back faces, so this is a real requirement, not a convention; the probe
  shows the band from inside the shell.
- The two colour stops are baked as vertex colours, low at the bottom edge and
  high at the top, so the gradient costs nothing at draw time.
- The only motion is a slow global brightness pulse, `0.85 + 0.15 · sin(...)`
  over a 24000-tick wrap, which travels in the colour modulator. No UV
  animation, no vertex rewrite.

### 5.4 Texture

`assets/aurora/textures/environment/aurora_band.png`, 256×64, RGBA: white with
an alpha mask. Vertical streaks with a slow sideways drift so they do not read
as a picket fence, alpha falling to zero on all four edges so the ribbon has no
hard border. Generated for Aurora by `tools/gen_aurora_texture.py` (committed),
which writes the PNG with a fixed seed; the PNG itself is committed so a build
never needs Python. No third-party art.

The texture is resolved on the first draw that needs it: `TextureManager` loads
it lazily, and `getTextureView()` throws `IllegalStateException` until the GPU
upload has happened, which is treated as "try again next frame". A missing file
is detected once with `ResourceManager.getResource(...).isPresent()`, logged
once, and the band is skipped for the session — a broken jar must not draw the
missing-texture checkerboard.

### 5.5 Placement and visibility

- Drawn at `HEAD` of `renderSunMoonAndStars`, in the camera's view space: the
  method applies the celestial rotation itself, after the injector, so the band
  is fixed in the world while the stars rotate past it (§3.1).
- Its own `RenderPass` with `RenderPipelines.CELESTIAL`: additive `OVERLAY`
  blend, `LEQUAL` depth test, `withDepthWrite(false)`, `position_tex_color`
  shader, one `Sampler0`. Nothing is queued, so there is no buffer-source flush
  and no depth-mask save/restore to get wrong.
- Per frame the pass writes one `DynamicTransforms` uniform — the model-view
  matrix as it stands, a white tint whose alpha is
  `night × strength × pulse`, no offset, identity texture matrix — binds the
  vertex buffer and draws `indexCount` indices.
- Skipped when the feature is off, when `!level.dimensionType().hasSkyLight()`
  (the Nether never reaches the method, the End takes the end-sky branch), when
  the camera is under the `MOTION_BLOCKING` heightmap (indoors, caves, under an
  overhang), when `DayCurve.night(...) × strength` is zero, and after any
  render failure.
- Colour: two stops (low, high) baked into the mesh, default teal `#4FD1A5` low
  and violet `#8C6BD8` high.


## 6. Config

Schema 4 adds one group; the toggle lives in `features`, not here.

| Field | Type | Default | Clamp |
| --- | --- | --- | --- |
| `atmosphere.auroraStrength` | float 0–1 | 0.6 | 0–1 |
| `atmosphere.auroraElevation` | int degrees | 35 | 5–85 |
| `atmosphere.auroraLowColor` | RGB int | `0x4FD1A5` | masked to RGB |
| `atmosphere.auroraHighColor` | RGB int | `0x8C6BD8` | masked to RGB |

`ConfigManager.validate` null-guards `config.atmosphere` (Gson writes an
explicit `null` for a missing object), clamps the four fields, and a
`AuroraConfigTest` case loads a schema-3 fixture and asserts the defaults and
the schema bump. No migration branch is needed: the group's own defaults are the
migration, and the existing `visuals` fog and dawn fields are untouched.

## 7. UI and localisation

Four rows in the Visuals tab, new subheader `menu.aurora.section.atmosphere`,
placed after the existing World section:

| Row | Widget | Key |
| --- | --- | --- |
| Aurora | feature toggle | `feature.aurora.aurora_band` |
| Strength | slider 0–100 % | `option.aurora.aurora_strength` |
| Elevation | slider 5–85° | `option.aurora.aurora_elevation` |
| Colours | two colour rows | `option.aurora.aurora_low_color`, `option.aurora.aurora_high_color` |

Five new keys plus the subheader in both `en_us.json` and `ru_ru.json`, added in
the same edit so parity holds.

## 8. Files

| Path | Change |
| --- | --- |
| `src/client/java/dev/aurora/client/atmosphere/AuroraBand.java` | Static mesh, own render pass, texture resolve |
| `src/client/java/dev/aurora/client/atmosphere/DayCurve.java` | `band` + `night`, pure |
| `src/client/java/dev/aurora/client/atmosphere/AtmosphereTime.java` | resolved day time, pure |
| `src/client/java/dev/aurora/client/atmosphere/DawnFog.java` | delegates to `DayCurve` |
| `src/client/java/dev/aurora/client/mixin/SkyRendererMixin.java` | one injector, `require = 0`, three-part comment |
| `src/client/java/dev/aurora/client/mixin/FogRendererMixin.java` | uses `AtmosphereTime` |
| `src/client/resources/aurora.client.mixins.json` | register `SkyRendererMixin` |
| `src/main/resources/assets/aurora/textures/environment/aurora_band.png` | asset |
| `tools/gen_aurora_texture.py` | generator, committed |
| `AuroraConfig`, `ConfigManager`, `FeatureIds`, `AuroraClient`, `AuroraMenuScreen` | group, feature, rows |
| `src/test/java/dev/aurora/client/atmosphere/DayCurveTest.java`, `AtmosphereTimeTest.java`, `src/test/java/dev/aurora/client/config/AuroraConfigTest.java` | tests |

## 9. Failure modes

| Failure | Behaviour |
| --- | --- |
| `SkyRenderer` injector does not apply | No band; vanilla sky untouched; the mixin is `require = 0`, so nothing else notices |
| Texture missing | Band skipped, one log line, no checkerboard |
| Texture not yet uploaded | Draw skipped for that frame; the next frame retries |
| Feature off or night factor 0 | Nothing is submitted; no state to restore |
| Config group null or out of range | `validate` restores defaults and clamps |
| A draw throws | The band disables itself, frees its mesh, logs once; the sky keeps rendering |
| Shader pack active | Documented yield: the pack draws the sky; the band may be hidden. No mixin into Iris or Sodium |

## 10. Performance

- 96 quads and one draw call per night frame, from a mesh that is built once.
  A slider change costs one rebuild; the next change after that costs another,
  because the old buffer is closed first.
- One `DynamicTransforms` write per frame. `writeTransform` copies its arguments
  into fresh records, so the call allocates; vanilla's own star pass makes the
  same call in the same frame, so the band adds no allocation pattern the sky
  does not already have. Aurora's own fields (`Vector4f`, `Vector3f`,
  `Matrix4f`) are reused, and nothing else on the frame path allocates.
- The band is skipped entirely during the day, so daytime frame time is
  unchanged by construction.
- Any claim about frame time needs a Spark measurement; none is made here.

## 11. Tests

- `DayCurveTest`: `band(13000, 13000, 1600) == 1`, `band(6000, …) == 0`,
  `night(18000) == 1`, `night(6000) == 0`, `night(12000) == 0`, tolerance
  `1e-6`; `night` is monotonic from sunset to midnight, never outside 0–1 over
  all 24000 ticks, and both curves wrap at midnight.
- `AtmosphereTimeTest`: preset on returns the preset time, preset off returns
  `floorMod`, and a negative day time wraps.
- `AuroraConfigTest`: schema-3 fixture loads, defaults are the four values above,
  clamps hold.
- Manual matrix row 48 (added with the implementation, see §12).

## 12. Acceptance

- `./gradlew build` is green, `DayCurveTest` and `AtmosphereTimeTest` pass, and
  en/ru key counts match.
- At midnight in the Overworld with the feature on, a teal-to-violet band is
  visible above the northern horizon, sits still relative to the world when the
  camera turns, and is absent when facing south; at noon it is absent.
- Clouds and terrain cover the band; the sun and moon stay on top of it.
- Elevation 5° and 85° both keep the band on screen; strength 0 % is pixel
  identical to the feature being off.
- Indoors and in the Nether/End nothing is drawn.
- Manual matrix row 48: "Aurora band — midnight Overworld, band visible and
  static against the world; off/on, strength and elevation apply; indoors and
  Nether/End draw nothing; Sodium, Iris, Sodium + Iris: no crash, band hidden
  under a pack".

## 13. Alternatives considered

| Alternative | Why rejected |
| --- | --- |
| Full-screen sky shader | Own pipeline, Iris-hostile, cannot be occluded by terrain |
| Replace `renderSky` wholesale | Copies vanilla logic, breaks on minor updates |
| Replace vanilla stars in the same batch | Needs a cancel-and-redraw handshake across two methods; tuning only |
| Per-dimension fog now | Duplicates the fog that already ships; needs a migration, not a parallel group |
| Two colour pickers → one | A fixed gradient is less expressive for the same four rows |
| Copy the reference client's aurora | Forbidden: no third-party assets or code |
