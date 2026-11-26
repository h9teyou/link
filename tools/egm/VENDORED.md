# Vendored: Elephant-Goldfish Model (EGM)

This directory is a vendored copy of the runtime bundle from
[google/elephant-goldfish-model](https://github.com/google/elephant-goldfish-model),
used as the design-review workflow for Aurora.

- Source commit: `46933754e63c0424daa9c270d7e0734245d79560`
- Vendored on: 2026-11-26
- License: Apache-2.0 (see `LICENSE`)
- Upstream: https://github.com/google/elephant-goldfish-model
- What is copied: `skills/`, `agents/`, `resources/`, `docs/`, `plugin.json`, `README.md`, `LICENSE`
- What is not copied: harness adapters, site, tests, scripts

## Why vendor instead of a submodule

The project must be reproducible for a second developer who clones the repo and
for CI. Vendoring keeps the review workflow versioned with the code and avoids a
submodule initialization step. The upstream commit is pinned above; update it
deliberately and record the new commit here.

## Updating

1. Read the upstream `docs/harnesses.md` and changelog.
2. Replace `skills/`, `agents/`, `resources/`, and `docs/` with the new bundle.
3. Update the commit hash and date in this file.
4. Run a small EGM review on `docs/designs/0001-architecture.md` and verify that
   the reviewer subagents still receive fresh context.
5. Commit the update separately.

## OpenCode V2 adaptation

Upstream's `adapters/opencode` targets OpenCode V1 (`task` and `permission`).
This project uses V2 (`subagent` and `permissions`). The adaptation is documented
in `docs/EGM_OPENCODE.md`; reviewer personas and skills are unchanged.
