from pathlib import Path
j = Path("app/src/main/java/com/jerry/pet")
k = Path("app/src/main/kotlin/com/jerry/pet/AgentAndroidChat.kt").read_text()
full = (j / "ChatActivity.java").read_text()
orb = (j / "PetService.java").read_text()
settings = (j / "AgentReadinessActivity.java").read_text()
for source in (full, orb):
    assert source.index("if(AgentAndroidChat.enabled(this))") < source.index("GraphMessageRouter.pick(raw")
    assert "AgentAndroidChat.reply(" in source
assert "handle(text)" in orb and "handle(raw)" in orb
assert "setOnCheckedChangeListener((control,allowed)->AgentAndroidChat.setEnabled(this,allowed))" in settings
assert "getBoolean(KEY, false)" in k and "ProfileScope.pin(c)" in k
assert "get_battery_level" in k and "read_checklist" in k and "args.isNotEmpty()" in k
assert "reads >= 2" in k and "maxLlmCalls = 5" in k and "calls.add(id)" in k
assert "isFinalResponse" in k and "GraphConsultation.cleanDirect" in k
assert all(term not in k for term in ("CloudKeyVault", "OpenRouterCloud", "startActivity", "TimerBell.set", ".edit().putString"))
print("v12 read-only preview: common chat wiring, opt-in, bounded typed tools, final-only output")
