# Friday · offline Android desk-robot companion

## Friday / Jarvis 9.0 Preview 1

Both current appearances are unchanged. New tools are available from the orb **Tools** menu and **Dashboard → Toolbox**:
- Turn-by-turn voice translation with installed Gemma. Tap a speaker to record; no audio or transcript is saved or sent. Playback requires an installed offline voice in the target language.
- Text-document preview and Save Copy As through Android’s picker; manual app-time overview with Android Usage Access.
- Reviewed task queue, local INR expense log, and pasted-text inbox, scoped to the current assistant profile.
- BBC news and sports headlines, ISS position, a manually entered aircraft search point (adsb.lol), and Maps/web handoffs. Each lookup is manual, requires network access, and can fail if its source is unavailable.
- Home Assistant light brightness and off requests after exact-recipient review. An HTTPS Home Assistant endpoint and user-provided access token are required; no token is saved or available to the model.
- Visible, local motion watch, with no camera or remote messages. Native Markdown formatting in both chat surfaces; raw copied text is unchanged.

This preview is not a complete upstream clone. See the [9.0 feature ledger](docs/privateagent-9.0-ledger.md) for safety substitutions, remaining gaps, and verification.


## Friday 8.3.6: Air gestures and a grouped toolbox

Open **Tools → Air gestures** from the orb or **Dashboard → Toolbox** in the app. Test the proximity sensor without taking action, or arm a hover for play/pause or a double wave for next track. The orb also offers a double wave that opens Android’s screenshot consent screen. Each mode runs once, expires after 45 seconds, and stops on exit or lock. Phones without a usable sensor show an explanation.

The in-app toolbox groups chat, routines, images, diagnostics, local translation, text export through Android Save As, and permission status. The orb has matching tool groups; it opens the full toolbox for files and permissions. Friday's white robot and the current Jarvis appearance are unchanged.


## Friday 8.3.5: Offline tools from the PrivateAgent feature audit

From the floating Tools menu, open **Phone status**, **Translate on this phone**, or **Solve or read current image** after choosing an image. Phone status does not need a model. Translation and image presets use installed Gemma locally. See the [upstream feature audit](docs/privateagent-port-audit.md) for what is already covered, deferred, or deliberately not imported.


## Friday 8.3.2: Call review from the floating companion

Open **Tools → Call a contact or number**, enter a saved name or an ordinary phone number, then choose **Review recipient**. Friday hands off to the existing call review; entering a value never starts a call. The new entry point uses no additional permissions or cloud services.


## Friday 8.3.1: Copy a routine from the floating companion

In **Tools → Teach or run a routine → Review routine**, choose **Copy as new routine**. Friday copies the checklist, timer duration, volume, and final screen into an unsaved form. Give it a new name, adjust what you need, then save and review. The original remains unchanged and nothing runs until you confirm.


## Friday 8.3.0: Gemma plans and supervises free cloud consultation

On-device Gemma decides whether to answer directly, work through a local draft, or consult OpenRouter for harder eligible chat turns when enabled. The draft returns to Gemma for the final answer. Planned requests show Answered, Needs follow-up, or Completion not verified; these are chat outcomes, not proof of external execution. Only current eligible text goes to OpenRouter. A failed consultation falls back to a local draft and final answer. Explicit **Ask OpenRouter:** still requests a direct cloud reply. Gemma receives a capability summary for each turn; reviewed phone actions are a separate path and cannot be run by OpenRouter.

