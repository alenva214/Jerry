# Jerry for Android

A floating, animated mouse companion with a chat bubble, speech, and help with screenshots. The Android app is independent of ChatGPT and cannot read your ChatGPT history. If you haven't configured an AI, text questions can be handed off to ChatGPT.

## Install and try it

Download the `Jerry-APK` artifact from the latest successful [Build Jerry APK workflow](https://github.com/alenva214/Jerry/actions), unzip it, and install the debug APK on a device you control. Android 8.0 or newer is required for the overlay; usable on-device AI depends on the device and model.

1. In Jerry's setup screen, allow floating display and choose **Wake Jerry**. Tap the mouse once to chat, or drag it to move.
2. For offline text, import a trusted compatible MediaPipe `.task` model in setup. A text-only model cannot process images or audio. For those inputs, use a compatible multimodal Gemma 3n `.task` bundle and supported hardware.
3. In the bubble, use **Voice** to dictate (offline mode requires Android on-device recognition), **Screen** to capture one screenshot after Android asks for permission, or **Audio** to attach a mono 16 kHz, 16-bit PCM WAV under 8 MB for offline analysis. Add a question or just ask for an explanation. Review the attachment, then tap **Send**.
4. Screen capture stops after one frame. Jerry does not take screenshots in the background or save its preview to disk. In offline mode, your request stays on the device and only an installed offline voice may read it aloud. When a cloud provider is configured, tapping Send sends the selected screenshot to that provider; audio files are local-only.
5. Keys for the existing OpenAI and Google AI Studio routes remain in app memory. Do not embed a shared key in a distributed APK. For distribution, use an authenticated server rather than a mobile client key.

If import or inference fails, check that the model is in the MediaPipe `.task` format and supports the input you selected. Models and voices are not bundled with the APK. Native inference requires enough RAM and supported CPU/GPU drivers.

## Animated character

Wake Jerry, then tap, drag, speak, or ask a question to see interaction-driven reactions. Speech mouth shapes follow the Android voice engine when it supplies timing and use an animated fallback otherwise. **Expression studio** in setup previews all 18 poses without a model, microphone, or overlay permission. The studio is optional; conversation still happens in the floating speech bubble.

## Build locally

Use JDK 21, Gradle 8.9 and Android SDK 35. Run `gradle assembleDebug`. The APK is at `app/build/outputs/apk/debug/app-debug.apk`.
