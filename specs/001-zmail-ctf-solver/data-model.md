# Data Model: Zmail CTF Flag Solver

**Date**: 2026-06-21

## Runtime Entities (in-memory, single run)

### ClueSet

| Field | Type | Validation | Source |
|-------|------|------------|--------|
| `date` | `String` | `YYYY-MM-DD` regex | Mailbox messages |
| `password` | `String` | non-blank | Mailbox messages |
| `confirmationCode` | `String` | `SEC-` + exactly 32 chars (36 total) | Security dept. tickets |

**Relationships**: Aggregated via `reportClueCandidate` tool calls; multiple candidates per field tracked in `ClueCandidateStore` (spec FR-004a, FR-009a).

**State**: incomplete → format-valid → submitted → confirmed (flag) or corrected.

### EmailMessageRef

| Field | Type | Notes |
|-------|------|-------|
| `rowID` | `String` | Primary identifier in zMail API |
| `seen` | `boolean` | Set true after content read or skipped |
| `metadata` | `Map` / JSON fragment | From list action; optional cache |

**Lifecycle**: appears in list → content fetched (or cache hit) → may disappear on re-list.

### MessageContentCacheEntry

| Field | Type | Notes |
|-------|------|-------|
| `rowID` | `String` | Cache key |
| `contentJson` | `String` | Full JSON response from zMail read action |
| `fetchedAt` | `Instant` | Diagnostic only |

**Rule**: Return from cache with WARN log; never evict during run unless memory policy added later.

### VerificationAttempt

| Field | Type | Notes |
|-------|------|-------|
| `attemptNumber` | `int` | 1..`hubVerificationLimit` |
| `submittedClues` | `ClueSet` | Snapshot at submit time |
| `responseBody` | `String` | Raw hub JSON/text |
| `outcome` | enum | `FLAG`, `CORRECTION`, `AMBIGUOUS`, `TRANSIENT_FAILURE` |

**State transitions**:
- `TRANSIENT_FAILURE` → retry same submission (no attempt consumed)
- `CORRECTION` / `AMBIGUOUS` → increment counter, resume exploration
- `FLAG` → terminal success

### SolverRunState

| Field | Type | Notes |
|-------|------|-------|
| `seenRowIds` | `Set<String>` | Messages already inspected |
| `helpInvoked` | `boolean` | zMail `help` only once per run |
| `verificationAttemptsUsed` | `int` | Max from `app.hub.verification-limit` (default 10) |
| `flag` | `String` | `{FLG:...}` when found |
| `terminalStatus` | enum | `RUNNING`, `SUCCESS`, `HARD_FAIL` |

## External API Payloads (not persisted)

### ZMailRequest

```json
{
  "apikey": "<HUB_API_KEY>",
  "action": "<action>",
  "...": "action-specific fields via additionalParams map"
}
```

Mandatory: `apikey`, `action`. Optional flexible map merged into root JSON.

### HubVerifyRequest

```json
{
  "apikey": "<HUB_API_KEY>",
  "task": "mailbox",
  "answer": {
    "password": "<string>",
    "date": "YYYY-MM-DD",
    "confirmation_code": "SEC-..."
  }
}
```

### HubVerifyResponse (conceptual)

Either:
- Flag string containing `{FLG:...}`, or
- JSON/text with per-field correction hints for `password`, `date`, `confirmation_code`.

## Configuration Properties (`AppProperties`)

| Property | Env / Default | Purpose |
|----------|---------------|---------|
| `app.hub.api-key` | `HUB_API_KEY` | Hub authentication |
| `spring.ai.openai.api-key` | `OPENROUTER_API_KEY` | LLM authentication |
| `app.hub.zmail-url` | `https://hub.ag3nts.org/api/zmail` | zMail endpoint |
| `app.hub.verify-url` | `https://hub.ag3nts.org/verify` | Verify endpoint |
| `app.hub.verification-limit` | `10` | Max completed verify attempts |
| `app.hub.exploration-refetch-limit` | `10` | Max consecutive inbox re-fetches without new clue |
| `app.hub.list-action` | `list` | zMail action name that fetches inbox list (FR-005a) |
| `app.llm.model` | `nvidia/nemotron-3-super-120b-a12b:free` | OpenRouter model id |
| `app.system-prompt` | see `contracts/system-prompt.md` | LLM system template |

## Validation Rules Summary

| Clue | Rule |
|------|------|
| `date` | `^\d{4}-\d{2}-\d{2}$` |
| `confirmation_code` | `^SEC-.{32}$` (36 chars total) |
| `password` | `not blank` |
