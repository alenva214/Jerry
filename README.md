# Jerry 4.2 for Android

Jerry is a voice-only, offline mouse companion. He stays hidden until you tap Wake Jerry or use the optional wake phrase, enters from a random edge, and runs off after a minute of idle time. There is no chat keyboard and no paid API. The APK includes English wake and speech recognition; extra local AI is optional.

## First run

1. Install the debug APK from the latest successful [GitHub Actions build](https://github.com/alenva214/Jerry/actions). This build targets 64-bit Android devices.
2. In Jerry, tap **Wake Jerry now** once to set up microphone, notification and floating display permissions. If you just granted floating display permission in Android Settings, return to Jerry and tap again. Configure an installed **offline** English text-to-speech voice if his replies are silent.
3. Tap **Add Wake Jerry tile**. On Android versions without an add prompt, swipe down to Quick Settings, tap **Edit**, and move **Wake Jerry** into the active tiles. Open another app, swipe down, and tap **Wake Jerry**. After he appears, say **“Set a timer for five minutes”** or **“What time is it?”**, without a wake phrase.
4. In tap-only mode the microphone starts when you tap. After a minute of idle time, or when you say **“Go away”**, he runs off and the microphone turns off. **Pause listening** in the notification stops the session immediately.
5. **Arm Hey Jerry (optional)** enables the old background wake word. In that mode, saying **“Hey Jerry”** or tapping the tile will summon him; hiding Jerry keeps the detector armed. You can use **Pause listening** and go back to tap-only mode. While armed, the full phrase avoids more false wakes than **Also wake on ‘Jerry’**, which takes effect after pausing and re-arming. The offline quiet-voice check can miss some whispers, especially in noise.
6. Try **“Take a note buy milk”**, **“Read my note”**, **“Open Chrome”**, or **“Stop talking”** once Jerry is visible. The last note and one timer are stored locally. Android can delay a timer in deep idle and a reboot may clear the alarm. Wake audio uses a short, rolling memory buffer and is not stored or transmitted. The app does not request internet access.

Install a trusted MediaPipe `.task` model from settings for open-ended offline replies. The voice recognizer and simple commands do not require it. There is no automatic ChatGPT or Dot handoff. Previous keyboard, WAV attachment, cloud and screenshot panel controls are not part of this voice-only build.

## Build locally

Use JDK 21, Gradle 8.9, Python 3.11+, curl, and Android SDK 35. Run `gradle assembleDebug`. Gradle downloads and checksums upstream [Sherpa-ONNX](https://github.com/k2-fsa/sherpa-onnx) Android binaries and its keyword model and Whisper tiny.en ASR model, then bundles only the required files. No downloads are needed at runtime for recognition.

Run `sh tests/run-voice-tests.sh` for voice-command parser coverage, and `sh tests/run-animation-tests.sh` for character pose selection.
