# EGM in this repository (OpenCode V2)

The upstream EGM adapter targets OpenCode V1 (`task`, `permission`). Aurora uses
OpenCode V2 (`subagent`, `permissions`), so the host wiring lives here while the
skills and personas stay byte-for-byte upstream in `tools/egm/`.

## What is wired

| Piece | Location |
| --- | --- |
| Skills | `tools/egm/skills/*/SKILL.md` (registered through `.opencode/opencode.json`) |
| Reviewer personas | `tools/egm/agents/*.md` (read by the wrapper agents) |
| Document standards | `tools/egm/resources/document_standards/*.md` |
| Wrapper subagents | `.opencode/agents/egm-*.md` |
| Orchestrator | `.opencode/agents/egm.md` |
| Design artifacts | `docs/designs/` (approved specs), `.dev/docs/` (scratch drafts) |

## How to run a design review

1. Select the `egm` agent in OpenCode.
2. Ask for the workflow in plain language, for example:

   ```text
   Use the egm-review skill to review docs/designs/0001-architecture.md.
   Use the interactive preset and pause at every human gate.
   ```

3. The orchestrator launches fresh-context reviewer subagents, one per persona.
   It must pass absolute paths to the target, the persona, the standard, and the
   reading list. It must not paste conversation history into a reviewer prompt.
4. Reports are written next to the target (or to the directory named by
   `EGM artifact directory: ...`). Do not dump reports into chat.

## Differences from upstream's V1 adapter

- `subagent` replaces `task`.
- Ordered `permissions` replace the V1 `permission` map.
- V2 agents are Markdown files in `.opencode/agents/`, not JSON entries.
- The V2 runner may launch subagents in the background. The orchestrator still
  waits for every completion before synthesizing; a missing completion is an
  incomplete review, not an invitation to simulate a reviewer.

## Guardrails

- Reviewers are read-only: `read` and `glob` are allowed; `grep`, edit, shell,
  web, skills, MCP, and nested subagents are denied.
- `.env` files are denied to reviewers. `grep` is denied because it can bypass
  per-file read rules.
- A review is not a substitute for tests or human judgement.
- Approved designs are committed under `docs/designs/`. Scratch drafts go to
  `.dev/docs/` and are gitignored.
