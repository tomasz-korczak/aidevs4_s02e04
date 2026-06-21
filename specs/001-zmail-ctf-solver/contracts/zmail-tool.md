# Contract: zMailTool

**Type**: Spring AI `@Tool` function  
**HTTP**: `POST ${app.hub.zmail-url}` (default `https://hub.ag3nts.org/api/zmail`)  
**Content-Type**: `application/json`

## Tool Signature (exposed to LLM)

```
zMailTool(action: string, additionalParams: map<string, object>?) → string (JSON)
```

| Parameter | Required | Description |
|-----------|----------|-------------|
| `action` | yes | zMail API action name (e.g. `help`, list, read, search — discover via `help`) |
| `additionalParams` | no | Action-specific fields merged into request JSON root |

`apikey` is **not** exposed to the model; injected server-side from `HUB_API_KEY`.

## Request Assembly

```json
{
  "apikey": "<from HUB_API_KEY>",
  "action": "<action>",
  ...additionalParams entries merged at root level...
}
```

## Response

Return full response body as `String` (JSON unchanged).

## Caching Rule (read content actions)

When `action` fetches message body and `additionalParams` contains `rowID` (or action-equivalent id field per `help` output):

1. If `rowID` in cache → log `WARN` `"Returning cached message content for rowID={}"`, return cached JSON.
2. Else POST, store in cache keyed by `rowID`, return response.

## Inbox list / exploration counter

When `action` equals `app.hub.list-action` (default `list`):

1. First list call in the run: record baseline only; do **not** increment `ExplorationRefetchTracker`.
2. Second and subsequent list calls: increment counter (unless reset by new `reportClueCandidate`).
3. When counter reaches `app.hub.exploration-refetch-limit`, signal hard fail to solver.

## Constraints

- Read-only usage: no send/delete/modify actions invoked by application logic.
- `help` action: call **once** at start of run; **runtime enforced** — a second `help`
  call MUST return an error message to the LLM without POSTing to the hub.
- Seen `rowID` re-read: if content read is blocked because `rowID` was already seen,
  return an error message to the LLM without calling the hub (e.g.
  `Message rowID already seen; re-read not allowed`).
- **Deleted message**: If a content read returns hub error (message not found / deleted),
  mark `rowID` seen, return error JSON to LLM (e.g. `Message deleted or unavailable;
  rowID skipped`), do not throw; preserve existing `ClueCandidateStore` entries (FR-006).

## Cache staleness

Cache is retained for the entire run. Stale content relative to the live mailbox is an
accepted tradeoff; cache hits MUST log `WARN`.

## Search (if supported)

Gmail-like query operators: `from:`, `to:`, `subject:`, `OR`, `AND`.  
Emails are in **Polish** — factor into search terms.

## Hints for LLM (system prompt)

- Messages from `proton.me` may contain clues.
- Messages from/signed by **Wiktor** (Polish name) are high priority — read carefully.
