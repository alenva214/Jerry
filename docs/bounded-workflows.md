# Reviewed local workflows

Use a private, editable preview; bind a positive **Run** tap to the exact immutable draft displayed, and discard it on edit, exit, or profile change. The parser accepts only fixed action names with bounded numeric fields. A model may suggest draft strings, but never receives an execution hook. No clipboard/OCR text should implicitly submit a plan. No outbound actions, shell, or arbitrary touch input.

- `checklist`, `timer 4`, `volume 40`, and one optional final `open wifi settings`, `open bluetooth settings`, or `open display settings`.
- Use the existing checklist display, TimerBell, and trusted Android volume/settings APIs. Inputs are local. A visible settings handoff means the panel opened, not that a setting changed.
- Report each completed, failed, or skipped step. Earlier completed actions are not rolled back. Re-review before retrying to avoid duplicating timers. Pass a cancellation predicate tied to the current reviewed session.
- Add the module and `tests/BoundedWorkflowTest.java` to the host Java test compilation and invoke its main method.

## Open-source orchestration imported

Use [LangGraph4j Core 1.8.24](https://github.com/langgraph4j/langgraph4j/tree/c09646571cbe48e611d2d9b71fddcb0ae26b87b1), MIT, as the actual runtime. Its graph cycles through the session guard and one bounded action at a time, then exits to a completion node. A fresh graph is created for each explicit approval; no persistent replay, implicit retry, tool capability expansion, or model access to Android actions. `GraphWorkflowEngine` keeps its index and stop reason inside the graph; result details live only in the matching session. The host workflow tests use the exact version and check cancellation, one-shot run, all-active success, stopping after a failure, and immutable preview.

## On-device planning

[Google AI Edge LiteRT-LM, Kotlin manual tool calling](https://github.com/google-ai-edge/LiteRT-LM/blob/4491d04ab93a83543d997944540b3a8f503eb712/docs/api/kotlin/getting_started.md) and [upstream Apache-2.0 LICENSE at the same revision](https://github.com/google-ai-edge/LiteRT-LM/blob/4491d04ab93a83543d997944540b3a8f503eb712/LICENSE). In 8.1.1 Goal drafting calls the open-source runtime’s actual manual tool API (via the existing 0.19.1 dependency). The only exposed schema proposes data and cannot execute; automatic tool dispatch is off. The app independently validates the returned arguments and uses the same validator on a bounded plain-text fallback. No new dependency or upstream source copy.
