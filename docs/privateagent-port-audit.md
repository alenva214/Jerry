# PrivateAgent feature audit

Source: [AbuZar-Ansarii/Jarvis](https://github.com/AbuZar-Ansarii/Jarvis/tree/c1f5fb51e1752db9e0465c05afcf2690986f742b), MIT, copyright (c) 2026 AbuZar Ansarii. Friday's native Java implementations are independently written; no Dart source, permissions manifest, models, or assets were imported. Reviewed the README, service inventory, and diagnostics/translator source. Feature descriptions below describe upstream intent, not proof that its APK works.

| Upstream capability | Friday decision |
|---|---|
| Device specs, RAM, internal storage, battery, thermals, charging telemetry | **Added:** read-only Phone status panel and voice/text command. Battery temperature/voltage are labeled; no claim of charging input wattage, background popup or telemetry. |
| Polyglot translator | **Added:** explicit local text translation, including Malayalam, inside the orb. Automatic two-way microphone and per-language speech are not added. |
| Optical solver / visual perception | **Added:** math, error and receipt presets over the existing consented screenshot or chosen image. Continuous camera, AR and electronics mode are not added. |
| Dual 3D HUD, aura, status chips, motion | Existing Friday and Jarvis profiles, poses and reactive visuals; the independently approved Jarvis Aura preview is not merged here. No Iron Man suit asset imported. |
| Quick bubble, app launcher, screen triage and captions | Existing overlay, app launching, screenshot Q&A, annotation, and consented screen pointer. |
| Notes, knowledge, local preferences, todo, history, personality | Existing journal, explicit memories, checklist and separate profiles; no context self-rewrite. |
| Brain dump, task decoupling, workflow, routine and skill memory | Existing bounded supervisor, reviewed planner/routines, editable steps and failure-stop. Future: reviewed checklist drafts and a visible task queue. No parallel consequential actions by default. |
| Wi-Fi/Bluetooth/brightness, flashlight, volume, calendar/reminder | Existing safe built-in controls or Android-native panels and editors. Not all upstream hardware controls are in Friday. |
| Message drafting, inbox/email/SMS triage | Existing review/share draft; no notification listener or blanket SMS access. Future: selectively shared messages only. |
| File manager | Existing Android picker/share/export groundwork. Added explicit Save As for user-entered text; general file browsing and editing remain separate. No blanket storage access or arbitrary deletion. |
| HUD Chat, streaming/SSE, Markdown and syntax highlighting | Existing local and free-cloud chat with Gemma final replies. Streaming only after final-answer separation, and richer formatting remain candidates. |
| Air gestures, sound radar, proactive voice and always-on continuation | Existing opt-in local wake with a visible Stop button. Added foreground calibration and one-shot proximity gestures for media plus the existing Android screenshot consent. No new background microphone or left/right inference from a binary sensor. |
| Observe/think/act, global accessibility reading, form filling, recovery and macro recorder | Existing screen guidance, explicitly reviewed one-point action and fixed-action workflows. No unrestricted app inspection, hidden recordings, silent system-dialog dismissal or unattended replay. |
| Hermes auto-evolution, self-synthesized user memory and rules | Existing pinned rules, explicit memory and reviewed routine saving. Do not let a model rewrite its own permissions or silently memorialize conversations. |
| Network audit, port sweeps and camera detection | Not imported. Privacy-preserving connected-network status could be evaluated separately; no automatic probing. |
| Code Black deceptive lockout, Shizuku / privileged shell, Telegram remote terminal, silent sentry camera / upload | Not imported. Existing Android lock, permissions and user-initiated capture pathways remain unchanged. |
| Airspace radar, satellite passes, traffic, sports, news and web | Not present; external network/location sources and quotas require individual validation. No undisclosed location collection. |
| Finance tracking, app usage monitoring, smart-home scenes | Not present; possible opt-in scoped integrations, no external credentials or device authority added. |
| Studio neural Edge TTS and arbitrary AI providers | Existing native offline TTS and free-only OpenRouter, with Gemma as the base. No unofficial voice endpoints, opaque upload/caches, or paid provider fallback. |
| Permissions/settings integrations | Existing settings sections. Added a toolbox permission summary and Android app-settings link. New local tools require no added permission. |
