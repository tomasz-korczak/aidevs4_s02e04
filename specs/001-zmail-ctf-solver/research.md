# Research: Zmail CTF Flag Solver

**Date**: 2026-06-21

## Spring Boot & Java

**Decision**: Spring Boot **3.5.3** on **Java 23** (`C:\tools\jdk-23.0.2`), Maven build.

**Rationale**: Spring Boot 3.5.x is the latest stable 3.x line as of plan date; supports Java 23. User-provided JDK path used in `JAVA_HOME` / Maven toolchains for local builds.

**Alternatives considered**:
- Spring Boot 4.x + Spring AI 2.x — newer but larger migration surface; unnecessary for a one-shot CTF console app.
- Java 21 — LTS default for Spring; rejected because user explicitly targets JDK 23.

## Spring AI Version

**Decision**: Spring AI **1.1.7** BOM with `spring-ai-starter-model-openai`.

**Rationale**: Official compatibility matrix pairs Spring AI 1.1.x with Spring Boot 3.5.x. Spring AI 2.x requires Spring Boot 4.x.

**Alternatives considered**:
- Spring AI 1.0.x — older API surface; 1.1.7 is current stable on the 3.5 train.
- Direct HTTP client to OpenRouter — rejected; constitution and user require Spring AI with annotations.

## OpenRouter Integration

**Decision**: Configure Spring AI OpenAI-compatible client for OpenRouter:

```yaml
spring.ai.openai.base-url: https://openrouter.ai/api
spring.ai.openai.api-key: ${OPENROUTER_API_KEY}
spring.ai.openai.chat.options.model: ${app.llm.model}
```

**Rationale**: OpenRouter exposes an OpenAI-compatible chat completions API; Spring AI `OpenAiChatModel` + `@Tool` function calling is the standard integration path.

**Alternatives considered**:
- Dedicated OpenRouter starter — none in Spring AI; OpenAI starter is the documented approach.
- WebFlux client — unnecessary; blocking `RestClient`/`RestTemplate` sufficient for single-run tool loop.

**Risks**:
- Not all OpenRouter free models support tool calling. Selected model `nvidia/nemotron-3-super-120b-a12b:free` must be validated at runtime; document fallback in quickstart if tool use fails.

## Application Type

**Decision**: Spring Boot console app (`spring.main.web-application-type: none`) started via `CommandLineRunner`; no embedded web server, no CLI arguments.

**Rationale**: Matches constitution zero-argument console entry and spec FR-001.

## HTTP Client for Hub Tools

**Decision**: Spring `RestClient` (Boot 3.5 default) for zMail and hub verify POST calls; JSON via Jackson.

**Rationale**: Minimal dependencies; aligns with Spring stack. Separate from Spring AI HTTP client.

## Tool Calling Pattern

**Decision**: Spring AI `@Tool`-annotated methods on `@Component` beans (`ZMailTool`, `HubVerifyTool`), registered via `MethodToolCallbackProvider` / `ChatClient` tool callbacks.

**Rationale**: User requested Spring/Spring AI annotations where possible; keeps tool definitions co-located with HTTP logic.

## Message Content Cache

**Decision**: In-memory `ConcurrentHashMap<String, String>` keyed by zMail message `rowID`; on cache hit log **WARN** and return cached JSON; on miss POST and store.

**Rationale**: User requirement; reduces duplicate hub calls while surfacing stale-read risk in logs (dynamic mailbox).

## Verification Attempt Accounting

**Decision**: Application-side `VerificationAttemptTracker` bean:
- Increment only on completed hub response (flag, correction, or ambiguous JSON body).
- Do **not** increment on HTTP timeout/connection failure; retry same payload.

**Rationale**: Aligns with spec clarifications and FR-011.

## Logging

**Decision**: Logback via `logback-spring.xml`:
- Console + rolling file appender (`logs/s02e04.log`).
- ERROR+ events routed to stderr via dedicated Logback appender; INFO/WARN to stdout.
- Dedicated loggers: `pl.tomaszko.s02e04.tool` (tool params/results), `pl.tomaszko.s02e04.model` (prompts, tool defs, responses).
- AOP or wrapper around tool methods and `ChatClient` calls for structured logging.

**Rationale**: User requires console + file logging with full tool and model I/O visibility.

## Seen-Message Tracking

**Decision**: Application maintains `Set<String> seenRowIds`; on inbox re-fetch only enqueue unread rowIDs for content fetch.

**Rationale**: User direction: after full pass, re-read inbox but inspect **only new** messages.

## Clue Format Validation

**Decision**: `ClueFormatValidator` utility invoked before `hubVerifyTool` HTTP call (application layer guard in addition to LLM instructions).

**Rationale**: Spec FR-007/FR-007a — block verify until date `YYYY-MM-DD`, confirmation `SEC-` + 32 chars, password non-empty.

## Build Coordinates

**Decision**: Maven `groupId=pl.tomaszko`, `artifactId=s02e04`, packaging `jar`, Spring Boot repackage executable.

**Rationale**: User-specified coordinates.
