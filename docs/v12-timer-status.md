# Exact assistant countdown status

The shared opt-in Gemma agent can select a typed read-only tool for active assistant countdowns. It reads only the current profile’s local TimerBell store against Android’s elapsed clock, drops expired entries and reminders, and sorts by next expiry. Single-tool answers render the exact captured snapshot and say when it was checked, rather than guessing or restarting a timer. The Thinking summary stores no names or arguments. No new permissions, provider routes, or timer effects are involved; it does not read system Clock alarms.

The Android fixture follows a genuinely approved and independently verified timer with a natural-language status request. It checks the one local tool call, the observed countdown range and saved deadline, and requires that the read did not change it. Not tested on a physical phone.
