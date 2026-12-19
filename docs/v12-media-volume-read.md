# Read current media volume

The opt-in v12 agent exposes read_media_volume to local Gemma as a typed, no-argument tool. It reads Android's music stream for the current media route and reports its discrete level as a rounded percentage, plus mute state. It does not inspect audio, change volume, access the microphone, or require a new permission. An invalid platform result is marked unavailable; a verification label is shown only when the read ran. This is not support for setting the volume or reading other streams.

The Android acceptance fixture asks actual local Gemma for the current percentage, checks exactly one tool call and the sanitized receipt, compares the final answer with Android's actual stream value, and checks that neither the index nor mute state changed. It is an emulator test, not handset validation.

The prior verified screenshot case is [CI #203](https://github.com/alenva214/Jerry/actions/runs/50477781315): Android consent, real local editor, and explicit in-memory Friday-only attachment.
