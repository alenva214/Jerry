# Reviewed local workflows

Use a private, editable preview; bind a positive **Run** tap to the exact immutable draft displayed, and discard it on edit, exit, or profile change. The parser accepts only fixed action names with bounded numeric fields. A model may suggest draft strings, but never receives an execution hook. No clipboard/OCR text should implicitly submit a plan. No outbound actions, shell, or arbitrary touch input.

- `checklist`, `timer 4`, `volume 40`, and one optional final `open wifi settings`, `open bluetooth settings`, or `open display settings`.
- Use the existing checklist display, TimerBell, and trusted Android volume/settings APIs. Inputs are local. A visible settings handoff means the panel opened, not that a setting changed.
- Report each completed, failed, or skipped step. Earlier completed actions are not rolled back. Re-review before retrying to avoid duplicating timers. Pass a cancellation predicate tied to the current reviewed session.
- Add the module and `tests/BoundedWorkflowTest.java` to the host Java test compilation and invoke its main method.

## Open-source foundation assessed

[Google AI Edge LiteRT-LM, Kotlin manual tool calling](https://github.com/google-ai-edge/LiteRT-LM/blob/4491d04ab93a83543d997944540b3a8f503eb712/docs/api/kotlin/getting_started.md) and [upstream Apache-2.0 LICENSE at the same revision](https://github.com/google-ai-edge/LiteRT-LM/blob/4491d04ab93a83543d997944540b3a8f503eb712/LICENSE). Manual dispatch is useful inspiration: app code, not model output, decides what to call. Automatic tool execution is not suitable for this reviewed sequence. The module is independently authored Java; **no upstream source copied or adapted**, no new dependency, and no change to the existing Gemma runtime.
