# Quickstart: Zmail CTF Flag Solver

## Prerequisites

- JDK 23 at `C:\tools\jdk-23.0.2`
- Maven 3.9+
- Environment variables:
  - `OPENROUTER_API_KEY` — OpenRouter API key
  - `HUB_API_KEY` — AG3NTS hub API key

## Setup

```powershell
$env:JAVA_HOME = "C:\tools\jdk-23.0.2"
$env:OPENROUTER_API_KEY = "<your-openrouter-key>"
$env:HUB_API_KEY = "<your-hub-key>"
```

## Build

```powershell
cd C:\priv\aidevs4-cwiczenia\s02e04
mvn -q clean package
```

## Run

```powershell
java -jar target\s02e04-0.0.1-SNAPSHOT.jar
```

Or:

```powershell
mvn -q spring-boot:run
```

No command-line arguments. Application runs once, logs to console and `logs/s02e04.log`, exits on flag or hard failure.

## Expected Success Output

Console contains tool/model trace logs and a clear success line with flag:

```
SUCCESS: Flag found: {FLG:...}
```

## Expected Failure Output

After 10 completed hub verification attempts without flag, process exits with code `1` and prints:

```
HARD FAIL: Verification limit reached without flag
```

After 10 consecutive inbox re-fetches without discovering a new clue:

```
HARD FAIL: Exploration limit reached without sufficient clues
```

## Configuration Overrides

Edit `src/main/resources/application.yml` or use env-specific profile:

| Key | Env var | Default |
|-----|---------|---------|
| `spring.ai.openai.api-key` | `OPENROUTER_API_KEY` | — |
| `app.hub.api-key` | `HUB_API_KEY` | — |
| `app.hub.zmail-url` | — | `https://hub.ag3nts.org/api/zmail` |
| `app.hub.verify-url` | — | `https://hub.ag3nts.org/verify` |
| `app.hub.verification-limit` | — | `10` |
| `app.hub.exploration-refetch-limit` | — | `10` |
| `app.hub.list-action` | — | `list` |
| `app.llm.model` | — | `nvidia/nemotron-3-super-120b-a12b:free` |
| `app.system-prompt` | — | see `contracts/system-prompt.md` |

## Troubleshooting

| Symptom | Action |
|---------|--------|
| OpenRouter 404 "No endpoints support tool use" | Switch `app.llm.model` to a tool-capable model on OpenRouter |
| Empty hub response | Check `HUB_API_KEY`; inspect tool logs |
| Repeated cached message WARN | Expected for re-read same rowID; ensure LLM focuses on new rowIDs after inbox refresh |
| Build fails on Java version | Confirm `JAVA_HOME` points to JDK 23 |

## Manual Verification Checklist

- [ ] `help` action succeeds once at startup
- [ ] Message list returns rowIDs
- [ ] Message content readable; cache WARN on second read of same rowID
- [ ] `reportClueCandidate` stores new clue values and resets exploration counter
- [ ] hubVerifyTool rejects malformed clues without hub call
- [ ] Flag path exits immediately
- [ ] 10th failed verify exits with hard fail
