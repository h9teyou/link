# 0004 — Reference parity roadmap (Nursultan 1.21.11 → Aurora 1.21.8)

- **Status:** Stage 0 and stage 1 implemented in `feat/white-menu`; later stages
  proposed
- **Date:** 2026-11-27, revised 2026-11-28
- **Depends on:** `0001-architecture.md`, `0003-menu-ui.md`
- **References:** `references/nursultan` (decompiled 1.21.11 client),
  `references/func/w1ld-deliverable` (decompiled 1.21.8 client with Yarn names)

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

- Centred graphite window capped at 480×320 over a lightly blurred world, six
  tabs on a left rail with a sliding indicator, one scrollable content column,
  Reset/Done footer.
- Own typeface, flat rows, no cards, one light accent, no vanilla furniture.
- Anti-aliased corners: inset table for small radii, half-pixel arc sampling for
  the window and the picker.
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
ESP/block ESP, freecam, reach or movement changes, custom capes, shaders, sky
customisation, jump/kill effects, item release, shulker preview, projectile
arrows. The reference implementations of those are documentation only.

### Wild 1.21.8 visual catalogue (survey)

The second reference ships a `modules.tsv` that maps every ClickGUI name to a
source file, so its `Visuals` category can be classified without guessing. Of
its 33 entries, these are portable to Aurora because the server cannot observe
them:

| Reference module | Idea worth taking | Where it lands |
| --- | --- | --- |
| `BlockOutline` | Outline colour, thickness and shape of the targeted block | Stage 1 follow-up |
| `Animations`, `Swing Animation` | View-model swing presets and swing speed | Stage 1 follow-up |
| `Hands` | Hand FOV, offset and scale beyond the current slider set | Stage 3 |
| `ItemPhysic` | Dropped-item spin, bob and scale | Stage 3 |
| `VisibleEating` | Eating/drinking animation visibility | Stage 3 |
| `AtmoDawnFog`, `WorldTweaks` | Dawn fog and cloud/sky tweaks | Stage 4 |
| `Hud` | Extra fair HUD modules (ping, FPS, coordinates, potions) | Stage 2 |
| `JumpCircle`, `ChinaHat` | Purely cosmetic, off by default | Optional |

Excluded: `AncientXray`, `BlockESP`, `ESP`, `GlowESP`, `TargetESP`, `Chams`,
`NameTags` (see-through / information advantages), `Predictions`, `ProtectInfo`
(combat or server-state information), `Trails`, `Arrows` (projectile tracking),
`Stardust`, `MotionBlur` (own shaders, Iris-hostile), `Screens` (needs a server),
`ColorPlus` and `Menu` (their own UI stack).

Their menu is not a source of code either: it renders through custom
`RenderPipeline`s and MSDF font atlases, which 1.21.8 GUI render states cannot
express per quad. Only the interaction model — one flat list, a rail, a sliding
selection — was taken.

### Stage 2 — HUD editor

- Drag HUD elements with the mouse, snap to a safe area, per-element scale.
- Reuse the existing `HudElementRegistry` layers; no new mixins if the registry
  can express the offset.
- Persist positions in `AuroraConfig` with validation clamps.

### Stage 3 — Crosshair and hit feedback polish

- Per-style dot, opacity, and dynamic hide while a container is open.
- Hit marker: optional damage-scaled flash.
- All drawing stays in `CrosshairRenderer` with a cached mask.

### Stage 4 — Atmosphere (Iris-aware)

- Sky tint and fog presets beyond the current colour/density pair, isolated in
  `atmosphere/`.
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
