# PrivateAgent to Friday / Jarvis 9.0

Upstream: [PrivateAgent pinned source](https://github.com/AbuZar-Ansarii/Jarvis/tree/c1f5fb51e1752db9e0465c05afcf2690986f742b), MIT. This is a native Android adaptation; no Dart modules, Marvel assets, or upstream automation engine were bundled. The current Jarvis and Friday designs stay unchanged.

| Feature family | Preview 1 disposition |
|---|---|
| Wake word and hands-free assistant | Existing opt-in local dual wake. No always-on mic enabled by default; Android handset behavior still needs validation. The automatic 7.5-second conversation continuation is not added. |
| Gestures | Existing explicit proximity hover/double wave, preview and media; orb screenshot still requires Android’s agreement. Binary proximity does not infer left/right. |
| Charging, RAM, storage, battery, thermal | Existing local Phone Status. No automatic charging animation or charger-power inference. |
| Polyglot voice, language and voice playback | Two explicit speaker turns with installed Gemma; optional target-language offline TTS if available. No background listening, cloud transmission, or history. On-phone ASR/TTS quality is not verified. |
| Documents and usage | Platform-selected UTF-8 files, bounded preview, create separate copy; no arbitrary storage scan/edit/delete. Manual approximate app time via Android Usage Access. |
| Finance, notes, checklist and personal data | Profile-scoped INR expense log and pasted inbox, existing journal/checklist/explicit memory. No banking, SMS, or mailbox access. |
| Markdown / chat | Native headings, emphasis, lists, quotes and code in full and mini chat. Untrusted links and HTML remain inert; no draft token streaming or full LaTeX/table rendering. |
| Screen, photo, and optical assistance | Existing consented screenshot, selected images, offline math/error/receipt prompts, annotation and guide pointer. Preview 2 adds visible, user-tapped Android Camera capture from either toolbox, photo review, and a local Gemma question. No chat attachment, background capture, upload, or live AR. |
| News/sports, ISS, aircraft, commute/web | Manual BBC feeds, ISS position via Where the ISS At, bounded 25-nautical-mile adsb.lol query at a point entered by the user, Maps and search handoff. No passive location permission. No in-app traffic estimates, ISS pass prediction, or live sports score cards. |
| Smart home | Explicit reviewed Home Assistant HTTPS requests for one light, off or 1–100% brightness. No long-lived credential stored or sent to AI. Arbitrary scenes, switches, relays and assistant automations are not connected. |
| Motion sentry / Code Black | Visible one-shot local accelerometer alert, no recording, upload, or location. Fake lockout and silent camera capture are not included. |
| Remote control, network and system automation | No remote terminal, privileged shell, automated network probing, or unrestricted cross-app automation. Existing scoped reviewed actions, Android native controls and consented screenshot/pointer are retained. |
| Brain dump, Hermes, macros, proactive actions | Existing local workflow planning/review, per-profile routines, memory and task outcomes; no background self-rewrite or unattended recording/replay. Added reviewed task splitting, profile-scoped queue and explicit Done/Open states. Automated multi-execution and proactive device actions are not added. |
| Upstream visual/HUD and voices | User excluded Iron Man UI. Keep both current designs. Existing offline voices; no unofficial Edge streaming or arbitrary paid AI providers imported. |

Public service validation from the development environment: BBC World, BBC Sport, ISS and adsb.lol endpoint probes responded. The initially considered OpenSky endpoint returned HTTP 503, so the preview uses adsb.lol (ODbL) instead. Apps and services may vary by handset and network. Home Assistant requires the user's instance and a light to verify on device; no real light request was sent during development.

### Preview 2: photo assistance

This is a native adaptation of the upstream optical-assistance idea, without copied upstream code or new dependencies. Open **Tools → Translation and images → Take a photo and ask** on the floating assistant, or **Dashboard → Toolbox → Take a photo and ask**. Tap **Open camera**, capture and confirm in Android, then review and explicitly request offline analysis. The app uses Android's [camera intent](https://developer.android.com/reference/android/provider/MediaStore#ACTION_IMAGE_CAPTURE) with a scoped cache URI. It deletes the cache output after decode or cancellation; stale outputs after an abrupt process stop are cleaned on a later camera launch. The Android camera UI and Gemini cloud are not part of the inference path. Device checks still needed: consent denial, camera unavailable, cancellation, EXIF orientation, process recreation, and a successful Gemma photo reply.
