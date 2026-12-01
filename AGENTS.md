# AGENTS.md — working rules for Aurora

This file is the shared contract for humans and AI agents. Read it before
changing code. If a request conflicts with this file, ask before proceeding.

## Project facts

- **What:** Aurora, a client-side visual mod for Minecraft Java Edition 1.21.8.
- **Loader:** Fabric. **Side:** client only. **Language:** Java 21.
- **Mod id:** `aurora`. **Package:** `dev.aurora`. **License:** MIT (provisional).
- **Mappings:** official Mojang mappings (`loom.officialMojangMappings()`).
- **Build:** Gradle wrapper 9.8.2 + Fabric Loom 1.19-SNAPSHOT.
- **Gradle JVM:** JDK 25 (Loom 1.19 requirement). **Toolchain / target:** JDK 21.
- **Config:** `config/aurora.json`, owned by `ConfigManager`.
- **Design reviews:** EGM skills in `tools/egm/`; see `docs/EGM_OPENCODE.md`.

## Commands

Run from the repository root.

```powershell
# Build (JAVA_HOME must point to JDK 25)
.\gradlew.bat build

# Compile only
.\gradlew.bat compileClientJava

# Run the client
.\gradlew.bat runClient

# Decompile Minecraft for API research (slow, one-off)
.\gradlew.bat genSources

# Tests (once JUnit is wired)
.\gradlew.bat test
```

On Linux/macOS use `./gradlew`. Do not commit `build/`, `.gradle/`, `run/`, or
`.tools/`.

## Architecture map

```
dev.aurora.Aurora                  constants, logger, ResourceLocation helper
dev.aurora.client.AuroraClient     entrypoint, keybinds, wiring
dev.aurora.client.config           AuroraConfig, ConfigManager
dev.aurora.client.feature          Feature, FeatureManager, FeatureCategory
dev.aurora.client.hud              HudManager, CrosshairFeature, HUD layers
dev.aurora.client.camera           CameraService, camera features (M1)
dev.aurora.client.marker           MarkerProjection, waypoints, TNT fuse
dev.aurora.client.mixin            client-only mixins
dev.aurora.client.ui               settings screens
```

Dependency direction: `ui`/`hud`/`camera` → `feature` → `config`. `config` must
not depend on rendering or features. `AuroraClient` is the only composition
root.

## Non-negotiable rules

1. **Client only.** No server entrypoint, no packets, no gameplay state changes.
   The server must see a vanilla player.
2. **No cheats by default.** X-Ray, freecam through walls, auto-aim, reach
   changes, and similar features are out of scope. Zoom is allowed only as a
   fair-play FOV change; document it.
3. **Fail soft.** A broken effect must not crash the client. Disable the effect,
   log once, keep the game running. A broken config falls back to defaults.
4. **No per-frame allocations.** Cache objects, reuse buffers, use primitives.
   HUD and camera code runs every frame.
5. **No `@Overwrite`.** Prefer `@Inject` with `cancellable = true`. Every mixin
   needs a comment naming the target method, the reason, and the fallback.
6. **Respect other mods.** Never mixin into Sodium or Iris internals. Detect
   them and yield. Do not assume vanilla render paths when a shader pack is on.
7. **Config is the source of truth.** Every user-visible option lives in
   `AuroraConfig`, is validated, and is reachable from the settings UI.
8. **No hidden state.** If a feature changes global state (FOV, HUD, render
   targets), it must restore it on disable and on world unload.
9. **Localization.** Every user-facing string goes through a translation key and
   is added to both `en_us.json` and `ru_ru.json`.
10. **No secrets.** Never commit tokens, API keys, `.env` files, or personal
    paths. Use GitHub Secrets in CI.

## Adding a feature

1. Create a design note or issue. For a large feature, add
   `docs/designs/NNNN-<name>.md` and run an EGM review before coding.
