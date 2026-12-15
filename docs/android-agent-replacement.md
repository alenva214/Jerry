# Replace the planning path with one Android agent runner

Status: investigation; no runtime change in this branch. Baseline: Friday 11.1 Preview 3.

## What is broken today

Voice transcripts and mini chat both enter PetService.handle; full chat has a separate dispatch path. The existing GraphMessageRouter routes the result of a narrow text classifier. The existing workflow graph executes a prevalidated list, not a model/tool/result loop. Unmatched requests can therefore get different treatment in full and floating chat. The custom planner should not stay as a parallel fallback after replacement.

## Candidate and verified compatibility

- [Google ADK for Kotlin](https://github.com/google/adk-kotlin) (Apache-2.0) has an actual runner, session lifecycle, tool API, Java interoperability, and an Android LiteRT-LM example. Reviewed upstream 711c0e607766752ff7311aeb64590bc56ee26ba9. Keep Gemma local; do not import Firebase, server, remote execution, or telemetry modules.
- Inspected the published 2.1.0 core-android and litertlm-android AAR metadata. Both require compile SDK 37, while Friday uses 35. The published LiteRT-LM adapter declares runtime 0.16.1, while Friday uses 0.19.1. Do not force alignment or downgrade the tested Gemma runtime without an Android compatibility build and model test. Prefer testing the ADK runner with Friday's existing model adapter first; assess an SDK upgrade on the verification branch while preserving minSdk 26.
- [OpenAI Codex](https://github.com/openai/codex) is a coding-agent reference rather than a drop-in Android engine. Adopt its separation of orchestration, tools, and approval; don't bundle a terminal, remote-control service, or filesystem authority.
- [OpenAI Agents SDK runner](https://github.com/openai/openai-agents-python/blob/main/docs/running_agents.md) provides a clear reference for looping over tool results and bounding the run. [Koog](https://github.com/JetBrains/koog) is the Android-compatible framework alternative to evaluate if the ADK compatibility gate fails.

## Acceptance gates

1. Voice transcription, mini chat and full chat submit the same typed request to one profile/session-aware agent entry point. Invoke the real framework runner with a deterministic fake model first. Simple chat should finish in one turn.
2. Drive the same checklist → timer → Wi-Fi fixture through all three entries. Check the timer record/countdown, label the settings handoff accurately, and show the same result across surfaces. A failed or uncertain effect stops unsafe follow-on work; never retry an uncertain write.
3. Verify finite model/tool calls, cancellation, duplicate approvals, ambiguity needing clarification, malformed model tool data, stale UI/profile and device rotation. Keep external effects explicitly reviewed. Do not ask users to review each internal planning step.
4. Run real local Gemma on Android before claiming parity. Verify ASR, Gemma tool behavior and usable latency separately from host fixtures and Android compilation. Connect only existing bounded tools until these gates pass.
5. Replace the old planner routes only after this candidate passes; preserve approved UI, chats, model data, confirmation and result evidence. Add public web lookup and narrowly scoped app actions after the common runner is reliable.
