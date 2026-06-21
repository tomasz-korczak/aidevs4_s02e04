# Contract: reportClueCandidate

**Type**: Spring AI `@Tool` function (local, no HTTP)

## Tool Signature (exposed to LLM)

```
reportClueCandidate(clueType: string, value: string) → string
```

| Parameter | Required | Values |
|-----------|----------|--------|
| `clueType` | yes | `date`, `password`, or `confirmation_code` |
| `value` | yes | Candidate extracted from mailbox content |

## Behavior

1. Store `value` under `clueType` in `ClueCandidateStore` (multiple values per type allowed).
2. If `value` is **new** for that `clueType`, reset `ExplorationRefetchTracker` counter.
3. Return acknowledgment JSON, e.g. `{"stored": true, "clueType": "...", "value": "...", "newCandidate": true}`.

## LLM obligation

After reading message content via zMailTool, the LLM MUST call `reportClueCandidate` for
each candidate clue value found before continuing exploration.

## Related requirements

- Spec §FR-004a, §FR-005a, §FR-009a
- Resets exploration limit counter on new candidate only
