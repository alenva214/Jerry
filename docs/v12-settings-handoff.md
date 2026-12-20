# Reviewed Android Settings handoff

The opt-in local agent can select one typed Wi-Fi, Bluetooth, or Display Settings handoff. Scope is three fixed Android Settings intent constants; the app presents the exact panel name and requires foreground approval. Arbitrary activities, URLs, extras and state changes are not supported. The existing single-effect latch is shared with timers, volume, screenshot and external tools. No new permission or cloud route.

The receipt means Android received the launch request, not that the app verified a change or kept observing Settings. The disposable emulator fixture checks the Wi-Fi panel separately using the real visible package and saved handoff receipt; it never clicks a Settings toggle. The other two panel names are validated by host tests, not opened by this fixture. No physical phone validation.
