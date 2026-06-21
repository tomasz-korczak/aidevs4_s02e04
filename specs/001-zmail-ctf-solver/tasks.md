# Tasks: Zmail CTF Flag Solver

**Input**: Design documents from `/specs/001-zmail-ctf-solver/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/

**Tests**: Manual E2E per constitution and quickstart.md — no automated test tasks generated.

**Organization**: Tasks grouped by user story to enable independent implementation and testing.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: User story label (US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

Single Maven module at repository root:

- `src/main/java/pl/tomaszko/s02e04/` — application source
- `src/main/resources/` — configuration and logging
- `specs/001-zmail-ctf-solver/` — design artifacts

---

## Contract → FR Traceability Matrix (CHK048)

| Contract | Spec FRs | Primary tasks |
|----------|----------|---------------|
| [contracts/zmail-tool.md](./contracts/zmail-tool.md) | FR-003, FR-003a, FR-005, FR-006 | T018, T019, T019a, T030 |
| [contracts/report-clue-tool.md](./contracts/report-clue-tool.md) | FR-004a, FR-005a, FR-009a | T020, T021 |
| [contracts/hub-verify-tool.md](./contracts/hub-verify-tool.md) | FR-007, FR-007a, FR-008, FR-009, FR-011 | T025, T026, T027 |
| [contracts/openrouter-chat.md](./contracts/openrouter-chat.md) | FR-002, FR-012, FR-013, FR-014 | T009, T016, T017, T022 |
| [contracts/system-prompt.md](./contracts/system-prompt.md) | FR-004, FR-005, FR-007, FR-009 | T005, T024 |

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [ ] T001 Create Maven `pom.xml` with Spring Boot 3.5.3 parent, Spring AI BOM 1.1.7, `spring-ai-starter-model-openai`, `spring-boot-starter`, `spring-boot-starter-aop`, `maven.compiler.release` 23, coordinates `pl.tomaszko:s02e04` per plan.md
- [ ] T002 Create Java package directories under `src/main/java/pl/tomaszko/s02e04/` per plan.md (`config/`, `tool/`, `service/`, `logging/`, `runner/`)
- [ ] T003 [P] Create `src/main/java/pl/tomaszko/s02e04/S02e04Application.java` Spring Boot application class
- [ ] T004 [P] Add `.gitignore` entries for `logs/`, `target/`, and local env/credential files
- [ ] T005 [P] Create `src/main/resources/application.yml` with `spring.main.web-application-type: none`, OpenRouter config, hub URLs, limits, `list-action`, and `app.system-prompt` placeholder per plan.md
- [ ] T006 [P] Create `src/main/resources/logback-spring.xml` with console appender (INFO/WARN → stdout), STDERR appender (ERROR+ → stderr), and rolling file appender to `logs/s02e04.log` (FR-012, FR-013; constitution stderr)

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [ ] T007 Create `src/main/java/pl/tomaszko/s02e04/config/AppProperties.java` binding `app.hub.*` (including `list-action`, `verification-limit`, `exploration-refetch-limit`), `app.llm.*`, and `app.system-prompt` (FR-005a, FR-011)
- [ ] T008 Create `src/main/java/pl/tomaszko/s02e04/config/HttpClientConfig.java` with `RestClient` bean for hub POST calls
- [ ] T009 Create `src/main/java/pl/tomaszko/s02e04/config/AiConfig.java` with OpenRouter `ChatClient`, `MethodToolCallbackProvider`, tool bean registration, and `@EnableAspectJAutoProxy` for `ToolLoggingAspect` (FR-002, FR-014)
- [ ] T010 [P] Create `src/main/java/pl/tomaszko/s02e04/service/ClueFormatValidator.java` with date `YYYY-MM-DD`, confirmation `SEC-` + 32 chars, and non-blank password rules per data-model.md (FR-004, FR-007)
- [ ] T011 [P] Create `src/main/java/pl/tomaszko/s02e04/tool/MessageContentCache.java` in-memory `ConcurrentHashMap` keyed by rowID (FR-003a)
- [ ] T012 [P] Create `src/main/java/pl/tomaszko/s02e04/service/SeenMessageTracker.java` tracking seen rowIDs for the run (FR-005)
- [ ] T013 [P] Create `src/main/java/pl/tomaszko/s02e04/service/ClueCandidateStore.java` storing multiple candidates per clue type with list/get methods for tool context (FR-004a, FR-009a)
- [ ] T014 [P] Create `src/main/java/pl/tomaszko/s02e04/service/ExplorationRefetchTracker.java` counting consecutive inbox re-fetches without new clue; gate at configured limit (FR-005a)
- [ ] T015 [P] Create `src/main/java/pl/tomaszko/s02e04/service/VerificationAttemptTracker.java` counting completed hub responses only (FR-011)
- [ ] T016 [P] Create `src/main/java/pl/tomaszko/s02e04/logging/ToolLoggingAspect.java` logging tool name, parameters, and full result to `pl.tomaszko.s02e04.tool` (FR-014)
- [ ] T017 [P] Create `src/main/java/pl/tomaszko/s02e04/logging/ModelCommunicationLogger.java` logging system prompt, tool defs, messages, and responses to `pl.tomaszko.s02e04.model` (FR-014)

**Checkpoint**: Foundation ready — user story implementation can now begin

---

## Phase 3: User Story 1 - Autonomous Mailbox Exploration (Priority: P1) 🎯 MVP

**Goal**: Solver autonomously lists mailbox messages, reads content, and reports clue candidates via LLM tool loop.

**Independent Test**: Run against live mailbox; confirm message list retrieval, individual message reads, and at least one `reportClueCandidate` call logged (User Story 1 acceptance scenarios).

### Implementation for User Story 1

- [ ] T018 [US1] Implement `src/main/java/pl/tomaszko/s02e04/tool/ZMailTool.java` with `@Tool` method, hub POST assembly, `apikey` injection, and message body cache with WARN on hit per contracts/zmail-tool.md (FR-003, FR-003a)
- [ ] T019 [US1] Add `help`-once runtime guard and seen-rowID re-read blocking with error response (no hub call) in `ZMailTool.java` (FR-003, FR-005)
- [ ] T019a [US1] In `ZMailTool.java`, on hub read failure for a missing/deleted rowID, mark rowID seen in `SeenMessageTracker`, return skip error to LLM without aborting run; preserve `ClueCandidateStore` (FR-006)
- [ ] T020 [US1] Implement `src/main/java/pl/tomaszko/s02e04/tool/ReportClueCandidateTool.java` storing candidates in `ClueCandidateStore` per contracts/report-clue-tool.md (FR-004a)
- [ ] T021 [US1] Reset `ExplorationRefetchTracker` when `ReportClueCandidateTool` stores a new value for a clue type in `ReportClueCandidateTool.java` (FR-005a)
- [ ] T022 [US1] Implement `src/main/java/pl/tomaszko/s02e04/service/CtfSolverService.java` with `ChatClient` tool loop using `zMailTool` and `reportClueCandidate`; wrap each model round-trip with `ModelCommunicationLogger`; after each round, if all rowIDs from the last list are seen and `ClueCandidateStore` has fewer than three clue types, inject a system reminder to re-fetch the inbox (FR-002, FR-005, FR-014)
- [ ] T023 [US1] Create `src/main/java/pl/tomaszko/s02e04/runner/CtfApplicationRunner.java` as zero-argument `CommandLineRunner` invoking solver (FR-001)
- [ ] T024 [US1] Embed default system prompt from `specs/001-zmail-ctf-solver/contracts/system-prompt.md` into `src/main/resources/application.yml` `app.system-prompt` (FR-004, FR-005)

**Checkpoint**: Application lists messages, reads content, reports clue candidates, and logs tool/model I/O — MVP exploration path works

---

## Phase 4: User Story 2 - Clue Verification and Correction Loop (Priority: P2)

**Goal**: Solver submits three format-valid clues, interprets hub feedback, and resumes exploration on correction or ambiguous responses.

**Independent Test**: With three clues available, confirm hub verify call, correction-driven re-exploration, format-validation rejection before hub, and transient failure retry without consuming attempts (User Story 2 acceptance scenarios).

### Implementation for User Story 2

- [ ] T025 [US2] Implement `src/main/java/pl/tomaszko/s02e04/tool/HubVerifyTool.java` with verify POST payload (`task: mailbox`, `answer` fields) per contracts/hub-verify-tool.md (FR-008)
- [ ] T026 [US2] Add `ClueFormatValidator` pre-verify guard in `HubVerifyTool.java` returning error to LLM without hub call when malformed (FR-007a)
- [ ] T027 [US2] Add `VerificationAttemptTracker` increment on completed responses and transient HTTP retry without attempt consumption in `HubVerifyTool.java` (FR-011)
- [ ] T028 [US2] Register `hubVerifyTool` in `AiConfig.java` and extend `CtfSolverService.java` for verify → correction → re-explore loop; expose stored candidates in hubVerifyTool description or pre-verify context message (FR-009, FR-009a)
- [ ] T029 [US2] Handle ambiguous hub responses in `CtfSolverService.java` — count attempt, pass raw response to LLM, resume exploration (FR-009)
- [ ] T030 [US2] In `ZMailTool.java`, when `action` equals `app.hub.list-action`, increment `ExplorationRefetchTracker` on the second and subsequent list calls per run (first list is baseline only); propagate hard-fail signal when limit reached (FR-005a)

**Checkpoint**: Full explore → verify → correct loop operational with bounded attempts and exploration counter

---

## Phase 5: User Story 3 - Flag Capture or Hard Failure (Priority: P3)

**Goal**: Application exits cleanly on flag success or definitive hard failure with observable operator signals.

**Independent Test**: Run to completion; observe exit code 0 with `SUCCESS: Flag found: {FLG:...}` or exit code 1 with correct `HARD FAIL` message after verification or exploration limits (User Story 3 acceptance scenarios).

### Implementation for User Story 3

- [ ] T031 [US3] Implement flag substring detection and immediate shutdown with exit code `0` and console `SUCCESS: Flag found: {FLG:...}` in `CtfSolverService.java` and `CtfApplicationRunner.java` (FR-010, SC-002)
- [ ] T032 [US3] Implement verification limit hard fail with exit code `1` and `HARD FAIL: Verification limit reached without flag` in `CtfApplicationRunner.java` (FR-011, SC-003)
- [ ] T033 [US3] Implement exploration limit hard fail with exit code `1` and `HARD FAIL: Exploration limit reached without sufficient clues` in `CtfApplicationRunner.java` (FR-005a, SC-006)
- [ ] T034 [US3] Ensure solver loop terminates with no further tool or hub calls after success or hard fail in `CtfSolverService.java` (User Story 3 scenario 4)

**Checkpoint**: All terminal outcomes (success, verify fail, exploration fail) produce correct exit codes and messages

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Documentation alignment and manual validation

- [x] T035 Mark CHK048 complete in `specs/001-zmail-ctf-solver/checklists/implementation-readiness.md` referencing traceability matrix in this file
- [x] T036 [P] Add `app.hub.exploration-refetch-limit` and `app.hub.list-action` to AppProperties table in `specs/001-zmail-ctf-solver/data-model.md`
- [ ] T037 Run manual E2E validation per `specs/001-zmail-ctf-solver/quickstart.md` Manual Verification Checklist against live mailbox

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — start immediately
- **Foundational (Phase 2)**: Depends on Phase 1 — **BLOCKS** all user stories
- **User Story 1 (Phase 3)**: Depends on Phase 2
- **User Story 2 (Phase 4)**: Depends on Phase 3 (needs exploration tools and solver loop)
- **User Story 3 (Phase 5)**: Depends on Phase 4 (needs verify loop for terminal paths)
- **Polish (Phase 6)**: Depends on Phase 5

### User Story Dependencies

- **US1 (P1)**: After Foundational — no dependency on US2/US3
- **US2 (P2)**: After US1 — extends solver with verify loop
- **US3 (P3)**: After US2 — terminal exit semantics on top of full loop

### Within Each User Story

- Services/trackers before tools that depend on them (Phase 2 before Phase 3)
- Tools before solver integration
- Solver logic before runner exit-code wiring (US3)

### Parallel Opportunities

- Phase 1: T003–T006 can run in parallel after T001–T002
- Phase 2: T010–T017 can run in parallel after T007–T009
- Phase 6: T036 can run in parallel with T035

---

## Parallel Example: Phase 2 Foundational

```text
# After T007–T009 complete, launch in parallel:
T010 ClueFormatValidator.java
T011 MessageContentCache.java
T012 SeenMessageTracker.java
T013 ClueCandidateStore.java
T014 ExplorationRefetchTracker.java
T015 VerificationAttemptTracker.java
T016 ToolLoggingAspect.java
T017 ModelCommunicationLogger.java
```

---

## Parallel Example: User Story 1

```text
# After foundational complete:
T018 ZMailTool.java           # core tool first
T019 ZMailTool guards          # depends on T018
T019a Deleted-message skip     # depends on T018
T020 ReportClueCandidateTool   # parallel with T018 after T013 exists
T021 ExplorationRefetch reset  # depends on T020
T022 CtfSolverService         # depends on T018, T020, T009
T023 CtfApplicationRunner     # depends on T022
T024 system prompt in yml     # parallel with T022/T023
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Confirm mailbox list, read, and clue reporting against live hub
5. Demo exploration path before adding verify

### Incremental Delivery

1. Setup + Foundational → infrastructure ready
2. User Story 1 → autonomous exploration MVP
3. User Story 2 → verify/correction loop
4. User Story 3 → terminal exit semantics
5. Polish → checklist closure and manual E2E

### Parallel Team Strategy

With multiple developers after Phase 2:

- Developer A: US1 tools + solver (T018–T024, T019a)
- Once US1 checkpoint passes, Developer B: US2 verify loop (T025–T030)
- Developer C: US3 exit paths (T031–T034) after US2 tools exist

---

## Notes

- [P] tasks = different files, no dependencies on incomplete tasks in the same batch
- [Story] label maps task to user story for traceability
- No automated unit/integration tests — constitution mandates manual E2E
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
