"""Prevent accidental reintroduction of hidden recording and public microphone entry points."""
from pathlib import Path
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
manifest = ET.parse(root / "app/src/main/AndroidManifest.xml").getroot()
android = "{http://schemas.android.com/apk/res/android}"
app = manifest.find("application")
by_name = {node.get(android + "name"): node for node in app}
assert by_name[".PetService"].get(android + "foregroundServiceType") == "specialUse"
assert by_name[".MicSessionService"].get(android + "foregroundServiceType") == "microphone"
assert by_name[".MicSessionService"].get(android + "exported") == "false"
assert by_name[".WakeJerryActivity"].get(android + "exported") == "false"
assert by_name[".WakeJerryTile"].get(android + "permission") == "android.permission.BIND_QUICK_SETTINGS_TILE"
sources = root / "app/src/main/java/com/jerry/pet"
assert "EXTRA_LISTEN" not in (sources / "WakeJerryTile.java").read_text()
assert "new AudioRecord(" not in (sources / "PetService.java").read_text()
assert "AudioRecord" not in (sources / "MainActivity.java").read_text()
assert not (root / "app/src/main/assets/voice/keywords.txt").exists()
assert "kws.tar.bz2" not in (root / "tools/prepare_voice_assets.py").read_text()
print("Mic boundary: tile summons without capture; private one-shot mic service")
permissions = {el.get(android + "name") for el in manifest.findall("uses-permission")
               if el.get("{http://schemas.android.com/tools}node") != "remove"}
for unexpected in ("android.permission.INTERNET", "android.permission.SEND_SMS",
                   "android.permission.CALL_PHONE", "android.permission.READ_CALENDAR",
                   "android.permission.WRITE_CALENDAR"):
    assert unexpected not in permissions, f"Unexpected permission: {unexpected}"
pet = (sources / "PetService.java").read_text()
assert "Intent.createChooser(share," in pet
assert "Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI" in pet
print("Review boundary: calendar editor and share chooser, no direct sending or account access")
assert by_name[".DotHandoffActivity"].get(android + "exported") == "false"
handoff = (sources / "DotHandoffActivity.java").read_text()
assert handoff.count("setPrimaryClip(") == 1
assert "true,this::copyAndOpen" in handoff
assert "Intent.ACTION_VIEW,Uri.parse(DotHandoff.destination(" in handoff
assert "Intent.EXTRA_TEXT" not in handoff
assert "http://" not in handoff
print("Dot handoff boundary: explicit copy, private activity, destination URL has no draft")
assert "android.permission.QUERY_ALL_PACKAGES" not in permissions
assert "android.permission.BIND_ACCESSIBILITY_SERVICE" not in (root / "app/src/main/AndroidManifest.xml").read_text()
assert "ui.postDelayed(closeTarget,7000)" in pet
assert "void onLongPress(MotionEvent e){chooseLanding();}" in pet
print("Movement boundary: opt-in single-tap picker, no global touch monitoring")

voice = (sources / "VoiceLoop.java").read_text()
assert voice.index("releaseRecording();", voice.index("while(!cancelled())")) < voice.index("GemmaBrain.transcribe") < voice.index("new OfflineRecognizer")
assert 'GemmaBrain.ask(this,question,earlier,image)' in pet
assert 'ImageHold.consume()' in pet
print("Gemma boundary: mic released before native decode; no Whisper in Gemma mode")
