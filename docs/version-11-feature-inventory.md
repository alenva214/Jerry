# Friday / Jarvis 11: reference feature inventory

This compares user-visible feature families, not each upstream tool or API.
References: [Eta README](https://github.com/Mangi-11/Eta#readme),
[Eta runtime](https://github.com/Mangi-11/Eta/blob/main/docs/AGENT_RUNTIME.md),
[Eta permission matrix](https://github.com/Mangi-11/Eta/blob/main/docs/ROOTLESS_SUPPORT.md),
[Andee README](https://github.com/kuafuai/andee#readme),
[Andee security notes](https://github.com/kuafuai/andee/blob/main/SECURITY.md),
[LobeHub README](https://github.com/lobehub/lobehub#readme),
[LobeHub Topics](https://lobehub.com/docs/usage/agent/topic) and
[LobeHub Agent Tasks](https://lobehub.com/docs/usage/agent/scheduled-task).
The [PrivateAgent 9.0 ledger](privateagent-9.0-ledger.md) remains a separate comparison.
No third-party code, artwork, model, preset or account connection was imported.
Initial 11 is an Android preview; passing CI does not prove behavior on a handset.

**Present** = available in the app, not necessarily identical to upstream;
**11** = new or expanded in this preview; **Partial** = a narrower implementation;
**Open** = useful and not implemented; **Excluded** = deliberately not part of the
rootless/local-first Android product or too much access for the use case.

## Everyday interaction

| Capability | Reference | Status in Friday / Jarvis |
|---|---|---|
| Floating assistant and mini chat | Eta, Andee | Present. Original amber Jarvis and white Friday; draggable, resizable mini chat and full-chat handoff. |
| Shared app and overlay design | Eta, Andee, LobeHub | 11. Common amber/blue design now also covers camera review and Android assistant setup, on top of chat, nav, Dashboard, Tools and activity. Additional small-tool layouts still need a handset readability review. |
| Separate assistant identities, voices and chats | Eta, Andee, LobeHub | Present: two local profiles; no multi-user account system. |
| Press/hold voice, typed chat and hands-free entry | Eta, Andee | Present with limits. Explicit recording and optional local wake; no always-on or lock-screen reliability claim. |
| Android assistant button/gesture | Eta | Present. Visible native role request and Settings fallback. Hardware trigger depends on the phone. |
| Native compact heads-up cards and notification status | Eta, Andee | Partial. Existing floating captions and visible active services; no manufacturer-specific live cards. |
| Read new replies aloud | Eta, Andee, LobeHub | 11. Per-profile toggle, default on for Jarvis and off for Friday; speech-only Markdown cleanup; installed offline Android voice. |
| Alternate voices and character styling | Eta, Andee | Partial. Local Android voice selection and distinct motion. No copied movie voice or upstream faces. |
| Image/screen attachment and context | Eta, Andee, LobeHub | Present for explicit inputs: share/pick/drop, consented screenshot, or visible camera capture. Gemma sees eligible content locally. |
| OCR/visual assistance and guided action | Eta, Andee | Partial. Image prompts, marker guidance, and an optional reviewed single tap; not an autonomous GUI agent or unrestricted screen reader. |
| Long-form structured output | Eta, LobeHub | Partial. Native headings, lists, emphasis, code and quotes. Open: native tables, equations, and final-only streaming. |

## Chat, tasks and agent runtime

| Capability | Reference | Status in Friday / Jarvis |
|---|---|---|
| Per-agent chats, search, rename, retry, deletion and export | Eta, LobeHub | Present. App and float share one thread per active session; text export uses Android's native picker. |
| Favorites/pins, archive and restore | LobeHub | 11. Profile-local pins remain; archive/restore organizes history without deleting the chat or hiding the active floating session. |
| Folders, branches, topic projects and change history | Eta, LobeHub | Open. Prefer optional local folders as a follow-up; no repository-linked desktop workspace. |
| Local scheduling, reminders and recurring tasks | Eta, LobeHub | Partial. Timers, local reminders and user-reviewed routines; no periodic autonomous tool execution. |
| Task queue, statuses and follow-up | Andee, LobeHub | Partial. Local task queue and user-owned Done/Open. Open: richer status labels and reviewed due dates. |
| Reviewed run activity and receipts | Eta, Andee, LobeHub | 11. Explicit workflows have profile-local outcome history and an optional user-selected metadata export. |
| Retry/continue after interruption | Eta, Andee | Partial. Review skipped steps only; no replay of completed or uncertain actions. |
| Stop/handoff during work | Eta, Andee | Partial. Existing interaction and wake stop controls; current short workflow batches end on failure, with no fake Stop button. Open for future cancellable long jobs. |
| Model plan/act/verify and final-response boundary | Eta, LobeHub | Partial. Gemma supervises, LangGraph4j executes small approved steps, and Gemma emits the clean final response. Not an unrestricted multi-tool runtime. |
| Multiple providers and alternate model routing | Eta, Andee, LobeHub | Partial by choice. Offline Gemma plus optional free-only OpenRouter for eligible text. No paid fallback, subscription login, or other provider. |
| Provenance and tool visibility | Eta, LobeHub | Partial. Chat shows clean output; Dashboard exposes a profile's last successful text route separately. Workflow receipts show outcomes rather than raw prompts. |
| Role/prompt customization and companion memory | Eta, Andee, LobeHub | Partial. Two profile prompts, local journals/checklists, and explicit memory. Open: richer user-owned edit/export controls or local role presets. |
| Knowledge base and document retrieval | LobeHub | Partial. User-picked text and image inputs; no background indexing of the phone or hosted vector database. |
| Streaming steering, run checkpoints and concurrent agents | Eta, Andee, LobeHub | Open for bounded text-only work. Don't imply resumable device actions or multi-agent background control. |
| Internet research and browser work | Eta, Andee, LobeHub | Partial. Public, user-triggered lookups and external browser handoff. No extension that reads unrelated tabs. |

## Android controls and intentionally unported features

| Capability | Reference | Status in Friday / Jarvis |
|---|---|---|
| Open apps and permission panels, media, timers, flashlight | Eta, Andee | Present with documented Android APIs; some actions are launch requests, not proof an app completed the task. |
| Root-only radio/system switch changes and app freezing | Eta | Excluded. Supported settings panels and scoped native APIs instead. |
| Contacts and dialing | Eta, Andee | Partial. Review contact/number and hand off to Android dialer. User starts the call. No call logs or hidden calls. |
| Calendar and local file handoff | Eta, LobeHub | Partial. Native file picking and saving; open: reviewed calendar event creation, not bulk calendar ingestion. |
| Clipboard and notification summaries | Eta, Andee | Partial. Explicit paste/review only. No passive clipboard, inbox, SMS or notification scraping. |
| Health, banking, OEM personal stores and verification codes | Eta, Andee | Excluded. Not required for the selected product and requires sensitive access beyond its intended boundaries. |
| Background virtual displays, hidden screen capture and OS hooks | Eta | Excluded. Visible, consent-based screenshot and camera tools replace those paths. |
| Arbitrary cross-app input or unattended replay | Eta, Andee | Excluded. Keep the reviewed one-tap and guide boundaries; never silently submit forms, communications or payments. |
| Privileged shells, local terminals, Linux runners, device debugging and cross-device relays | Eta, Andee | Excluded from the Android product. No hidden ports, rooting, exploit tooling or remote execute endpoint. |
| Credential-vault autofill, app logins and payment automation | Andee, Eta | Excluded. User-owned Android login and payment handoffs instead. |
| Work helpers across desktop, mobile and external messaging | Andee, LobeHub | Excluded as bundled integrations. The existing manual Dot link is a handoff, not an API or remote agent. |
| Marketplace, MCP, skill imports and plugins | Eta, LobeHub | Open only as an explicitly reviewed, narrow extension design; no installed arbitrary tool registry or import of remote instructions. |
| Team workspaces, collaboration, cloud sync and server deployments | LobeHub | Excluded from this local personal app preview. |
| Local image generation and hardware robot control | Eta, Andee | Excluded from this release. Existing image analysis is not image generation; no physical robot/device control. |

Licenses for independent review: [Eta GPL-3.0](https://github.com/Mangi-11/Eta/blob/main/LICENSE),
[Andee modified terms](https://github.com/kuafuai/andee/blob/main/LICENSE),
[LobeHub Community License](https://github.com/lobehub/lobehub/blob/main/LICENSE).
Broader parity remains open. A handset pass should verify pins/archives, the two
profile preferences, timeline export and cancel, legacy chat access, Android
assistant role flow, and offline speech in both chat surfaces.
