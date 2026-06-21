# Contract: hubVerifyTool

**Type**: Spring AI `@Tool` function  
**HTTP**: `POST ${app.hub.verify-url}` (default `https://hub.ag3nts.org/verify`)  
**Content-Type**: `application/json`

## Tool Signature (exposed to LLM)

```
hubVerifyTool(password: string, date: string, confirmationCode: string) → string (JSON or text)
```

| Parameter | Required | Format |
|-----------|----------|--------|
| `password` | yes | Employee system password (non-empty) |
| `date` | yes | `YYYY-MM-DD` — security dept. power plant attack plan date |
| `confirmationCode` | yes | `SEC-` + 32 characters (36 total) from security tickets |

`apikey` and `task` are fixed server-side (`HUB_API_KEY`, `"mailbox"`).

## Request Body

```json
{
  "apikey": "<from HUB_API_KEY>",
  "task": "mailbox",
  "answer": {
    "password": "<password>",
    "date": "<YYYY-MM-DD>",
    "confirmation_code": "<SEC-...>"
  }
}
```

## Response Semantics

| Outcome | Response | Application action |
|---------|----------|-------------------|
| Success | Contains `{FLG:...}` | Log success + flag, exit 0 |
| Correction | Field-specific hints | Resume mailbox exploration; fix clues |
| Ambiguous | Neither flag nor clear hints | Count attempt; feed raw response to LLM |
| Transient HTTP error | Timeout / 5xx / connection | Retry; **do not** count attempt |

## Candidate selection (FR-009a)

`ClueCandidateStore` holds all reported candidates per clue type. The LLM chooses which
values to pass to `hubVerifyTool`; tool descriptions or solver context SHOULD surface
stored candidates. Hub correction feedback is used to eliminate or replace candidates.

## Pre-conditions (application guard)

All three parameters MUST pass `ClueFormatValidator` before HTTP call. If invalid, tool returns error message to LLM without calling hub (no attempt consumed).

## Attempt Limit

Default **10** completed responses (`app.hub.verification-limit`). After limit without flag → hard fail exit.
