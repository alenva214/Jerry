# v12 Android screenshot-denial evaluation

[AndroidWorld](https://github.com/google-research/android_world/tree/55ddaf5edc6f6c25673aed343907d5b9dca66f84) separates performing a task from evaluating that task against observable device/app state. Its Apache-2.0 task abstraction and Clock evaluators were reviewed as a reference. The repository also has separately licensed bundled material and depends on a host Python/Android environment. We adapt the evaluation pattern only; no code, assets, agent runtime, dependency, or app permissions are imported.

The Android fixture uses the disposable CI emulator, pinned Gemma, and the real Friday mini-chat. It waits for Android System UI's capture confirmation and selects Cancel. It checks no change to the session's active image, no attachment in the archive, and the explicit cancellation status and user-facing receipt. It fails if the model does not bring up the genuine prompt. This is a targeted denial-path check; it deliberately grants nothing and does not verify successful capture, standalone full chat, or a physical handset.

The prior exact [CI #200](https://github.com/alenva214/Jerry/actions/runs/50440308850) separately verified the timer denial, approval, and duplicate handling using stored countdown state rather than relying on the final answer.
