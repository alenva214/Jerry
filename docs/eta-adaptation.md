# Eta-inspired Friday and Jarvis preview

Reference: [Eta](https://github.com/Mangi-11/Eta), especially its
[Agent Runtime](https://github.com/Mangi-11/Eta/blob/main/docs/AGENT_RUNTIME.md)
and [device support](https://github.com/Mangi-11/Eta/blob/main/docs/ROOTLESS_SUPPORT.md).
Eta is GPL-3.0. This preview independently implements selected ideas; no Eta
source, proprietary OS hooks, assets, or dependencies are bundled.

- Recovery: when a reviewed floating workflow stops on a failed step, the
  companion shows the real outcome. Only steps marked skipped can be proposed
  again, from a separate review. It never automatically reruns a completed or
  failed action. Cancelling a workflow does not offer to resume it.
- Android assistant setup: the companion can open Android’s own role chooser with an explicit tap. Entry points are floating Tools and the Dashboard Toolbox. The shortcut depends on the phone and does not turn on voice wake.
- Chat: polished dashboard and floating mini chat, with the original avatars unchanged. Jarvis speaks new typed replies through offline Android voices and strips formatting only for playback. Friday does not gain automatic speech on typed replies.
- Model routing: Dashboard → OpenRouter Free → Check last text model route shows the last completed text route this session for the active profile. It stores no prompt, answer, internal reasoning, or API key in the receipt.
- Kept out: root/privileged shell, private provider data extraction, unattended
  cross-app replay and hidden capture. The app retains its existing explicit
  Android permissions and local-first handling.
- Device checks matter: verify the role chooser/shortcut on Android, both chat
  surfaces, speech with a local voice, and a workflow with a failed step. A
  successful APK build isn't a substitute for those checks.
