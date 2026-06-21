# Feature Specification: Zmail CTF Flag Solver

**Feature Branch**: `001-zmail-ctf-solver`

**Created**: 2026-06-21

**Status**: Draft

**Input**: User description: "Application solely to win a capture-the-flag game. Communicates with an LLM via OpenRouter, exposes tools for the model. Goal achieved by exploring zmail API and reading emails to find 3 crucial informations: date (YYYY-MM-DD) of security department power plant attack plan, employee system password, confirmation_code (SEC- + 32 chars). zMailTool read-only for mailbox access. When all 3 found, verify via hubVerifyTool — returns flag {FLG:...} or correction directions. Shutdown on flag. Hard fail after 10 hub verifications without flag."

## Clarifications

### Session 2026-06-21

- Q: When multiple messages contain different candidate values for the same clue, how should the solver choose what to submit? → A: Track all candidates in ClueCandidateStore; LLM selects values for hubVerifyTool; use hub feedback to narrow.
- Q: If a clue value does not match its required format before calling hubVerifyTool, what should happen? → A: Pause exploration until the LLM finds a format-valid replacement.
- Q: If hubVerifyTool is unavailable or times out, how should that affect the 10-attempt limit? → A: Retry the same submission; transient failures do not count toward the 10 attempts.
- Q: After a full pass over the message list without finding all three clues, what should the solver do? → A: Re-fetch the message list and continue exploring until all three clues are found.
- Q: If hubVerifyTool returns neither a flag nor actionable correction directions, what should the solver do? → A: Count as one verification attempt; resume exploration using the raw response as context.
- Q: Should detailed tool/model logging and file logging be normative spec requirements? → A: Yes — console + file; log all tool params/results and model prompts/responses.
- Q: How should "inspect only new messages" be enforced? → A: Application tracks seen rowIDs; block re-read of seen messages for entire run (hub will not request re-read).
- Q: How should `help` once per run be enforced? → A: Runtime block — second `help` returns error without calling hub.
- Q: Message content cache vs live mailbox staleness? → A: Keep cache for entire run; accept staleness; WARN on cache hit.
- Q: Hard-failure output format? → A: Exit code 1; console message `HARD FAIL: Verification limit reached without flag`.
- Q: Will hub correction require re-reading prior messages? → A: No — hub will not request message re-read; seen rowIDs remain blocked for the run.
- Q: Bound on exploration when fewer than three clues are found? → A: Hard fail after 10 full inbox re-fetches without discovering a new clue.
- Q: Success output format? → A: Exit code 0; console line `SUCCESS: Flag found: {FLG:...}`.
- Q: What resets the exploration refetch counter (FR-005a)? → A: When a new candidate clue value is extracted for date, password, or confirmation_code.
- Q: What does zMailTool return when a seen rowID re-read is blocked? → A: Error message to the LLM without calling the hub.
- Q: How should the application detect a newly extracted clue candidate (FR-005a)? → A: LLM calls `reportClueCandidate` tool when it identifies a candidate value.
- Q: Who enforces inbox re-fetch when a pass completes without all three clues? → A: LLM initiates list refresh via zMailTool; CtfSolverService detects when all known rowIDs are seen but fewer than three clue types have candidates and injects a system reminder to re-fetch the inbox before continuing.
- Q: What event increments the exploration refetch counter? → A: Each inbox list action after the first list fetch in the run; the initial list does not increment.
- Q: Who selects the "best guess" when multiple candidates exist? → A: The LLM selects values passed to hubVerifyTool; ClueCandidateStore retains all candidates for context; hub correction feedback narrows choices.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Autonomous Mailbox Exploration (Priority: P1)

As the operator, I run the application once with no further input. The solver autonomously
explores the corporate mailbox to locate three required clues hidden across email messages.

**Why this priority**: Without discovering the three clues, verification and flag retrieval
are impossible. Email exploration is the foundation of the entire challenge.

**Independent Test**: Run the application against the live mailbox environment and confirm
it retrieves a message list and reads individual messages, surfacing candidate values for
at least one of the three required clue types.

**Acceptance Scenarios**:

