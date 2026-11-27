# 0004 — Reference parity roadmap (Nursultan 1.21.11 → Aurora 1.21.8)

- **Status:** Proposed
- **Date:** 2026-11-27
- **Depends on:** `0001-architecture.md`, `0003-menu-ui.md`
- **Reference:** `references/nursultan` (decompiled 1.21.11 client)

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

### Stage 0 — White menu (this branch)

- Warm off-white sheet, charcoal ink, no hue accent.
- Entry animation: the sheet drops from above the viewport over 340 ms.
- Every row, chip and button is a pill; hover turns graphite, enabled sits on
  soft grey.
- Keep the compact 560×384 panel and the right-hand tab rail.
- Acceptance: GUI scale 1–4, windowed and fullscreen, vanilla and Sodium/Iris.

### Stage 1 — HUD editor

- Drag HUD elements with the mouse, snap to a safe area, per-element scale.
- Reuse the existing `HudElementRegistry` layers; no new mixins if the registry
  can express the offset.
- Persist positions in `AuroraConfig` with validation clamps.
- Reference idea: a dedicated editor mode instead of editing coordinates in a
  list.

### Stage 2 — Crosshair and hit feedback

- Expand the crosshair renderer: per-style gap, thickness, outline, dot,
  opacity, dynamic hide while a container is open.
- Hit marker: duration, size, colour, optional damage-scaled flash.
- All drawing stays in `CrosshairRenderer` with a cached mask.

### Stage 3 — Camera and motion

- Zoom: smooth in/out, adjustable sensitivity, optional scroll-wheel zoom.
- No-bob and hurt cam already exist; add independent strength sliders and a
  “restore on world unload” test.
- View-model and swing animation: hand-only transforms, disabled when a shader
  pack or another view-model mod is active.

### Stage 4 — Atmosphere (Iris-aware)

- Fog density/colour presets and sky tint, isolated in `atmosphere/`.
- Detect Iris/Sodium and yield instead of assuming a vanilla render path.
- Data-driven presets, an off switch and a quality tier.

### Stage 5 — Polish

- Notification toasts for feature changes (optional, off by default).
- Streamer mode: hide server address and player names in Aurora UI.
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
