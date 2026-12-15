from pathlib import Path
import xml.etree.ElementTree as ET

app=Path("app/src/main")
java=app/"java/com/jerry/pet"
android="{http://schemas.android.com/apk/res/android}"
acts=ET.parse(app/"AndroidManifest.xml").getroot().findall("application/activity")
assert any(a.get(android+"name")==".WorkflowTimelineActivity" and a.get(android+"exported")=="false" for a in acts)
for name in ("ToolkitActivity","OrbRoutines"):
    assert "WorkflowTimelineActivity.launch(" in (java/(name+".java")).read_text()
workflow=(java/"WorkflowAndroid.java").read_text()
assert workflow.index("reviewed.runConfirmedWithEvidence(")<workflow.index("WorkflowTimelineActivity.record(c,run)")
timeline=(java/"WorkflowTimelineActivity.java").read_text()
record=timeline[timeline.index("static synchronized void record"):timeline.index("protected void onCreate")]
assert 'MAX=30, MAX_STEPS=4' in timeline and "ProfileScope.prefs(c,PREFS)" in timeline
assert 'put("kind",item.step.kind.name())' in record and 'put("status",item.status.name())' in record
assert "step.amount" not in record and "ChatArchive" not in timeline and "GemmaBrain" not in timeline
chat=(java/"ChatActivity.java").read_text()
assert "ProfileScope.prefs(this).getStringSet(PINNED" in chat
assert "ProfileScope.prefs(this).edit().putStringSet(PINNED" in chat and "setPinned(thread,false)" in chat
assert 'pinned?"Pinned":"Recent"' in chat and "ChatPalette.of(" in chat
print("Preview 10: private and bounded task activity, dual entry points, profile-scoped pins")
