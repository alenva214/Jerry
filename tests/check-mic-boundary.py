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
assert not (root / "tools/prepare_voice_assets.py").exists()
print("Mic boundary: tile summons without capture; private one-shot mic service")
permissions = {el.get(android + "name") for el in manifest.findall("uses-permission")
               if el.get("{http://schemas.android.com/tools}node") != "remove"}
assert "android.permission.INTERNET" in permissions
assert app.get(android+"usesCleartextTraffic") == "false"
for unexpected in ("android.permission.SEND_SMS",
                   "android.permission.READ_CALENDAR",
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
assert "android.permission.BIND_ACCESSIBILITY_SERVICE" not in permissions
assert "ui.postDelayed(closeTarget,7000)" in pet
assert "if(cmd.equals(\"move here\")" in pet
print("Movement boundary: opt-in single-tap picker, no global touch monitoring")

voice = (sources / "VoiceLoop.java").read_text()
assert voice.index("releaseRecording();", voice.index("while(!cancelled()&&!ending")) < voice.index("GemmaBrain.transcribe")
assert "OfflineRecognizer" not in voice and "sherpa" not in voice
build = (root / "app/build.gradle").read_text()
assert all(x not in build for x in ("prepareVoiceAssets", "sherpa", "mediapipe", "whisper"))
assert "litertlm-android" in build
assert "GemmaModel.voiceEnabled" not in (sources / "MicSessionService.java").read_text()
assert "GemmaModel.installed(this)" in (sources / "MicSessionService.java").read_text()
assert 'CompanionConsultation.reply(scope,question,earlier,image,' in pet
assert 'ImageHold.snapshot(PetService.this)' in pet
print("Gemma boundary: mic released before Gemma-only decoding; no bundled Whisper or legacy model")

assert by_name[".AttachmentActivity"].get(android + "exported") == "false"
assert by_name[".ScreenCaptureService"].get(android + "exported") == "false"
assert by_name[".ScreenCaptureService"].get(android + "foregroundServiceType") == "mediaProjection"
projection = (sources / "OneShotScreen.java").read_text()
permission = (sources / "AttachmentActivity.java").read_text()
assert permission.count("createScreenCaptureIntent()") == 1
assert projection.count("createVirtualDisplay(") == 1
assert "source.acquireLatestImage()" in projection and "projection.stop()" in projection
assert "FileOutputStream" not in projection
assert "finishCapture()" in voice and "while(!cancelled()&&!ending" in voice
assert "ImageHold.clear(PetService.this)" in pet and "imageVersion!=ImageHold.version(PetService.this)" in pet
print("Gesture/privacy boundaries: foreground hold/lock, fresh user consent, one in-memory screen context")

assert by_name[".TorchPermissionActivity"].get(android + "exported") == "false"
device = (sources / "DeviceControls.java").read_text()
assert "openCamera(" not in device and "setWifiEnabled(" not in device
assert pet.count("DeviceControls.run(this,raw,this::reply)") == 1
print("Device control boundary: scoped voice commands and Android-owned privacy/radio panels")

assert by_name[".ContactDialActivity"].get(android + "exported") == "false"
dial = (sources / "ContactDialActivity.java").read_text()
assert "Intent.ACTION_DIAL" in dial and "Intent.ACTION_CALL" not in dial
assert "TelecomManager.class).placeCall" in dial and "telephony.isEmergencyNumber" in dial
assert 'setPositiveButton("Call now"' in dial
assert by_name[".PointTapSetupActivity"].get(android + "exported") == "false"
assert by_name[".PointTapService"].get(android + "permission") == "android.permission.BIND_ACCESSIBILITY_SERVICE"
tap = (sources / "PointTapService.java").read_text()
assert tap.count("dispatchGesture(") == 1
assert "if(!valid(request,2))" in tap and "setOnClickListener(v->confirm(request))" in tap
for forbidden in ("getRootInActiveWindow(",".getSource(", ".getText("):
    assert forbidden not in tap
assert pet.count("TapPoint.parse(raw)") == 1
mini = (sources / "MiniChat.java").read_text()
assert "getSharedPreferences" not in mini and "FileOutputStream" not in mini
print("Mini chat actions: temporary history, dialer review, and a single explicitly confirmed tap")

assert by_name[".ChatActivity"].get(android + "exported") == "false"
archive = (sources / "ChatArchive.java").read_text()
manual = (sources / "ChatActivity.java").read_text()
manifest_source = (root / "app/src/main/AndroidManifest.xml").read_text()
assert 'android:label="Friday"' in manifest_source and '@drawable/ic_emo' in manifest_source
assert "REFERENCES chats(id) ON DELETE CASCADE" in archive
assert "ChatArchive.create(this,true)" in pet and "ChatArchive.end(this,id)" in pet
assert "archiveRequest(raw)" in pet and "archive(overlayChat,false,message)" in pet
assert "GemmaBrain.ask" in manual and "DeviceControls.run(" not in manual and "PointTapService.request(" not in manual
assert "byte[]" not in archive and "Bitmap" not in archive
print("Chat archive: separate sessions, local text-only records, and manual chat has no device actions")

voice_choice=(sources / "VoiceEngineChoice.java").read_text()
assert "com.k2fsa.sherpa.onnx.tts.engine" in voice_choice
assert "TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE" in voice_choice
assert "VoiceEngineChoice.selected(this)" in pet and "reloadVoiceEngine()" in pet and "loadVoice(null);return;" in pet
assert "isNetworkConnectionRequired()" in (sources / "DeviceVoice.java").read_text()
print("Reusable voice engine: installed Android service selection, offline voices and default fallback")

# Hey Jarvis must be a private, explicitly started foreground service. It may summon
# the existing overlay only, never stream/transcribe commands or auto-enroll.
wake_service = by_name[".HeyJarvisService"]
assert wake_service.get(android + "exported") == "false"
assert wake_service.get(android + "foregroundServiceType") == "microphone"
wake = (sources / "HeyJarvisService.java").read_text()
for required in ("TRIAL_MS = 5 * 60 * 1000L", "ACTION_SCREEN_OFF",
                 "Stop trial", "START_NOT_STICKY", "releaseMic();", "hasWindowFocus()",
                 "NotificationManager.IMPORTANCE_NONE", "ACTION_WAKE"):
    assert required in wake
for forbidden in ("BOOT_COMPLETED", "EXTRA_LISTEN", "OfflineRecognizer", "sherpa", "https://"):
    assert forbidden not in wake
assert "com.microsoft.onnxruntime:onnxruntime-android:1.23.2" in (root / "app/build.gradle").read_text()
dashboard = (sources / "MainActivity.java").read_text()
assert "Start legacy wake listening" in dashboard and "HeyJarvisService.activate(this,true)" in dashboard
assert "ACTION_SCREEN_OFF.equals(intent.getAction())&&!background" in wake
assert "ACTION_USER_PRESENT" in wake and "lockedHit.check" in wake and "if(unlocked()){summon(detected);return;}" in wake
assert "if(background&&!holdCpu())" in wake and wake.count("releaseCpu();") >= 3
overlay_source = (sources / "PetService.java").read_text()
assert "HeyJarvisService.orbOpened()" in overlay_source and "HeyJarvisService.orbClosed()" in overlay_source
assert "HeyJarvisService.beforeManualMic(this)" in overlay_source
assert 'java.util.Arrays.fill(pcm,(short)0)' in wake and '"Stop listening"' in wake
print("Wake boundary: explicit trial or background mode, lock gating, private microphone, Stop and orb arbitration")
assert "HeyJarvisService.activateFriday(this,false)" in dashboard
assert "HeyJarvisService.activateFriday(this,true)" in dashboard
assert "putExtra(EXTRA_MODE,mode.name())" in wake and "keyword.accept(pcm)" in wake
assert "getNoBackupFilesDir()" in (sources / "FridayWakeword.java").read_text()
decoder = (sources / "FridayWakeword.java").read_text()
assert "acceptWaveForm(pcm, pcm.length)" in decoder and "getPartialResult" not in decoder
assert "getResult()" in decoder and "getFinalResult()" not in decoder
assert "SpeechRecognizer" not in decoder and "AudioRecord" not in decoder

assert "HeyJarvisService.activateBoth(this,false)" in dashboard
assert "HeyJarvisService.activateBoth(this,true)" in dashboard
assert wake.count("new AudioRecord(") == 1
assert "mode.match(jarvisHit,fridayHit)" in wake and "pendingLook=detected" in wake
assert "putExtra(WakeJerryActivity.EXTRA_LOOK,look.value)" in wake
assert "WakeMode.overrideLook(intent.getStringExtra(WakeJerryActivity.EXTRA_LOOK))" in pet
assert "putString(CompanionLook.KEY" not in wake and "putString(CompanionLook.KEY" not in pet
print("Dual wake routes the matched phrase to a temporary appearance using one private mic")
