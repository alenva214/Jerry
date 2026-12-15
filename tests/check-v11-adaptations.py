from pathlib import Path

base=Path("app/src/main/java/com/jerry/pet")
chat=(base/"ChatActivity.java").read_text()
activity=(base/"WorkflowTimelineActivity.java").read_text()
prefs=(base/"TypedReplySpeech.java").read_text()
assert "Show archived chats" in chat and "Restore chat" in chat and "isThreadArchived" in chat
assert "ProfileScope.prefs(this).getStringSet(ARCHIVED" in chat
assert "PetService.activeChatId()" in chat and "setArchived" in chat
assert "ACTION_CREATE_DOCUMENT" in activity and "RESULT_OK" in activity and "openOutputStream" in activity
assert "takePersistableUriPermission" not in activity and "ACTION_SEND" not in activity
assert "ProfileScope.prefs(c)" in prefs and "CompanionLook.JARVIS" in prefs
for name in ("MainActivity.java","ChatActivity.java","PetService.java"):
    assert "TypedReplySpeech.enabled(this)" in (base/name).read_text()
print("Preview 11: profile archive, user-picked activity export, and opt-in typed speech")
