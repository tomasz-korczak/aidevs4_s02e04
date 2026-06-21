<!--
Sync Impact Report
Version change: (unfilled template) → 1.0.0
Principles defined:
  - I. Zero-Argument Console Entry (new)
  - II. Single-Execution CTF Flow (new)
  - III. OpenRouter LLM Integration (new)
  - IV. Simplicity (new)
Added sections: Technical Constraints, Development Standards
Removed sections: Template placeholder principles V–VII
Templates:
  - .specify/templates/plan-template.md: ✅ updated (Constitution Check gates)
  - .specify/templates/spec-template.md: ✅ no changes required
  - .specify/templates/tasks-template.md: ✅ updated (foundational task examples)
  - .specify/templates/commands/*.md: N/A (not present)
Follow-up TODOs: none
-->

# S02E04 CTF Solver Constitution

## Core Principles

### I. Zero-Argument Console Entry

The application MUST be a console program invoked with no command-line parameters.
Configuration (API keys, endpoints, model selection) MUST come from environment
variables or embedded defaults—not from argv parsing.

**Rationale**: The exercise is a single scripted run; CLI flags add complexity with
no user-facing benefit.

### II. Single-Execution CTF Flow

On startup the application MUST execute a predetermined sequence of actions against
the CTF challenge, inspect each outcome, and decide the next step until the flag is
found or the run ends. The process MUST NOT require user interaction mid-run and
MUST exit when complete.

**Rationale**: The goal is autonomous flag discovery in one invocation, matching the
exercise format.

### III. OpenRouter LLM Integration

LLM calls MUST go through the OpenRouter API. The API key MUST NOT be hardcoded;
load it from an environment variable. Prompts and responses MUST be used to plan
actions and interpret challenge results toward flag discovery.

**Rationale**: The exercise depends on LLM reasoning; OpenRouter is the mandated
provider and secrets must stay out of source control.

### IV. Simplicity

Implement only what is required to solve the CTF exercise. Avoid frameworks,
abstractions, or features beyond the single-run solver flow. Prefer direct,
readable code over extensibility.

**Rationale**: This is a one-time exercise, not a product; YAGNI keeps delivery
fast and reviewable.

## Technical Constraints

- **Runtime**: Console application (language chosen at implementation time).
- **Invocation**: `dotnet run`, `python main.py`, or equivalent—no arguments.
- **LLM provider**: OpenRouter HTTP API only.
- **Secrets**: `OPENROUTER_API_KEY` (or project-agreed env var name) via environment;
  never committed to the repository.
- **Output**: Progress, action results, and the discovered flag (if any) MUST be
  written to stdout; errors to stderr.
- **Persistence**: No database or long-lived state required unless the CTF challenge
  demands it within the single run.

## Development Standards

- Manual end-to-end run against the live CTF challenge is sufficient verification;
  automated tests are optional unless explicitly requested.
- `.env` files (if used locally) MUST be listed in `.gitignore`.
- Implementation plans and specs MUST trace requirements back to flag discovery and
  the single-run console flow.

## Governance

This constitution is the authoritative source for project constraints. All specs,
plans, and tasks MUST comply with these principles.

**Amendment procedure**: Update this file, bump `CONSTITUTION_VERSION` per semantic
versioning, set `LAST_AMENDED_DATE`, and propagate changes to dependent templates.

**Versioning policy**:

- MAJOR: Removal or incompatible redefinition of a core principle.
- MINOR: New principle or materially expanded guidance.
- PATCH: Clarifications and non-semantic wording fixes.

**Compliance**: `/speckit-plan` Constitution Check and `/speckit-analyze` MUST
validate alignment before implementation proceeds.

**Version**: 1.0.0 | **Ratified**: 2026-06-21 | **Last Amended**: 2026-06-21
