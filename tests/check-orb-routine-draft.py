"""Check that the floating editor separates draft, save, discard, and run."""
from pathlib import Path

orb = Path("app/src/main/java/com/jerry/pet/OrbRoutines.java").read_text()
editor = orb.split('button("Preview changes"', 1)[1].split("private void reviewDraft", 1)[0]
review = orb.split("private void reviewDraft", 1)[1].split("private void preview(", 1)[0]
assert "reviewDraft(entry,previous,source)" in editor
assert "store.save" not in editor and "RoutineRunner.run" not in editor
assert "draft.name,draft.checklist,draft.minutes,draft.volume,draft.target,source" in review
save, discard = review.split('button("Discard draft"', 1)
assert 'button("Save routine"' in save and save.count("store.save(") == 1
assert save.index("!workflowLive.getAsBoolean()") < save.index("store.save(")
assert save.index("if(failure!=null)") < save.index("preview(draft)")
assert "store.save" not in discard and "RoutineRunner.run" not in review
assert "preview(previous)" in discard and "preview(source)" in discard
print("Orb routine draft review boundaries passed")
