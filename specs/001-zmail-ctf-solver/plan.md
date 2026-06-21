# Implementation Plan: Zmail CTF Flag Solver

**Branch**: `001-zmail-ctf-solver` | **Date**: 2026-06-21 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-zmail-ctf-solver/spec.md` plus user technical directives (Spring Boot 3, Java 23, Spring AI, OpenRouter, Maven `pl.tomaszko:s02e04`).

## Summary

Build a **zero-argument Spring Boot console application** that autonomously solves the mailbox CTF challenge using **Spring AI** (OpenRouter, model `nvidia/nemotron-3-super-120b-a12b:free`) with three function tools: **zMailTool** (read-only mailbox exploration with rowID content cache), **reportClueCandidate** (clue candidate tracking), and **hubVerifyTool** (clue verification). The LLM follows a parameterized system prompt to discover three clues (`date`, `password`, `confirmation_code`), verify via hub, and exit on flag or hard-fail after limits are reached.

## Technical Context

**Language/Version**: Java 23 (`C:\tools\jdk-23.0.2`)

**Primary Dependencies**: Spring Boot 3.5.3, Spring AI 1.1.7 BOM, `spring-ai-starter-model-openai`, `spring-boot-starter` (no web), `spring-boot-starter-aop`, Jackson, Logback

**Storage**: In-memory only (message content cache `Map<rowID, JSON>`, seen rowID set, verification counter)

**Testing**: Manual E2E per constitution; optional `spring-boot-starter-test` for unit tests of validators/cache if added later

**Target Platform**: Windows console (local JDK 23 + Maven)

**Project Type**: Single Maven module console application

**Performance Goals**: Single-run completion; no throughput targets

**Constraints**: No CLI args; secrets via `OPENROUTER_API_KEY` and `HUB_API_KEY`; full tool + model I/O logging to console and file

**Scale/Scope**: One operator, one mailbox, max 10 completed hub verification responses per run

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- [x] **Zero-Argument Console Entry**: `spring.main.web-application-type: none`, `CommandLineRunner`, config via env + `application.yml`
- [x] **Single-Execution CTF Flow**: `CtfSolverService` drives ChatClient tool loop until flag or hard fail
- [x] **OpenRouter LLM Integration**: Spring AI OpenAI client → `https://openrouter.ai/api`, key from `OPENROUTER_API_KEY`
- [x] **Simplicity**: Three focused tools, one solver service, properties class — no extra modules

*Post-design re-check*: PASS — no unjustified complexity.

## Project Structure

### Documentation (this feature)

```text
specs/001-zmail-ctf-solver/
├── plan.md              # This file
├── research.md          # Technology decisions
├── data-model.md        # Entities and validation
├── quickstart.md        # Build & run
├── contracts/           # Tool and prompt contracts
│   ├── zmail-tool.md
│   ├── hub-verify-tool.md
│   ├── report-clue-tool.md
│   ├── openrouter-chat.md
│   └── system-prompt.md
└── tasks.md             # Implementation tasks (/speckit-tasks)
```

### Source Code (repository root)

```text
pom.xml
src/main/java/pl/tomaszko/s02e04/
├── S02e04Application.java
├── config/
│   ├── AppProperties.java
│   ├── AiConfig.java
│   └── HttpClientConfig.java
├── tool/
│   ├── ZMailTool.java
│   ├── ReportClueCandidateTool.java
│   ├── HubVerifyTool.java
│   └── MessageContentCache.java
├── service/
│   ├── CtfSolverService.java
│   ├── ClueCandidateStore.java
│   ├── VerificationAttemptTracker.java
│   ├── ExplorationRefetchTracker.java
│   ├── ClueFormatValidator.java
│   └── SeenMessageTracker.java
├── logging/
│   ├── ToolLoggingAspect.java
│   └── ModelCommunicationLogger.java
└── runner/
    └── CtfApplicationRunner.java
src/main/resources/
├── application.yml
└── logback-spring.xml
logs/                    # gitignored runtime output
```

**Structure Decision**: Standard single-module Spring Boot layout under `pl.tomaszko.s02e04`. Tools are `@Component` classes with `@Tool` methods; orchestration in `CtfSolverService` using `ChatClient`.

## Complexity Tracking

> No constitution violations requiring justification.

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| — | — | — |

## Phase 0: Research

Completed → [research.md](./research.md)

Key decisions:
- Spring Boot 3.5.3 + Spring AI 1.1.7
- OpenRouter via `spring-ai-starter-model-openai`
- `RestClient` for hub HTTP
- In-memory cache + seen-rowID tracking

## Phase 1: Design

### Data Model

See [data-model.md](./data-model.md) — `ClueSet`, `SolverRunState`, `VerificationAttempt`, cache entries, configuration properties.