1. **Given** a live mailbox with messages, **When** the application starts, **Then** it
   retrieves the full message list without manual intervention.
2. **Given** a message list, **When** the solver inspects messages one by one, **Then** it
   can read full message content and extract text relevant to the three clue types.
3. **Given** a mailbox where new messages arrive or old messages are deleted during the
   run, **When** the solver re-fetches or continues exploration, **Then** it adapts to the
   current mailbox state rather than relying on stale data.

---

### User Story 2 - Clue Verification and Correction Loop (Priority: P2)

As the operator, I expect the solver to submit all three discovered clues for verification
and use detailed feedback to correct mistakes by searching additional messages.

**Why this priority**: Clues may be incomplete or wrong on first attempt; the verification
feedback loop is essential to converge on the correct answer.

**Independent Test**: Provide three clue values (correct or intentionally wrong) and
confirm the solver submits them, interprets the verification response, and either receives
a flag or adjusts its search based on correction directions.

**Acceptance Scenarios**:

1. **Given** all three clues have been identified, **When** the solver submits them for
   verification, **Then** the verification service responds with either a flag or
   detailed directions indicating what is wrong.
2. **Given** a verification response with correction directions, **When** the solver
   processes the feedback, **Then** it resumes mailbox exploration to find corrected
   values before submitting again.
3. **Given** fewer than three clues have been found, **When** the solver evaluates its
   state, **Then** it continues email exploration rather than submitting an incomplete
   verification request.
4. **Given** a candidate clue value fails format validation, **When** the solver
   prepares for verification, **Then** it resumes mailbox exploration to find a
   format-valid replacement rather than submitting to the hub.

---

### User Story 3 - Flag Capture or Hard Failure (Priority: P3)

As the operator, I want the application to exit successfully when the flag is found, or
fail clearly when the challenge cannot be solved within the allowed verification attempts.

**Why this priority**: Defines the terminal outcome of the single run — success or
definitive failure — which is the ultimate purpose of the exercise.

**Independent Test**: Run the application to completion and observe either a displayed flag
in the expected format followed by shutdown, or a hard-failure exit after at most 10
completed verification attempts without a flag (transient hub failures retried without
counting toward the limit).

**Acceptance Scenarios**:

1. **Given** a successful verification returning a flag, **When** the solver receives
   the flag, **Then** it displays the flag and shuts down immediately.
2. **Given** 10 completed verification attempts have been made without receiving a flag,
   **When** the 10th completed attempt finishes, **Then** the application terminates with
   a hard failure.
3. **Given** 10 consecutive inbox re-fetches without a new clue candidate, **When**
   the 10th re-fetch completes, **Then** the application terminates with a hard failure.
4. **Given** the application has shut down (success or failure), **When** checked, **Then**
   no further autonomous actions or verification attempts occur.

---

### Edge Cases

- When the mailbox is empty or a full exploration pass fails to locate all three
  required clues, the solver MUST re-fetch the message list and continue exploring;
  it MUST NOT hard-fail or submit partial clues solely because one pass was incomplete,
  unless 10 consecutive inbox re-fetches yield no new clue (see FR-005a).
- When hubVerifyTool is unavailable or times out, the solver MUST retry the same
  submission; transient service failures MUST NOT count toward the 10 verification
  attempt limit. Completed hub responses (flag, correction directions, or ambiguous
  response) each consume one attempt.
- When multiple messages contain conflicting candidate values for the same clue, the solver
  MUST track all candidates; the LLM submits its current best guess via hubVerifyTool
  parameters; the application MUST use hub correction feedback to narrow or replace
  candidates before re-submitting.
- When a previously referenced message has been deleted before re-read, the solver MUST
  skip that message, retain any clues already extracted from it, and continue exploration;
  subsequent passes MUST re-fetch the message list to reflect current mailbox state.
- When hubVerifyTool returns an ambiguous response (neither a flag nor actionable
  correction directions), the solver MUST count it as one verification attempt, pass
  the raw response to the LLM as context, and resume mailbox exploration before
  re-submitting.
