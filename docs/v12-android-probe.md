# v12 Android integration probe

Uses published ADK Android and LiteRT-LM adapters on a verification branch. The probe borrows Friday's synced local Gemma engine and exposes only a typed, read-only battery function. Gemma sees a capability instruction and decides whether to emit a tool call; the app does not identify the requested function by words. The probe is explicit from **Tools → Agent readiness → Test the local agent with battery status**, makes no cloud calls, never runs on page opening, and only reports verified Android evidence.

This is not the v12 chat cutover. It does not replace full chat, mini chat or audio entry points. It does not implement screenshot handling, live OpenRouter or SearXNG in the app. The Android dependency requires a newer compile SDK; minSdk and targetSdk are unchanged. ADK's published adapter expects an earlier LiteRT runtime, so the existing 0.19.1 runtime remains pinned and must be checked on a phone rather than assumed compatible after compilation.

Build gates: exact Android verification-branch CI, test opening and cancelling the probe, test the imported Gemma 4 E2B model, and confirm the read battery result. No package signing or update compatibility promise. Do not promote this branch or present its artifact as finished v12.

## Optional read-only chat experiment

The next branch adds a per-profile switch (off by default). With it on, the same ADK runner handles recognized voice transcripts, mini chat and full chat. It provides local history as bounded data, uses the existing native engine and exposes the typed battery and checklist functions. It does not route actions by keywords or fall back to the old recognizer while enabled. Other capabilities, images and cloud are not available in this mode; switch it off for the existing app behavior. The original manual controls are untouched. Neither this mode nor the probe is a complete v12 release. Try three paraphrases for battery and checklist and an unsupported screenshot in each chat; verify no side effects and no invented completion. Check both profiles and disabling the switch during a run. Host wiring checks are not device behavior tests.