Implements the [LangGraph supervisor pattern](https://github.com/langchain-ai/langgraph-supervisor-py) with the Android app’s existing [LangGraph4j](https://github.com/langgraph4j/langgraph4j) runtime. This is a bounded Android implementation, not the Python package: at most one advisory stage with the existing free-model fallback policy, no external tools or browsing, no recursive re-delegation.

## Friday 8.2.4: Manage saved routines in the floating companion

Open **Tools → Teach or run a routine → Review routine** to preview, edit, or remove it without opening Dashboard. Removal requires a separate confirmation, disables the pinned shortcut, and leaves running timers alone.

## Friday 8.2.3: Automatic Free routing and live model catalog

Turn on **Automatically use OpenRouter for eligible hard requests** once in Dashboard to remove the per-message cloud prompt. Use **Ask OpenRouter: …** for an explicit one-off request. Requests with a screenshot, a sensitive-text flag, or phone actions do not auto-route to cloud; approved workflow execution is unchanged. The app sends only eligible current text.

The app reads OpenRouter's live public catalog and considers all eligible free text-in/text-out variants with verified zero prompt and completion prices. The local router ranks candidates for reasoning, writing, or general questions, then tries up to three free routes on availability errors and labels the model that replies. The actual catalog changes. Zero prompt, completion and per-request price limits apply to every attempt. No paid fallback, no automatic retry on authentication or budget errors, and no audio/image upload.

## Friday 8.2.2: Free-only cloud option

Local Gemma stays the default. The only cloud option is [OpenRouter Free](https://openrouter.ai/docs/guides/routing/routers/free-router), with zero price limits on prompt, completion and request and no paid fallback. In **Dashboard → OpenRouter Free**, save your own key and use **Test OpenRouter connection**. Use **Ask OpenRouter: …** to request a cloud reply or turn on suggestions for longer, complex requests. Approve the exact text before sending; audio, screenshots and history stay on device. Groq and Gemini cloud are no longer available in this build. Older stored keys can be removed from the current profile in Dashboard.

## Friday 8.2.1: Personal Groq keys and GPT-OSS (historical)

**Dashboard → Cloud models** now has distinct Gemini and [Groq](https://console.groq.com/docs/models) key and connection-test controls. Choose **Groq · GPT-OSS 120B** (or **Groq · Llama 3.1 8B**) as the preferred cloud route, or ask **“Ask Groq: …”**. The approval names the exact cloud model and shows what text it will receive. No key is included in the app, no provider fallback sends a request to a second service, and local voice transcription stays local.

## Friday 8.2.0: Local-first message routing and personal Gemini keys (historical)

- In either profile's **Dashboard → Cloud models**, save a fresh personal Gemini key, choose a cloud model and tap **Test Gemini connection**. The test sends only “Reply exactly OK”. Keys are encrypted with Android Keystore, kept out of Android backups and not included in source or APKs. Personal BYOK only; shared production credentials belong on a server.
- Normal typed requests and locally transcribed speech use the same LangGraph4j route. Regular questions stay on-device; a supported multi-action request opens a review; an explicit **Ask Gemini: ...** or an eligible difficult question can offer cloud review. Keep Local, cancel, or approve the **exact current text** before any upload. No attachments, audio, history, tool calls or silent fallback are sent. Suggested cloud routing starts off.
- The Gemini selections are Flash-Lite and Flash. Google access, quotas and billing depend on the selected model and account. [GitHub Models is retired](https://docs.github.com/en/github-models), so no GitHub token or dead provider is bundled.

## Friday 8.1.3: LangGraph4j workflow engine

[LangGraph4j](https://github.com/langgraph4j/langgraph4j/tree/c09646571cbe48e611d2d9b71fddcb0ae26b87b1) now runs approved multi-step workflows inside either floating assistant. Gemma proposes a draft through LiteRT-LM; the app validates and displays the ordered steps. After you tap **Run reviewed workflow**, LangGraph4j checks that the session is still active before each action, advances through successful steps, and skips the rest after a failure. The report distinguishes a Settings handoff from changing a setting. No cloud workflow server, arbitrary shell or screen control, automatic retry, or unattended execution is added.

## Friday 8.1.2: Character instructions and agent guidance

Every fresh Gemma chat starts with instructions for the selected profile. Jarvis stays precise and understated; Friday is warmer and more playful. Both identify the goal, ask when a detail matters, and distinguish a plan from what actually ran. Workflow drafting uses a separate bounded prompt. Transcription and pointer detection retain their narrow machine prompts. Read the prompts in [CompanionPrompts.java](app/src/main/java/com/jerry/pet/CompanionPrompts.java).

## Friday 8.1.1: Open-source local workflow drafting

Workflow drafting now uses [LiteRT-LM manual tool calling](https://developers.google.com/edge/litert-lm/android#manual-tool-calling). Gemma proposes a typed list of steps offline. Friday validates and shows the editable draft; only your **Run reviewed workflow** tap can dispatch approved steps. No new Android permissions, model download, or cloud account.

## Friday 8.1.0: Separate assistant profiles

- Select **Friday robot** or **Jarvis orb** at the top of Dashboard. Each keeps its own full and floating chats, original media, appearance settings, voice engine and voice, routines, reminders, checklist and explicit saved memory. Existing app data stays with Friday; Jarvis starts fresh. Gemma model files and Android app permissions are still shared, avoiding a second model download.
- Wake phrases open the matching profile. Jarvis rises from the bottom into the middle and fades in place. Friday pauses shyly and walks along a horizontal line when arriving or leaving; you can still drag it freely. In **Jarvis Dashboard → Appearance**, set **Speech movement** from 0 to 100; Reduce Motion still takes priority.
- From either floating assistant, choose **≡ → Plan a workflow**. Use local Gemma to draft a plan or enter exact steps yourself. Edit and review each step before running it. Supports checklist, local timer, media volume and approved Settings panels; stops after a failed step and reports completed and skipped steps. See [workflow notes](docs/bounded-workflows.md). The on-device model never executes a draft.

## Friday 8.0.9: Two wake phrases, two looks

In **Dashboard → Wake Word**, choose **Test both wake phrases for 5 minutes** first. This ends after one match; dismiss the assistant and re-arm to test the other phrase. Once you are happy with both, **Start background listening for both** arms both detectors with one local microphone stream. **“Hey Jarvis”** opens the amber orb; **“Hey Friday”** opens the white robot. Voice wake overrides the look only for that appearance. The **Appearance** setting still controls the Home preview and manual summoning.

The notification provides Stop. Listening pauses while the assistant is open; it resumes after dismissal or auto-sleep. Android may require unlocking within 30 seconds of a match or a notification tap if the automatic overlay is blocked. The service never bypasses lock or starts again by itself after reboot or force-stop. Both engines run offline, but background use can affect battery; Friday detection remains experimental.

## Friday 8.0.8: Choose Friday or Jarvis

In **Dashboard → Appearance**, select **Friday robot** for the white walking companion or **Jarvis orb** for the original amber core and its single tilted orbit. The Home preview, expression gallery, and floating assistant follow the choice. A switch keeps the same chat and tools, package name, launcher icon, voice setting, and wake setup. Friday walks in and out; Jarvis lights up and fades in place.

While Jarvis speaks, playback loudness makes the core swell and the ring's highlight surge; measured pitch gently tilts the ring. The orb settles between phrases, and Reduce Motion disables this geometry. Speech engines without audio callbacks get a subtler timing fallback.

## Friday 8.0.7: Hey Friday

**“Hey Friday” is available as an experimental on-device wake phrase.** Open **Dashboard → Wake Word → Test “Hey Friday” for 5 minutes**, grant mic and notification permission if asked, then tap again and wait for the listening notification. If it works for you, **Start background “Hey Friday”** keeps it listening until stopped. It uses the microphone and battery, never saves or uploads wake audio, and pauses while the robot is open. It can ask you to unlock after a match, cannot bypass the lock, and does not restart itself after a reboot or force-stop. No Gemma or model download is needed on the phone. The legacy “Hey Jarvis” option, gesture and **Wake Friday** tile remain available.

The Friday detector uses [Vosk Android 0.3.47](https://central.sonatype.com/artifact/com.alphacephei/vosk-android/0.3.47) and its pinned [small English model](https://alphacephei.com/vosk/models) (Apache 2.0), with a constrained local wake grammar. The bundled model is about 41 MB and expands to about 71 MB of private storage on first use. This is software wake, not Google's hardware-assisted wake; verify real-device detection, battery and screen-off behavior before depending on it.


## Friday 8.0.6

- Floating Friday → **≡** shows whether an image is attached to the current chat. Use **Remove current image** before asking an unrelated question. This clears temporary image context, not anything already saved to Pictures or chat history.

## Friday 8.0.5

The Android app is now **Friday**. The pearl-white robot, icon, expressions, screenshot editor, chats, and app package are unchanged. The manual tile is now **Wake Friday**. Older notes below use the name EMO for their original versions; look for Friday in the current app.

## EMO 8.0.4

- While looking at another app, tap floating EMO → **≡ → Capture & mark screen**, or say **“Take a screenshot.”** Approve Android’s one-shot screen-sharing prompt; EMO hides its overlay until capture ends. The editor opens inside the floating chat, not the main app.
- Use **Pen**, **Highlight**, **Undo**, or **Clear**. **Use in floating chat** adds only the marked image as temporary context. **Save a copy** on Android 10+ explicitly exports a PNG to **Pictures / EMO**. No Gemma model is needed to capture, draw, or save; Gemma is required to ask image questions. Drawing on the image is not permanent privacy redaction.
- For an Android screenshot already taken, use its **Share → EMO → Preview image → Mark in floating EMO** while the robot is active. EMO does not replace the system screenshot thumbnail or editor.
- Stroke smoothing is adapted from [AOSP ApiDemos FingerPaint](https://android.googlesource.com/platform/development/+/76f63551d36b1de63c63f357e5f0646ed8c306bb/samples/ApiDemos/src/com/example/android/apis/graphics/FingerPaint.java) (Apache-2.0). No new library, permission, or cloud transfer is needed.

## EMO 8.0.3

- Tap floating EMO → **≡ → Choose screenshot or photo** → **Preview image → Read QR code**. Shows one code as plain text and offers explicit **Copy QR text**. No camera, Gemma, or network required. EMO never follows a QR link or adds the result to chat automatically.
- Uses [ZXing Core 3.5.4](https://github.com/zxing/zxing/tree/f651b0a0375676e47144f73397dddff8868b0e4c) (Apache-2.0); its license and notices are included in the app assets.

## EMO 8.0.2 preview

- EMO retains the pearl-white shell and cyan face, with shaded articulated arms, expressive hand poses, a playful tongue, and more visible depth on the visor and feet. It still uses native 2D drawing with perspective-like shading, not a full 3D model.
- Try **“Guide me to set a timer for four minutes.”** EMO reviews a four-minute phone Clock request directly, without guessing the home screen or pressing buttons. If Clock shows a draft, tap **Start**. EMO does not report a running countdown it cannot verify. Other visual guide requests still use the existing screen-consent path.
- The installed offline Android voice remains the default. No LivingAI audio or new voice model is bundled.

## EMO 8.0.1: two-dimensional walking

EMO enters and leaves along diagonal, curved paths. Say or type **Explore the screen** to see it walk to another part of the display, or **Move here** to show it an exact spot. Only EMO’s own overlay moves; it doesn’t tap or read apps. Reduced Motion still skips travel animations.

### Choose a screenshot from floating EMO

Tap EMO → **≡ → Choose screenshot or photo** to select one existing image without opening the main dashboard. Android grants access only to the image you select. Preview it and choose **Describe in floating chat**; if that session ended, the alternative is a manual chat. While the picker is open, EMO can hold the originating session for up to two minutes. Gemma runs the description locally. This adds no gallery permission or new dependencies.

The native picker and document fallback follow [Google ModernStorage’s Apache-2.0 photo picker](https://github.com/google/modernstorage/blob/74ffdae8638bf36930dcda3ad650da8a8c868522/photopicker/src/main/java/com/google/modernstorage/photopicker/PhotoPicker.kt). EMO implements the single-image flow directly with platform intents and its own review code; it does not bundle ModernStorage.

## EMO 8.0

EMO uses an original pearly shell, headphone arch, expressive cyan visor, articulated feet, a peek-and-walk entrance, a look-back exit, and a lighter Android TTS voice. The Android package, model settings, existing chats and shortcuts retain their identifiers. The hardware photo informed the appearance; the art and icon are drawn from scratch. The optional software wake detector is still explicitly labeled **legacy “Hey Jarvis”** until a distinct **“Hey EMO”** detector passes testing.


## Jarvis 7.2.2: orb ignition and shutdown

The floating orb materializes in place with a brief amber ignition, then folds back into its core when it sleeps. It keeps the single orbit and steady touch target. Speaking expands the drawing by up to 10% and still follows voice energy and pitch. Reduced Motion skips the geometric effects.

## Jarvis 7.2.1: routine workshop and timer fix

Choose a duration and **Phone Clock** in a routine to request a countdown in your built-in Clock. Confirm in Clock if your phone asks. Choosing another screen or no screen instead uses a Jarvis timer (say **List my timers**). **Phone Clock** with no duration just opens Clock.

The orb workshop includes **Study sprint** and **Quiet work** starter templates, optional media volume, clearer previews, and a report for each action attempted. Templates are editable drafts, never auto-run. The workflow review pattern was inspired by [Cue](https://github.com/Rujul-Rumale/Cue); Jarvis does not import its code or permissions.

## Jarvis 7.2: floating tools, opt-in wake, and assistant settings

- Tap the floating orb, then **≡ → Teach or run a routine**. Choose a checklist, timer, or supported screen visually, save, and review the exact steps. Existing routines stay available; voiced and typed `Run routine <name>` open the same in-orb review. The full Dashboard still supports pinning and deleting routines.
- From **≡ → Capture & describe screen**, or by saying **Take a screenshot**, use Android’s native screen-consent prompt and add Jarvis’s description to the current chat. The capture does not require opening the Jarvis Dashboard; it still needs the installed Gemma model.

- **Dashboard → Hey Jarvis → Start background Hey Jarvis** is separate from the five-minute test. It uses the existing on-device detector, keeps a visible Android notification with **Stop listening**, and never stores or transmits wake audio. It pauses while the orb is open, then re-arms when the orb closes. If the wake word is heard while locked, unlock within 30 seconds to show the orb; it does not unlock Android. Software wake uses more battery than Google’s hardware-assisted wake on supported devices. Android may stop or mute the service, and it does not start itself after reboot or force-stop. Keeping Google as the default assistant is supported.

- **Dashboard → Summon without a listening mic → Open digital assistant settings** opens Android’s own assistant settings, falling back to Default apps or the main Settings screen when necessary. Select **Jarvis** to use your phone’s assistant button or gesture. This never auto-selects an assistant and is independent of background voice wake.

## Jarvis 7.1: native Android entry points

- **Share → Review text in Jarvis:** preview explicitly shared plain text, summarize it offline, draft a checklist, or review an address or event title before opening Maps or Calendar. A shared link is text only; Jarvis does not fetch it or execute instructions from shared content.
- **Pin a routine:** Dashboard → Jarvis workshop → Teach or run a routine → **Pin to home screen**. The launcher may ask for confirmation. A pinned shortcut opens the review, never runs the routine automatically.
- **Use the phone’s Clock:** say or type **“Phone alarm at 7:30 am”**, **“Phone timer for five minutes”**, or **“Show phone alarms.”** Review the time before handing it to your built-in Clock app. Jarvis’s existing local timers are still available.

## Jarvis 7.0: one amber orbit

The Home core and transparent floating orb use one continuous ring. It tilts through changing angles, with the close part drawn in front of the wireframe and the far part drawn behind it. The core stays centered, the speech pulse and reduced-motion setting still work, and the launcher icon stays the same.

## Jarvis 6.9: offline workshop and reviewed phone calls

- **Circle & Ask:** select a photo or your current one-shot capture from Dashboard, draw an oval or rectangle, and ask about just that part. Only the selected crop goes to on-device Gemma.
- **Teach a routine:** name a shortcut in Dashboard; choose reviewed actions such as a timer, checklist, or a specific settings panel. Say **“Run routine Study mode”** to review and run that routine. Jarvis never invents extra actions.
- **Memory you control:** say **“Remember that [fact]”**, say **“Show memory”** or open **Dashboard → Manage saved memory** to edit or forget facts. Memory is separate from chat and not automatically learned from your messages.
- **Session replay:** open a chat and tap its media button. New original recordings and images are linked to the reply they produced when one exists. Older media can still be played or viewed, but does not have a reply link.
- **Save chat as text:** choose this from a chat’s menu and pick the destination in Android. It does not include media files. The destination can be local or cloud, depending on what you choose.
- **Phone calls:** say or type **“Call [name or number]”**, confirm the full number in Jarvis, then tap **Call now**. Android asks for optional phone permission and never calls merely because you grant it. On older devices or where direct calling is unavailable, use the dialer.

## Jarvis 6.8: show me where to tap

Wake the floating orb on the screen you are using. Say or type **“Guide me to Wi-Fi”** (or name the control you’re looking for). Approve Android’s one-time screen sharing prompt, then leave that page open. Gemma looks at **one frame**, and Jarvis draws a short-lived amber pointer on a visible match. Tap the real control yourself. Ask again for the next screen. If Gemma cannot locate a clear match, Jarvis won’t show a pointer.

The pointer does not receive or inject touches, and guide captures are not saved as originals. The pointer expires in eight seconds and is removed on rotation or locking; an outside tap can dismiss it sooner. Guidance is not continuous screen monitoring. Android may prevent capturing a secure screen. Keep the page still while Jarvis works.

## Jarvis 6.7: summon without Jarvis listening

- Keep Google as your default assistant. In **Dashboard → Summon without a listening mic**, enable **Show the orb when I open Jarvis**. Say **“Hey Google, open Jarvis”** where your phone allows Google to open apps. Jarvis only shows the orb; it does not record until you press it or explicitly start the wake trial. The phone may require unlocking.
- Long-press the launcher icon for **Wake Jarvis** or **Open Dashboard**. The Quick Settings tile still works.
- On supported Android 10+ devices, **Use Android’s assistant shortcut** offers the system chooser. If you approve replacing Google with Jarvis, your device’s supported assistant gesture/button can open the orb without listening. This does not grant third-party enrollment of a custom hardware wake phrase.
- The direct **“Hey Jarvis”** phrase continues to use the existing opt-in five-minute test. On consumer Android, ordinary apps cannot enroll their own keyphrase into the manufacturer’s system hotword path; see [Android Sound Trigger](https://source.android.com/docs/core/audio/sound-trigger) and [assistant role qualification](https://developer.android.com/reference/androidx/core/role/RoleManagerCompat#ROLE_ASSISTANT()).

## Jarvis 6.6: optional original chat media

Enable **Dashboard → Chat storage → Save original media with chats** to keep future voice recordings and screenshots. In **Chat**, open the conversation and tap the saved media icon in the header to replay or view originals. When disabled (the default), the chat saves just its text. Wake-word audio is never saved. No originals are uploaded or included in Android backups; deleting a chat removes its stored media.

Captured voice is the original mono PCM from Android in a WAV file. Consented screenshots are saved as lossless PNG at the original dimensions exposed by Android, within the safe capture limits; protected or unavailable images are not saved. Picked/shared images are copied unchanged when the app can still read the granted URI. Saved images are capped at 32 MB each and originals together at 512 MB; old files are not automatically deleted.

## Jarvis 6.5: opt-in “Hey Jarvis” pilot

Open **Dashboard → Wake Word → Test Hey Jarvis for 5 minutes** and grant microphone access if prompted. The pilot listens locally with a visible foreground notification and **Stop**, never rearms itself, and ends on timeout or the first match. A match summons the orb only: press or double-tap the core to record a real command. No raw audio is saved or uploaded. The Quick Settings tile still works without the wake microphone.

The [LiveKit v2.1.4 model](https://github.com/livekit/livekit-wakeword/tree/v2.1.4) led our bench tests. At its .5 threshold, it caught 25 of 28 clean public synthetic clips and 16 of 30 mixed clean, quiet and noisy stress clips, with 2 false wakes on 95 other clips. Requiring two consecutive frames cut that to 1 false wake and 15 of 30 stress hits. These are synthetic desktop tests, not handset, real-room, battery, or locked-screen figures; the pilot is not a replacement for Android’s built-in assistant wake word.

## Jarvis 6.4: amber cockpit

- **Home** shows the large animated energy core and the wake button. **Chat** holds the full conversation and searchable history. **Dashboard** groups the model, offline voice, screenshot handoff, Quick Settings, auto-sleep, and appearance.
- The single-tap mini chat starts at about 70% of a typical phone width and is capped at 276 dp. Its dark panel is translucent. Drag the header to move it, use the lower grip to resize it, or tap ↗ to open the same thread full-screen.

## Jarvis 6.3: dedicated Chats, auto-sleep, and screenshots

- Tap **Chat** in the top bar for full-screen chat, then **☰** for searchable history. Use **Home** for setup, and the mini chat’s ↗ button to open its active conversation directly.
- **Dashboard → Auto-sleep**: set any idle timeout from 5–60 seconds. The default is 60. Recording, screenshot capture, and active replies keep Jarvis awake; typing or interacting resets the countdown.
- Take a screenshot normally, then choose **Share → Jarvis**. Review the image before sending it to the current floating chat. If Jarvis is asleep or the session changed, you can open a manual chat to ask about the image instead.
- For drag-and-drop, open **Dashboard → Screenshots**. Put Jarvis next to a gallery or files app in split screen and drag one image onto the drop area. The source app must support Android image drag-and-drop; direct dragging from the system screenshot thumbnail is not guaranteed. See the [official Android drag-and-drop sample](https://github.com/android-samples/android-drag-drop).
- No new camera, filesystem, or gallery permissions are needed to receive a shared image. Jarvis reads only the image explicitly shared and does not save the original in chat history.
- During spoken replies, the whole orb swells by up to 7% with the synthesized audio envelope and estimated pitch, then returns to normal size. It does not move the tap target. Reduced motion disables this swell.

## Jarvis 6.2: one conversation per appearance

- Speak to Jarvis, type in mini chat, open the same chat full-screen with ↗, or ask about a captured screenshot. The text of each turn goes into the same thread until Jarvis sleeps. The next appearance starts a fresh thread. Open the **Chat** tab from the launcher to find previous conversations or start a separate manual chat.
- Full chat has a dark theme, a rounded composer, photo attachments, search in the left sidebar, and message actions on long press. Manual chat does not start device actions. Text is saved by default; keeping original media is optional in Dashboard.
- The same **Gemma 4 E2B** download handles voice transcripts, typed inputs, screenshot understanding, and text generation. No separate ASR or legacy general-purpose model ships. Offline Android TTS is still separate for speaking replies.

## Offline spoken replies

Jarvis can choose an installed Android speech engine without changing the system default. For a free British male voice, use **Set up the British male voice** to reach the [official sherpa-onnx Android voice engine](https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html) for Piper Northern English Male. After installing its separate engine APK, return to Jarvis and tap **Set up the British male voice** again to select Next-gen Kaldi. Jarvis only chooses installed, non-network Android voices, and keeps the system offline engine as the default fallback. This is a licensed generic voice, not the film actor.

## The animated Jarvis core

- The launcher name is **Jarvis**. The animated orange core has separate visual states for listening, working, speaking, greeting, success, attention, concern, amusement, focus, movement, standby and rest. Quick Settings has a matching monochrome icon.
- Every appearance of the floating assistant opens its own saved thread. Spoken transcripts, typed messages from its mini chat and replies are written to local chat history. It closes when the assistant goes away; dismissing the assistant does not delete the thread.
- Open the launcher app and tap **Chat** to start a full typed conversation or reopen a floating session. The full-screen chat supports history, new chats, rename/delete, copying or sharing a message, image attachments for Gemma, and requesting an alternate answer. This is offline local chat, not a connection to ChatGPT's saved chats, web tools, or account history.
- Chat history keeps text only. Without original-media saving enabled, voice recordings and screenshot/image contents are not written into the archive; answers may still contain text read from an image. To remove a chat, delete it from the in-app history.
- The default offline voice uses a lower pitch. **Preview and choose an offline voice** lets you choose among the voices installed by Android. Voice inventory depends on the phone; Jarvis doesn't use a paid voice API or clone a performer.

## Mini chat and Android actions (v5.9)

- **Type:** tap Jerry once, then type in the floating mini chat. Drag its title to move it or its bottom handle to resize it. Close with ×. Messages go into the current floating chat, and typed replies are shown silently.
- **Dial:** type or say **“Call [contact name]”** or **“Call [ordinary number]”**. Pick one contact through Android without granting the whole address book, or explicitly allow exact-name lookup. Jerry opens the dialer but never places the call; tap Call there if the result is right.
- **Tap an exact point (optional, Android 11+):** in **Exact-point tap setup**, deliberately select one app and enable Jerry’s Android Accessibility service. Open that app; type or say **“Tap at 300 500”** using screen pixels. Review the target marker for that one tap and approve it. No screenshot or model reply can drive the tap. Android requires a broad Accessibility grant for this capability; Jerry uses only window metadata and bounds, not accessibility text or nodes. No automatic multi-step tapping, typing into other apps, or operating system screens.

## Gestures and Android controls (v5.8)

- **Hold** Jerry and speak after the recording cloud appears. **Release** to process. **Double-tap** to lock recording, then **tap once** to stop. Recordings are capped at 28 seconds, and the microphone is released before decoding.
- **Tap once, then hold the second tap for two seconds** to request a screenshot. With Gemma imported, approve Android’s picker and Jerry describes the single captured frame. Ask follow-up questions normally. **Triple-tap** to clear the screenshot; choosing or capturing a new one replaces it. Images stay in memory and aren’t included in Dot handoff. Apps with protected content may show a blank screen.
- **Drag** to reposition Jerry. To make him animate to a chosen pixel instead, say **“Move here”** and tap the destination.
- **Device controls:** “Set media volume to 40 percent,” “Mute media,” or “Flashlight on.” Flashlight needs Android camera permission; Jerry never opens a camera preview. “Open Wi-Fi settings,” “Open Bluetooth settings,” “Open display settings,” and other settings commands open Android’s controls so you can make the change. No blanket Accessibility access or automatic taps in other apps.

## Gemma 4 E2B (v5.7)

Use Jerry’s **Gemma 4 E2B** card to [download the official 2.59 GB model](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/0cf3bf1bda4b23e529296ca85ea8ba97807e027c/gemma-4-E2B-it.litertlm?download=true) in your browser, then **Import Gemma (.litertlm)** and pick that file. Allow about 5.5 GB free before downloading to hold both the download and the verified app-private copy. After a successful import you can delete the original from Downloads. Jerry doesn’t need an API key, account, or internet connection for inference.

- **Voice:** hold Jarvis and say a command after the recording indicator appears. Gemma transcribes locally after the mic releases. Existing rules handle timers, notes, and app launching, and Gemma answers general questions. Transcription can mishear names or commands; type them if needed.
- **Screenshots:** choose a screenshot or image in Jerry, then hold Jerry and say “Describe this screenshot” or “Explain this screenshot: what does the error say?” The selected image stays in memory until triple-tap, replacement, or the floating session ends. Jerry never watches the screen.
- **Speech output:** Android offline text-to-speech still reads Gemma’s text response.
- **Compatibility:** first inference is slower and performance depends on device RAM and chipset. Without Gemma installed, the tile, mini chat, and built-in typed Android actions still work.


The Quick Settings tile summons Jarvis without turning on the microphone. The wake-word microphone stays off unless you start the timed test. No account or paid API is required.

## First run

1. Install the debug APK from [GitHub Actions](https://github.com/alenva214/Jerry/actions). This build supports 64-bit Android devices.
2. In Jerry, tap **Wake Jarvis now** to set up floating display and notification permissions. Return to Jerry after granting overlay permission and tap again.
3. Tap **Add Wake Jarvis tile** or add it through Android’s Quick Settings **Edit** panel. The tile shows Jerry from another app without opening a mic session. One tap makes him react without listening, and you can drag him to a better spot.
4. Double-tap Jerry to talk. Grant microphone permission the first time. Wait for his listening pose, then say **“Set a timer for five minutes”**, **“What time is it?”**, **“Take a note buy milk”**, **“Read my note”**, or **“Open Chrome”**. Double-tap again for a follow-up.
5. Jerry runs off after a minute of inactivity or if you tell him to go away. **Dismiss Jarvis** in his notification closes him directly. Release a held recording or tap once to stop a locked recording. The recording is capped at 28 seconds. Wake audio is never saved. User-recorded raw audio is saved only when its chat opts in; it is never uploaded.

Use an installed offline English Android voice for spoken replies. Import Gemma 4 E2B for voice input and open-ended replies. Android may delay timers when the phone is deeply asleep. Timers and reminders are not restored after reboot. No automatic ChatGPT or Dot delivery is included.

### Appearance and offline skills

- **Appearance** shows a live preview. Adjust Jerry’s opacity or size, switch cloud captions off, or reduce motion. The speech cloud has its own opacity, independent of the character.
- **“Start a focus timer”** starts 25 minutes; **“Start a focus timer for ten minutes”** sets a custom length. Focus has its own name alongside other timers.
- **“Please add milk to my checklist”**, **“What is on my checklist?”**, and **“Please check off milk”** manage a private local checklist. The settings screen lists all pending items.
- **“What day is it?”** and **“How much battery do I have?”** read the phone’s date and battery state, with no model or internet needed.

Use **“Take a note: check the report”**, **“Find my notes about report”**, or **“Read my latest note”**. Open **Voice journal** in settings to read or delete saved entries. Only explicitly saved notes persist; the previous one-note entry is preserved.

Set multiple timers with **“Set a pasta timer for five minutes”**, check **“How much time is left on my pasta timer?”**, or say **“List my timers”**. Say **“Remind me in ten minutes to check the oven”** for a local notification. Up to 12 live entries are supported. Existing entries are never overwritten by a duplicate name.

### More assistant features

- Double-tap and say **“Calculate 25 times 4”** or **“Repeat that.”** Model conversations can use recent turns while Jerry is out. Say **“Forget this conversation”** to clear that context; your saved journal is separate.
- **“Prepare a calendar event called Design review”** opens your calendar’s editor with the title filled in. Choose the time and save it yourself. **“Prepare a draft saying I’ll be there”** opens Android’s share chooser. Jerry doesn’t choose a recipient or send it.
- For a screenshot question, import a compatible **vision** `.task` model, then choose a screenshot using Jerry’s image picker. Summon Jerry, double-tap, and say **“Describe this image.”** The selected image is held in memory for one question or five minutes, whichever comes first. Jerry doesn’t take screenshots in the background.

### Hand off a task to your ChatGPT Dot

1. Open **Dot handoff** in Jerry's app. Optionally copy your direct `https://chatgpt.com/dots?id=…` link from ChatGPT and tap **Use Dot link from clipboard**. Without a saved link, Jerry opens the Dots page.
2. Double-tap the floating Jerry and say **“Ask my Dot to find three papers on pasture yield forecasting.”** Review the local draft. To reuse or add to it, say **“Open my Dot draft”** or **“Add to my Dot draft: focus on journal papers.”**
3. Tap **Copy task & open my Dot**, then paste and send in the signed-in ChatGPT conversation yourself. The task is never placed in a URL, and the APK cannot send to your Dot in the background. Clear the local draft after sending, or explicitly replace it by voice.

See [Assistant roadmap](ROADMAP.md) for implemented features and the remaining gaps.

### Classic character controls

Jerry's new hand-drawn, vintage-cel vector rig has 30 poses. In **Expression studio**, tap a pose to preview it. One tap on the floating Jerry cycles through reactions. Try **“Do a jump”**, **“Do a cheer”**, or **“Show me the skid stop.”**

**Press and hold Jerry**, then tap a spot. His feet land at that screen coordinate when it is safely reachable. Near a system bar or screen edge he stops as close as he can while staying visible. The one-tap picker closes after selection, cancellation, or seven seconds. Outside the picker Jerry does not intercept other apps’ taps. No Accessibility Service is needed.

**“Open WhatsApp”**, **“Launch YouTube”**, **“Open Wi-Fi settings”**, and **“Go home”** open Android activities, without reading or controlling other apps. Installed app names and common aliases are matched locally. Ambiguous names get a prompt instead of an arbitrary app launch.

Speech uses seven mouth shapes and smooth jaw motion. Android TTS playback timing and synthesized audio levels drive the mouth when the voice engine supplies them. Timing is approximate: Android generally supplies text ranges, not exact phoneme timestamps. The app does not turn the microphone on to animate speech.

## Build locally

Use JDK 21, Gradle 8.9, Python 3.11+, and Android SDK 35. Run `gradle assembleDebug`. Download and import Gemma 4 E2B separately from the APK.

Run `sh tests/run-voice-tests.sh` and `sh tests/run-animation-tests.sh` before building.
