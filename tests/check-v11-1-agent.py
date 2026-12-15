from pathlib import Path
import xml.etree.ElementTree as ET

app=Path("app/src/main")
java=app/"java/com/jerry/pet"
android="{http://schemas.android.com/apk/res/android}"
acts=ET.parse(app/"AndroidManifest.xml").getroot().findall("application/activity")
assert any(a.get(android+"name")==".AgentReadinessActivity" and a.get(android+"exported")=="false" for a in acts)
for name in ("ToolkitActivity","OrbRoutines"):
    assert "AgentReadinessActivity.launch(" in (java/(name+".java")).read_text()
readiness=(java/"AgentReadinessActivity.java").read_text()
assert "CloudKeyVault.has(this)" in readiness and "connection not tested here" in readiness
for forbidden in ("CloudKeyVault.load","OpenRouterCloud.send","TimerBell.set","startRecording","WorkflowAndroid.execute"):
    assert forbidden not in readiness
workflow=(java/"WorkflowAndroid.java").read_text()
assert workflow.count("TimerBell.set(")==1 and "TimerBell.read(" in workflow and "Confirmed the assistant countdown." in workflow
assert "return HANDOFF;" in workflow and "skippedAfterFailure()" in workflow
full=(java/"ChatActivity.java").read_text()
assert "executeWithRecovery" in full and "Review skipped steps" in full and "Run these steps" in full
assert "execution.skipped" in full
print("Agent 11.1: diagnostics stay read-only; observed timers, requested settings, and reviewed recovery")

orb=(java/"OrbRoutines.java").read_text()
assert "executeWithRecovery" in orb
timeline=(java/"WorkflowTimelineActivity.java").read_text()
assert "outcome.status.label(outcome.step.kind)" in workflow and "outcome.label(kind)" in timeline
assert "return attempted?UNVERIFIED:FAILED;" in workflow
print("Both chat paths and Task Activity distinguish uncertain effects from verified results")