- When a candidate clue value fails format validation (e.g., date not `YYYY-MM-DD`,
  confirmation code not `SEC-` + 32 characters), the solver MUST resume mailbox
  exploration to find a format-valid replacement and MUST NOT call hubVerifyTool
  until all three clues pass format validation.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Application MUST run as a single autonomous session with no command-line
  parameters and no mid-run operator input.
- **FR-002**: Application MUST use an LLM as the reasoning agent, with access to
  callable tools exposed for the model to invoke during the run (`zMailTool`,
  `reportClueCandidate`, `hubVerifyTool`).
- **FR-003**: Application MUST provide a read-only mailbox tool (zMailTool) that can
  list all messages and read individual message content; the tool MUST NOT modify,
  send, or delete mail. The `help` action MUST be callable at most once per run;
  a second `help` invocation MUST be rejected at runtime without calling the hub.
- **FR-003a**: Message body content MAY be cached in-memory keyed by `rowID` for the
  duration of the run. Cache hits MUST log a WARNING and return cached content;
  cache staleness relative to the live mailbox is an accepted tradeoff.
- **FR-004**: Application MUST search the mailbox for three required clues:
  - **date**: the date (format `YYYY-MM-DD`) when the security department plans
    attacking the power plant
  - **password**: the employee system password, expected to be found in mailbox content
  - **confirmation_code**: a code (format `SEC-` followed by exactly 32 characters,
    36 characters total) from tickets sent by the security department
- **FR-004a**: Application MUST provide a `reportClueCandidate` tool the LLM invokes
  when it identifies a candidate value in mailbox content. The tool MUST accept
  `clueType` (`date`, `password`, or `confirmation_code`) and `value`, store the
  candidate (retaining multiple candidates per type per FR-009a), and reset the
  exploration refetch counter when the value is new for that clue type.
- **FR-005**: Application MUST follow a typical exploration pattern: retrieve the full
  message list, then inspect messages individually to locate one or more clues. When a
  full pass completes without all three clues found, the application MUST re-fetch the
  message list and continue exploration rather than terminating or submitting partial
  clues. The application MUST track seen message `rowID`s and block content reads for
  already-seen messages for the remainder of the run; a blocked re-read MUST return an
  error message to the reasoning agent without calling the hub. When all messages in
  the current list have been seen but fewer than three clue types have stored candidates,
  `CtfSolverService` MUST inject a system reminder to the LLM to re-fetch the inbox list
  before further exploration.
- **FR-005a**: Application MUST count consecutive full inbox re-fetches that yield no
  new clue. An **inbox re-fetch** is any zMail list action after the first list fetch in
  the run. A **new clue** is recorded when `reportClueCandidate` is called with a
  `value` not previously stored for that `clueType`. The counter MUST reset on each such
  new candidate. After 10 consecutive re-fetches without a new clue (configurable via
  `app.hub.exploration-refetch-limit`, default 10), the application MUST terminate with
  exit code `1` and console message
  `HARD FAIL: Exploration limit reached without sufficient clues`.
- **FR-006**: Application MUST account for a dynamic mailbox where new messages may
  arrive and existing messages may be deleted during the run. If a message is deleted
  before it can be re-read, the application MUST skip it, preserve any clues already
  extracted from prior reads, and re-fetch the message list on subsequent passes. When
  a content read fails because the message no longer exists, the tool MUST mark the
  `rowID` as seen, return an error message to the LLM without failing the run, and
  allow exploration to continue.
- **FR-007**: Application MUST submit all three clues together for verification only
  when each clue has a candidate value that passes format validation (`YYYY-MM-DD` for
  date, `SEC-` + exactly 32 characters for confirmation_code; password has no fixed
  format beyond being non-empty).
- **FR-007a**: When any candidate clue fails format validation, the application MUST
  resume mailbox exploration to locate a format-valid replacement and MUST NOT consume
  a verification attempt until all three clues are format-valid.
- **FR-008**: Application MUST provide a verification tool (hubVerifyTool) that accepts
  the three clues and returns either a flag (format `{FLG:...}`) or detailed directions
  explaining what is wrong.
