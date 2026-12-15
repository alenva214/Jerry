"""Regression checks for private entry points and visible camera/review boundaries."""
from pathlib import Path
import xml.etree.ElementTree as ET

app = Path("app/src/main")
java = app / "java/com/jerry/pet"
android = "{http://schemas.android.com/apk/res/android}"
application = ET.parse(app / "AndroidManifest.xml").getroot().find("application")
activity = next(a for a in application.findall("activity") if a.get(android+"name") == ".CameraAskActivity")
assert activity.get(android+"exported") == "false" and activity.find("intent-filter") is None
provider = next(p for p in application.findall("provider") if p.get(android+"authorities", "").endswith(".camera-review"))
assert provider.get(android+"exported") == "false" and provider.get(android+"grantUriPermissions") == "true"
paths = list(ET.parse(app / "res/xml/camera_review_paths.xml").getroot())
assert len(paths) == 1 and paths[0].tag == "cache-path" and paths[0].get("path") == "camera-review/"
for path in ["OrbRoutines.java", "ToolkitActivity.java"]:
    assert "CameraAskActivity.launch(" in (java / path).read_text()
source = (java / "CameraAskActivity.java").read_text()
assert 'capture.setOnClickListener(v->openCamera())' in source
assert 'analyze.setOnClickListener(v->analyzePhoto())' in source
assert 'GemmaBrain.ask(scope,request,"",input)' in source
assert 'finally{f.delete();}' in source and 'revokeUriPermission' in source
assert not any(w in source for w in ["OpenRouter", "SharedImageActivity", "ImageHold", "ChatArchive"])
print("Camera review permission, routing, and privacy boundary checks passed")
