# Contract: OpenRouter / Spring AI Chat

**Provider**: OpenRouter via Spring AI OpenAI-compatible client  
**Starter**: `spring-ai-starter-model-openai`

## Configuration

| Property | Value |
|----------|-------|
| `spring.ai.openai.base-url` | `https://openrouter.ai/api` |
| `spring.ai.openai.api-key` | `${OPENROUTER_API_KEY}` |
| `spring.ai.openai.chat.options.model` | `${app.llm.model}` |

Default model: `nvidia/nemotron-3-super-120b-a12b:free`

## Chat Loop

`ChatClient` with:
- System prompt from `app.system-prompt`
- Registered tools: `zMailTool`, `reportClueCandidate`, `hubVerifyTool`
- Tool-call loop until model returns final text or application detects flag / hard fail

## Wiring requirements

- `ToolLoggingAspect` MUST advise all `@Tool` methods (enabled via `@EnableAspectJAutoProxy`).
- `CtfSolverService` MUST invoke `ModelCommunicationLogger` before/after each `ChatClient` call.
- Requires `spring-boot-starter-aop` in `pom.xml`.

## Logging Contract

Normative requirements: Spec §FR-012, §FR-013, §FR-014.

Output destinations: console (FR-012) and `logs/s02e04.log` (FR-013).

Every model round-trip logs at `INFO` to `pl.tomaszko.s02e04.model`:

- System prompt (full)
- Tool definitions (names + descriptions)
- User/message payload sent
- Assistant response (including tool call requests and final text)

## Tool Execution Logging

Every `@Tool` invocation logs at `INFO` to `pl.tomaszko.s02e04.tool`:

- Tool name
- Parameters (action, additionalParams / clue values)
- Result body (truncation optional if > N chars, but default full JSON)

Cache hits on zMail read log at `WARN` on `pl.tomaszko.s02e04.tool`.