- **FR-009**: Application MUST interpret verification responses and, on correction
  feedback, resume mailbox exploration to refine clue values before re-submitting.
  On ambiguous hub responses (neither flag nor actionable directions), the application
  MUST count the call as one verification attempt, provide the raw response to the
  reasoning agent, and resume exploration.
- **FR-009a**: When multiple candidate values exist for the same clue, the application
  MUST retain all discovered candidates; the LLM submits its current best guess via
  hubVerifyTool parameters; the application MUST use hub correction feedback to
  eliminate or replace candidates until the correct value is confirmed or attempts
  are exhausted.
- **FR-010**: Application MUST shut down immediately upon receiving a valid flag with
  exit code `0` and console message `SUCCESS: Flag found: {FLG:...}` (substituting the
  actual flag value).
- **FR-011**: Application MUST treat 10 verification attempts as the maximum (configurable
  via `app.hub.verification-limit`, default 10); if no flag is obtained after the final
  allowed attempt, the application MUST terminate with a hard failure using exit code
  `1` and console message `HARD FAIL: Verification limit reached without flag`. A
  verification attempt is consumed when hubVerifyTool returns a completed response — a
  flag, correction directions, or an ambiguous response; transient unavailability or
  timeout MUST be retried without decrementing the remaining attempt count.
- **FR-012**: Application MUST report run progress and outcomes (including the flag on
  success or failure reason on hard fail) to the operator via standard console output.
- **FR-013**: Application MUST write logs to a file (`logs/s02e04.log`) in addition to
  the console for the duration of the run.
- **FR-014**: Application MUST log every tool execution with tool name, parameters, and
  full result body; and every model round-trip with system prompt, tool definitions,
  outbound messages, and assistant response.

### Key Entities

- **Email Message**: A mailbox item with identifiable metadata and readable body content;
  may appear, change, or disappear during the run.
- **Clue**: One of three required pieces of intelligence — date, password, or
  confirmation_code — each with a defined format constraint. Candidates are reported
  via `reportClueCandidate` and stored in application state.
- **Verification Attempt**: A single submission of all three clue values to the
  verification service that receives a completed hub response (flag, correction
  directions, or ambiguous response); consumes one of the maximum 10 allowed attempts.
  Transient hub failures (unavailability, timeout) are retried and do not consume an
  attempt.
- **Verification Response**: Outcome of a verification attempt — a flag, correction
  directions indicating which clues are wrong or incomplete, or an ambiguous response
  that is neither; ambiguous responses consume one attempt and trigger resumed
  exploration with the raw response as context.
- **Flag**: The challenge prize string in `{FLG:...}` format; receiving it ends the run
  successfully.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A single application invocation completes the full explore → verify →
  correct loop without any operator interaction.
- **SC-002**: On success, the operator sees exit code `0` and the console message
  `SUCCESS: Flag found: {FLG:...}` (with the actual flag substituted) before the
  process exits.
- **SC-003**: On failure, the application exits with exit code `1` and prints
  `HARD FAIL: Verification limit reached without flag` after at most 10 completed
  verification attempts.
- **SC-004**: Each of the three clue types, when found, conforms to its defined format
  (date as `YYYY-MM-DD`, confirmation code as `SEC-` + 32 characters) at the time of
  submission.
- **SC-005**: The application never exceeds the configured verification attempt limit
  for completed hub responses in a single run.
- **SC-006**: On exploration failure, the application exits with exit code `1` and prints
  `HARD FAIL: Exploration limit reached without sufficient clues` after at most 10
  consecutive inbox re-fetches without discovering a new clue candidate.

## Assumptions

- OpenRouter credentials and challenge service endpoints are available via environment
  configuration before the run starts.
- The zmail mailbox API and verification hub are reachable for the duration of a typical
  run.
- The LLM is capable of interpreting tool results and verification feedback to guide
  further mailbox exploration.
- Message content is sufficient to derive all three clues through reading; no external
  data sources beyond the mailbox and verification hub are required.
- A single operator runs the application locally or in an equivalent unattended environment.
- Hard failure after 10 verification attempts is acceptable final state when clues cannot
  be confirmed; no retry mechanism across separate runs is in scope.