2. Add settings to `AuroraConfig` (nested class + validation clamp).
3. Create a `Feature` subclass in the right package. Give it a stable id and a
   default state. Do not read config directly in render code; read the feature's
   fields.
4. Register it in `AuroraClient.onInitializeClient()`.
5. Add the UI control and translations.
6. Add a unit test for pure logic; add a row to the manual matrix in
   `docs/PROJECT_PLAN.md` if the feature is visual.
7. Run `./gradlew build`, then `./gradlew runClient`.
8. Update `CHANGELOG.md`.

## Rendering rules

- HUD: use `HudElementRegistry` (`replaceElement`, `attachElementBefore/After`)
  before writing a mixin. Preserve vanilla render conditions.
- Camera: keep FOV and bob changes in one service. Save the original values and
  restore them. Clamp zoom FOV to a sane range.
- Post-processing: data-driven `post_effect` JSON and shaders under
  `assets/aurora/`. Confirm the 1.21.8 API with `genSources` before committing to
  a class name. Provide a quality preset and an off switch.
- Sky/fog: isolate in `atmosphere/`; do not scatter mixins across packages.
- GUI scale: use `Window#getGuiScaledWidth/Height`, not raw framebuffer pixels,
  for HUD. Test at GUI scale 1, 2, 3 and at 4K.

## Code style

- Java 21, 4-space indentation in new files (existing files use tabs; match the
  file you edit). 120-column soft limit.
- `final` for fields that do not change; `record` for immutable value carriers.
- No wildcard imports. No unused imports. No `System.out`.
- Comments explain *why*, not *what*. Keep them short.
- Public API gets Javadoc; internal classes get a one-line purpose comment.
- Prefer `ResourceLocation.fromNamespaceAndPath` over string concatenation.
- Do not reformat whole files in a feature PR; it destroys review diffs.

## Testing

- `./gradlew build` must pass before a PR.
- Pure logic (config, math, state machines) gets JUnit tests.
- Visual features get a manual check from the matrix in `docs/PROJECT_PLAN.md`.
- Render changes are tested with: vanilla, Sodium, Iris, Sodium + Iris.
- Any performance claim needs a Spark measurement, not a feeling.

## Git

- `main` is protected. Work in `feat/...`, `fix/...`, `docs/...`, `chore/...`.
- Conventional Commits: `feat(hud): add hit marker`, `fix(camera): restore FOV`.
- One logical change per PR. Keep PRs small enough to review in 30 minutes.
- Rebase on `main` before opening a PR. Do not merge `main` into a feature branch
  unless resolving a conflict requires it.
- Never force-push `main`. Never commit generated artifacts.

## EGM design workflow

- Skills: `tools/egm/skills/*/SKILL.md` (vendored, Apache-2.0).
- Reviewer agents: `.opencode/agents/egm-*.md`.
- Orchestrator: `.opencode/agents/egm.md`.
- Approved designs: `docs/designs/`. Scratch drafts: `.dev/docs/` (gitignored).
- Reviewers must get fresh context. Do not simulate a reviewer in the parent
  conversation. If a subagent cannot start, stop and report an incomplete review.

## Current status

M0 foundation, M1 (0.2.0), M1.5 (0.3.0) and the first M2 slice are released as
`1.0.0`: Telegram-style two-pane window menu with a rail, expandable feature
cards, a cross-tab search and a uniform menu scale (70–130 %), nine crosshair
shapes, hit marker, HUD visibility, zoom, no-bob, hurt cam, time of day, clear
weather, fullbright, fog and dawn fog, sky tint, view-model offsets, aspect
ratio, particle density, block outline and overlay, cosmetic hat and wings,
streamer mode, seven overlay removals, five restyled HUD modules, a
drag-and-snap HUD layout editor, the world markers (waypoint beam plus TNT fuse
card), HitColor, the target HUD and the aurora band. Build is green.
Next: the manual test matrix, then the rest of M2. See `docs/PROJECT_PLAN.md`.
