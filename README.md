# Jerry 4.1 for Android

Jerry is a voice-only, offline mouse companion. His animation stays hidden until the wake phrase, enters from a random edge, and runs off after a minute of idle time. There is no chat keyboard and no paid API. The APK includes English wake and speech recognition; extra local AI is optional.

## First run

1. Install the debug APK from the latest successful [GitHub Actions build](https://github.com/alenva214/Jerry/actions). This build targets 64-bit Android devices.
2. Open Jerry, grant overlay, microphone and notification permissions, then tap **Arm Hey Jerry** while setup is visible. Configure an installed **offline** English Android text-to-speech voice if replies are silent.
3. Say **“Hey Jerry, set a timer for five minutes”** without a pause. Other examples: **“What time is it?”**, **“Take a note buy milk”**, **“Read my note”**, **“Open Chrome”**, **“Stop talking”**, **“Go away”**. The last note and one timer are stored locally. Android can delay a timer in deep idle and a reboot may clear the alarm.
4. For a whisper, start close to the phone in a quiet room. If the normal detector misses a very quiet phrase, Jerry briefly checks it with boosted offline speech recognition. If Jerry appears without answering, say the command after he appears. Microphone quality and background noise still matter.
5. While Jerry is visible, follow-ups do not need the wake phrase. By default, use the full phrase to reduce accidental wakes. The optional **Also wake on ‘Jerry’** switch takes effect after pausing and re-arming.
6. **Go away** hides Jerry but leaves the wake detector armed. **Pause listening** in the notification or settings turns the microphone off. A restart or Android stopping the service may require re-arming. Wake audio uses a short, rolling memory buffer and is not stored or transmitted. The app does not request internet access.

Install a trusted MediaPipe `.task` model from settings for open-ended offline replies. The voice recognizer and simple commands do not require it. There is no automatic ChatGPT or Dot handoff. Previous keyboard, WAV attachment, cloud and screenshot panel controls are not part of this voice-only build.

## Build locally

Use JDK 21, Gradle 8.9, Python 3.11+, curl, and Android SDK 35. Run `gradle assembleDebug`. Gradle downloads and checksums upstream [Sherpa-ONNX](https://github.com/k2-fsa/sherpa-onnx) Android binaries and its keyword model and Whisper tiny.en ASR model, then bundles only the required files. No downloads are needed at runtime for recognition.

Run `sh tests/run-voice-tests.sh` for voice-command parser coverage, and `sh tests/run-animation-tests.sh` for character pose selection.
