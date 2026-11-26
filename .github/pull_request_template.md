## What changed

<!-- One or two sentences. Link the issue. -->

Closes #

## How to verify

<!-- Steps, commands, or a short video/screenshot for visual changes. -->

1.
2.

## Checklist

- [ ] `./gradlew build` passes.
- [ ] Tested in `runClient`.
- [ ] Tested with Sodium / Iris if the change touches rendering.
- [ ] Added/updated translations (`en_us`, `ru_ru`).
- [ ] Added/updated `CHANGELOG.md`.
- [ ] No per-frame allocations in hot paths.
- [ ] No `@Overwrite`; mixins are narrow and documented.
- [ ] Design doc exists for a large feature (`docs/designs/`).
- [ ] No secrets, logs, or generated files committed.

## Risks / compatibility

<!-- Sodium, Iris, shader packs, first-person mods, keybind conflicts. -->