### Contracts

| Contract | Path |
|----------|------|
| zMailTool | [contracts/zmail-tool.md](./contracts/zmail-tool.md) |
| reportClueCandidate | [contracts/report-clue-tool.md](./contracts/report-clue-tool.md) |
| hubVerifyTool | [contracts/hub-verify-tool.md](./contracts/hub-verify-tool.md) |
| OpenRouter chat | [contracts/openrouter-chat.md](./contracts/openrouter-chat.md) |
| System prompt | [contracts/system-prompt.md](./contracts/system-prompt.md) |

### Application Configuration (`application.yml` sketch)

```yaml
spring:
  main:
    web-application-type: none
  ai:
    openai:
      base-url: https://openrouter.ai/api
      api-key: ${OPENROUTER_API_KEY}
      chat:
        options:
          model: ${app.llm.model}

app:
  hub:
    api-key: ${HUB_API_KEY}
    zmail-url: https://hub.ag3nts.org/api/zmail
    verify-url: https://hub.ag3nts.org/verify
    verification-limit: 10
    exploration-refetch-limit: 10
    list-action: list
  llm:
    model: nvidia/nemotron-3-super-120b-a12b:free
  system-prompt: |
    <contents of contracts/system-prompt.md as default>
```

### Component Responsibilities

| Component | Responsibility |
|-----------|----------------|
| `ZMailTool` | Build JSON POST to zmail URL; merge `additionalParams`; cache by rowID on read |
| `ReportClueCandidateTool` | Store clue candidates; reset exploration counter on new value (Spec §FR-004a) |
| `HubVerifyTool` | Validate clues; track attempts; POST verify payload; detect flag in response |
| `ClueCandidateStore` | In-memory multi-candidate storage per clue type |
| `CtfSolverService` | Build `ChatClient` with tools + system prompt; run until flag/limit; detect incomplete pass (all rowIDs seen, <3 clue types) and inject re-fetch reminder (Spec §FR-005) |
| `VerificationAttemptTracker` | Count completed hub responses; gate further verify calls |
| `SeenMessageTracker` | Enforce seen rowIDs; block re-reads with error response, no hub call |
| `ExplorationRefetchTracker` | Count consecutive inbox re-fetches; reset on new clue candidate; gate at limit |
| `ClueFormatValidator` | Enforce date/password/confirmation formats pre-verify |
| `CtfApplicationRunner` | Entry point; invoke solver; set exit code 0/1 per Spec §FR-010/011/005a |
| `ToolLoggingAspect` | Log tool name, params, result (Spec §FR-014) |
| `ModelCommunicationLogger` | Log prompts, tool defs, responses (Spec §FR-014) |

### Implementation Notes

1. **zMailTool parameters**: `@Tool` method `(String action, Map<String, Object> additionalParams)` — inject `apikey` in service layer before HTTP.
2. **Cache**: On actions that fetch message body (determined from `help` output — typically includes `rowID`), check `MessageContentCache` first.
3. **Seen messages**: `SeenMessageTracker` blocks re-read of seen `rowID`; returns error
   to LLM without hub call (Spec §FR-005).
4. **Exploration limit**: Counter resets when `reportClueCandidate` stores a new value;
   hard fail after limit consecutive re-fetches with no new clue (Spec §FR-005a).
5. **`help` guard**: `ZMailTool` rejects second `help` at runtime without hub call (Spec §FR-003).
6. **Cache**: Retained for full run; staleness accepted; WARN on hit (Spec §FR-003a).
7. **Exit codes**: `0` on flag with `SUCCESS: Flag found: {FLG:...}`; `1` on hard fail (Spec §FR-010, §FR-011, §FR-005a).
8. **Maven `pom.xml`**: Parent `spring-boot-starter-parent` 3.5.3; import `spring-ai-bom` 1.1.7; `maven.compiler.release` 23.
9. **Re-fetch nudge**: After each tool round, if `SeenMessageTracker` covers all rowIDs from the last list response and `ClueCandidateStore` has fewer than three clue types, append a system message instructing the LLM to call the inbox list action again.
10. **List-action detection**: `ZMailTool` treats `action` equal to `app.hub.list-action` (default `list`, overridable after `help`) as an inbox list fetch; increment `ExplorationRefetchTracker` on the second and subsequent list calls per run.
11. **stderr routing**: Logback routes ERROR and above to stderr; INFO/WARN to stdout; all levels to `logs/s02e04.log` (constitution Technical Constraints).

### Agent Context

Cursor rules updated to reference this plan — see `.cursor/rules/specify-rules.mdc`.

## Phase 2 Boundary

Implementation tasks are in [tasks.md](./tasks.md). Run `/speckit-implement` to execute them.

## Quickstart

See [quickstart.md](./quickstart.md).
