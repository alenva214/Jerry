# 11.1 agent audit and verification

**Finding:** The main gap isn't another large model. A model can produce a
plausible plan, yet still fail to detect real effects, recover safely, or show
the user what is ready on the phone. Keep Gemma as the controller, existing
LangGraph4j for bounded actions, and OpenRouter Free for opt-in text advice.

| Gap | Reference and solution | 11.1 disposition |
|---|---|---|
| Trustworthy completion | Android [Settings intents](https://developer.android.com/reference/android/provider/Settings#ACTION_WIFI_SETTINGS) and [monotonic elapsed time](https://developer.android.com/reference/android/os/SystemClock#elapsedRealtime()). Distinguish an observed effect from a request. | Fixed for reviewed timer creation and Settings handoffs. Verify the same-profile timer record/deadline; don't claim an exact alarm or an observed settings panel. |
| Safe, visible recovery | [LangGraph4j](https://github.com/langgraph4j/langgraph4j) supports explicit state and human-interrupt patterns. Use the existing bounded graph; no generic replay. | Full and floating chat both offer a fresh approval for only actions never attempted. Completed and failed actions aren't repeated. Cancelling doesn't resume anything. |
| Debugging without exposing internal work | [OpenAI Agents SDK tracing](https://github.com/openai/openai-agents-python/blob/main/docs/tracing.md) separates operations from their display. Adopt the separation, not remote tracing. | Agent readiness checks local setup and shows the last model route. Existing Task Activity retains only workflow step types/outcomes. No raw tool traces or reasoning export. |
| Repeatable agent regression tests | [OpenAI Evals](https://github.com/openai/evals) is a reference for explicit expected outcomes and regression cases. | Added an offline failure-injection matrix and readiness/privacy checks to existing tests. No API or service required. |
| Task continuity after interruption or restart | LangGraph4j can persist state. Resume with **fresh review**, not replay or automatic execution, if an earlier effect is uncertain. | Open. Task receipts are historical, not executable checkpoints. |
| More verified tools and composable plans | Define each tool's input, capability/permission, verification, and explicit blocked result before adding it to a plan. | Open: reviewed native calendar draft and richer timer controls. Existing plan cap remains four steps. |
| Planner and routing quality across real requests | Expand fixture set by task intent, noise/ASR, ambiguity, mixed supported/unsupported requests, cancellation and Free-provider errors. | Runtime/failure fixtures improved; real handset ASR/model-routing success rates still unknown. |
| Responsive long jobs and sound evidence | Add bounded run state, cooperative Stop, elapsed/result metrics, and final-only streaming. | Open. Current reviewed Android workflow is deliberately short and not a background agent. |

This is an independent adaptation of the design patterns. No referenced SDK,
framework dependency, cloud telemetry, or paid service was newly imported.

## Manual handset acceptance

1. Open **Tools → Agent readiness** with Jarvis and Friday. Check that the
   model/route/key status reflects the selected profile. Opening the screen
   must not send a request or run a workflow.
2. In normal full chat request **Show my checklist, set a 2-minute timer,
   then open Wi-Fi settings**. Review and explicitly run; verify the countdown
   by asking **List my timers**, and check that Android's panel appeared.
3. Repeat while the timer still exists so the timer step cannot be safely
   repeated. Check that the failed timer is named and the Settings step is
   skipped. Leave the chat or cancel recovery and ensure nothing else runs.
4. Repeat inside floating mini chat, then separately accept **Review skipped
   steps** and confirm only the remaining native panel request. Completed
   steps and uncertain effects are never retried.
5. Check opt-in with a text question and the Dashboard model route. A saved
   key and local readout do not authenticate a provider.
