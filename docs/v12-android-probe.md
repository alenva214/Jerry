# v12 Android integration probe

Uses published ADK Android and LiteRT-LM adapters on a verification branch. The probe borrows Friday's synced local Gemma engine and exposes only a typed, read-only battery function. Gemma sees a capability instruction and decides whether to emit a tool call; the app does not identify the requested function by words. The probe is explicit from **Tools → Agent readiness → Test the local agent with battery status**, makes no cloud calls, never runs on page opening, and only reports verified Android evidence.

This is not the v12 chat cutover. It does not replace full chat, mini chat or audio entry points. It does not implement screenshot handling, live OpenRouter or SearXNG in the app. The Android dependency requires a newer compile SDK; minSdk and targetSdk are unchanged. ADK's published adapter expects an earlier LiteRT runtime, so the existing 0.19.1 runtime remains pinned and must be checked on a phone rather than assumed compatible after compilation.

Build gates: exact Android verification-branch CI, test opening and cancelling the probe, test the imported Gemma 4 E2B model, and confirm the read battery result. No package signing or update compatibility promise. Do not promote this branch or present its artifact as finished v12.
