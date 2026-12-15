# Friday / Jarvis 10 preview

Native implementation, building on the verified 9.1 Eta-inspired preview.
Both avatars and the free, local-first defaults are unchanged. No code,
assets, or services were imported from either reference.

| Reference | Native adaptation in Preview 1 | Next work or boundary |
|---|---|---|
| [Andee README](https://github.com/kuafuai/andee#readme) | Task activity from either Toolbox. Shows the latest 30 reviewed workflow receipts per profile, with timestamps and step types/outcomes but no arguments, prompts, captured data or model output. Users can clear each profile's history. | Consider an honest Stop button once long-running tasks have a cancellable execution path. No hidden monitoring or autonomous replay, credential vault or unrestricted control. |
| [LobeHub Topics](https://lobehub.com/docs/usage/agent/topic) | Pin or unpin a chat from Chat options or by holding a chat history row. Pinned and recent chats stay in the profile that owns them, alongside existing search. | Consider archive and folders after validating pinned/history usage. No account, cloud sync, web runtime or imported assets. |
| Shared Android theme | Matching palette in Home, Dashboard, navigation, full chat, Toolbox, Task Activity and floating mini chat. Amber identifies Jarvis; cool blue identifies Friday. Both have high-contrast text and controls. | Audit smaller tool screens and large text on a real device. |

Licensing: [Andee's modified terms](https://github.com/kuafuai/andee/blob/main/LICENSE)
and the [LobeHub Community License](https://github.com/lobehub/lobehub/blob/main/LICENSE)
are not permission for unrestricted embedding. These features independently
implement ideas, without bringing either repo into the APK.

Handset checklist: open and pin one chat in each profile, relaunch, delete a pinned
chat, verify the other profile is unaffected, and confirm large-text history is
readable. Run a reviewed workflow and find it from both Task activity entry points.
Clear one profile and confirm the other still has its receipts. Check Jarvis
read-aloud for bold/italic content and screen navigation on the installed voice.
