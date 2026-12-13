# Jarvis · offline Android assistant

## Jarvis 6.1: reusable offline voice engines

Jarvis can choose an installed Android speech engine without changing the system default. For a free British male voice, use **Set up the British male voice** to reach the [official sherpa-onnx Android voice engine](https://k2-fsa.github.io/sherpa/onnx/tts/apk-engine.html) for Piper Northern English Male. After installing its separate engine APK, return to Jarvis and tap **Set up the British male voice** again to select Next-gen Kaldi. Jarvis only chooses installed, non-network Android voices, and keeps the system offline engine as the default fallback. This is a licensed generic voice, not the film actor.

## Jarvis 6.0: the orange core and saved chats

- The launcher name is **Jarvis**. The animated orange core has separate visual states for listening, working, speaking, greeting, success, attention, concern, amusement, focus, movement, standby and rest. Quick Settings has a matching monochrome icon.
- Every appearance of the floating assistant opens its own saved thread. Spoken transcripts, typed messages from its mini chat and replies are written to local chat history. It closes when the assistant goes away; dismissing the assistant does not delete the thread.
- Open the launcher app and tap **Open chats** to start a full typed conversation or reopen a floating session. The full-screen chat supports history, new chats, rename/delete, copying or sharing a message, image attachments for Gemma, and requesting an alternate answer. This is offline local chat, not a connection to ChatGPT's saved chats, web tools, or account history.
- Chat history keeps text only. Voice recordings and screenshot/image contents are not written into the archive; answers may still contain text read from an image. To remove a chat, delete it from the in-app history.
- The default offline voice uses a lower pitch. **Preview and choose an offline voice** lets you choose among the voices installed by Android. Voice inventory depends on the phone; Jarvis doesn't use a paid voice API or clone a performer.

## Mini chat and Android actions (v5.9)

- **Type:** tap Jerry once, then type in the floating mini chat. Drag its title to move it or its bottom handle to resize it. Close with ×. The chat stays in memory only, and typed replies are shown silently.
- **Dial:** type or say **“Call [contact name]”** or **“Call [ordinary number]”**. Pick one contact through Android without granting the whole address book, or explicitly allow exact-name lookup. Jerry opens the dialer but never places the call; tap Call there if the result is right.
- **Tap an exact point (optional, Android 11+):** in **Exact-point tap setup**, deliberately select one app and enable Jerry’s Android Accessibility service. Open that app; type or say **“Tap at 300 500”** using screen pixels. Review the target marker for that one tap and approve it. No screenshot or model reply can drive the tap. Android requires a broad Accessibility grant for this capability; Jerry uses only window metadata and bounds, not accessibility text or nodes. No automatic multi-step tapping, typing into other apps, or operating system screens.

## Gestures and Android controls (v5.8)

- **Hold** Jerry and speak after the recording cloud appears. **Release** to process. **Double-tap** to lock recording, then **tap once** to stop. Recordings are capped at 28 seconds, and the microphone is released before decoding.
- **Tap once, then hold the second tap for two seconds** to request a screenshot. With Gemma imported, approve Android’s picker and Jerry describes the single captured frame. Ask follow-up questions normally. **Triple-tap** to clear the screenshot; choosing or capturing a new one replaces it. Images stay in memory and aren’t included in Dot handoff. Apps with protected content may show a blank screen.
- **Drag** to reposition Jerry. To make him animate to a chosen pixel instead, say **“Move here”** and tap the destination.
- **Device controls:** “Set media volume to 40 percent,” “Mute media,” or “Flashlight on.” Flashlight needs Android camera permission; Jerry never opens a camera preview. “Open Wi-Fi settings,” “Open Bluetooth settings,” “Open display settings,” and other settings commands open Android’s controls so you can make the change. No blanket Accessibility access or automatic taps in other apps.

## Gemma 4 E2B (v5.7)

Use Jerry’s **Gemma 4 E2B** card to [download the official 2.59 GB model](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/0cf3bf1bda4b23e529296ca85ea8ba97807e027c/gemma-4-E2B-it.litertlm?download=true) in your browser, then **Import Gemma (.litertlm)** and pick that file. Allow about 5.5 GB free before downloading to hold both the download and the verified app-private copy. After a successful import you can delete the original from Downloads. Jerry doesn’t need an API key, account, or internet connection for inference.

- **Voice:** default speech input still uses bundled lightweight Whisper. To use Gemma alone, tap **Switch voice engine → Use Gemma voice**, then hold Jerry and say a command. Gemma transcribes locally after the mic releases. Existing rules handle timers, notes, and app launching, and Gemma answers general questions. No separate speech-recognition model runs in Gemma voice mode. This mode is experimental and can mishear commands.
- **Screenshots:** choose a screenshot or image in Jerry, then hold Jerry and say “Describe this screenshot” or “Explain this screenshot: what does the error say?” The selected image stays in memory until triple-tap, replacement, or process exit. Jerry never watches the screen.
- **Speech output:** Android offline text-to-speech still reads Gemma’s text response.
- **Compatibility:** first inference is slower and performance depends on device RAM and chipset. Use **Switch voice engine** again to return to lightweight Whisper without losing Gemma vision or replies. Without Gemma installed, the optional legacy `.task` model still works.


Jerry is a floating, offline mouse companion. The Quick Settings tile summons him without turning on the microphone. Double-tap Jerry to record one spoken command. There is no wake-word listener, keyboard, account, or paid API.

## First run

1. Install the debug APK from [GitHub Actions](https://github.com/alenva214/Jerry/actions). This build supports 64-bit Android devices.
2. In Jerry, tap **Wake Jerry now** to set up floating display and notification permissions. Return to Jerry after granting overlay permission and tap again.
3. Tap **Add Wake Jerry tile** or add it through Android’s Quick Settings **Edit** panel. The tile shows Jerry from another app without opening a mic session. One tap makes him react without listening, and you can drag him to a better spot.
4. Double-tap Jerry to talk. Grant microphone permission the first time. Wait for his listening pose, then say **“Set a timer for five minutes”**, **“What time is it?”**, **“Take a note buy milk”**, **“Read my note”**, or **“Open Chrome”**. Double-tap again for a follow-up.
5. Jerry runs off after a minute of inactivity or if you tell him to go away. **Dismiss Jerry** in his notification closes him directly. The mic shuts off at the end of speech, after seven seconds without speech, or on dismissal. Commands are captured in memory, not saved or uploaded.

Use an installed offline English Android voice for spoken replies. Import an optional trusted MediaPipe `.task` model in settings for open-ended replies. Android may delay timers when the phone is deeply asleep. Timers and reminders are not restored after reboot. No automatic ChatGPT or Dot delivery is included.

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

Use JDK 21, Gradle 8.9, Python 3.11+, curl, and Android SDK 35. Run `gradle assembleDebug`. Gradle checksums the upstream [Sherpa-ONNX](https://github.com/k2-fsa/sherpa-onnx) AAR and bundled Whisper tiny.en speech model. The app needs no model download at runtime for speech commands.

Run `sh tests/run-voice-tests.sh` and `sh tests/run-animation-tests.sh` before building.
