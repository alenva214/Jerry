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
