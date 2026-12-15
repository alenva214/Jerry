from pathlib import Path
from xml.etree import ElementTree as ET

root=Path(__file__).resolve().parents[1]
java=root/'app/src/main/java/com/jerry/pet'
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
a='{http://schemas.android.com/apk/res/android}'
activities={x.get(a+'name'):x for x in manifest.find('application').findall('activity')}
assert activities['.RoutineActivity'].get(a+'exported')=='false'
assert activities['.NativeClockActivity'].get(a+'exported')=='false'
assert activities['.RoutineShortcutActivity'].get(a+'exported')=='true'
share=activities['.ShareTextActivity']
assert share.find('intent-filter/action').get(a+'name')=='android.intent.action.SEND'
assert share.find('intent-filter/data').get(a+'mimeType')=='text/plain'
clock=(java/'NativeClockActivity.java').read_text()
assert 'ApplicationInfo.FLAG_SYSTEM' in clock and 'setPackage(name)' in clock
assert clock.count('EXTRA_SKIP_UI,false')==2 and 'Continue to Clock' in clock
review=(java/'ShareTextActivity.java').read_text()
assert 'FLAG_SECURE' in review and 'button(box,"Summarize offline",this::summarize)' in review
assert 'Uri.encode(value)' in review and 'setPositiveButton(map?' in review
launcher=(java/'RoutineShortcutActivity.java').read_text()
assert 'manager.requestPinShortcut' in launcher and 'manager.disableShortcuts' in launcher
assert 'RoutineSpec.validId(id)' in launcher and 'RoutineActivity.class' in launcher
assert 'placeCall' not in launcher+clock+review and 'ACTION_SENDTO' not in launcher+clock+review
print('Android entry points: private Clock, reviewed native actions, bounded text, pinned launcher review')
overlay=(java/'PetService.java').read_text()
assert 'openOrbTools(routine,false)' in overlay and 'RoutineActivity.launch(this,routine)' not in overlay
assert 'cmd.equals("take a screenshot")' in overlay and 'AttachmentActivity.class' in overlay
panel=(java/'OrbRoutines.java').read_text()
assert 'button("Preview changes"' in panel and 'reviewDraft(entry,previous,source);' in panel
assert panel.count('RoutineRunner.run(c,r)')==1
assert 'button("Run routine",()->{' in panel and 'button("Capture & describe screen",screenshot)' in panel
assert 'new RoutineStore(this)' in (java/'RoutineActivity.java').read_text() and 'new RoutineStore(c)' in panel
print('Orb entry points: inline teach, shared storage, explicit run review, consented screenshot')

settings=(java/'MainActivity.java').read_text()
assistant_route=settings.split('private void chooseAssistantShortcut(){',1)[1].split(' @Override',1)[0]
assert 'createRequestRoleIntent' not in assistant_route
assert assistant_route.index('ACTION_VOICE_INPUT_SETTINGS')<assistant_route.index('ACTION_MANAGE_DEFAULT_APPS_SETTINGS')<assistant_route.index('ACTION_SETTINGS')
assert 'startActivity(new Intent(action))' in assistant_route and 'ActivityNotFoundException|SecurityException' in assistant_route
assert 'Open digital assistant settings' in settings
print('Default assistant: public settings route, OEM fallbacks, no automatic role change')

runner=(java/'RoutineRunner.java').read_text()
assert runner.index('if(r.phoneTimer()){')<runner.index('if(r.jarvisTimer()){')
assert 'NativeClockActivity.routineTimer(c,r.minutes)' in runner and 'No timer was requested' in runner
assert 'sendToClock(timerRequest(minutes*60))' in clock and 'AlarmClock.ACTION_SET_TIMER' in clock
assert 'if(r.jarvisTimer())button("Stop Friday timer"' in panel
print('Routine timer: Phone Clock receives duration; no duplicate Jarvis timer or false Clock confirmation')

assert 'DeviceControls.run(c,"Set media volume to "' in runner
assert 'button("Study sprint · Checklist + 25 min"' in panel and 'button("Quiet work · Media + phone settings"' in panel
assert 'j.optInt("volume",-1)' in (java/'RoutineStore.java').read_text()
print("Routine workshop: no auto-run templates, reviewed media, existing routine compatibility")

assert 'new EmoArt()' in settings and 'new EmoArt()' in overlay
assert 'animateCompanion(sx,sy,tx,ty,false)' in overlay and 'animateCompanion(x,y,endX,y,true)' in overlay
assert 'Test “Hey Friday” for 5 minutes' in settings and 'Test legacy “Hey Jarvis”' in settings
assert 'com.jerry.pet' in (root/'app/build.gradle').read_text()
assert (root/'app/src/main/res/drawable/ic_emo.xml').is_file()
voice=(java/'DeviceVoice.java').read_text()
assert 'setPitch(1.28f)' in voice and 'setSpeechRate(1.04f)' in voice
print('Friday brand, walking in/out, new launcher artwork, preserved package, and truthful legacy phrase')

assert manifest.find("application").get(a+"label")=="Friday"
assert any(e.get(a+"label")=="Wake Friday" for e in manifest.findall("./application/service"))
assert '<string name="shortcut_wake">Wake Friday</string>' in (root/'app/src/main/res/values/launcher_strings.xml').read_text()
assert 'voice/wake/hey_jarvis.onnx' in (java/'HeyJarvisService.java').read_text()
assert 'open friday app settings' in (java/'DeviceCommand.java').read_text() and 'bye friday' in overlay

assert 'CompanionLook.KEY,next.value' in settings
assert 'if(visible&&!walking)mouse.setLook(selectedLook())' in overlay
assert 'if(look==CompanionLook.JARVIS)' in overlay
assert 'core.drawEnergy(c,getWidth(),getHeight(),now,current,direction,speech,reduced())' in overlay
assert 'animateOrbLifecycle(true,ty)' in overlay and 'animateOrbLifecycle(false,params.y)' in overlay
print("Look switch: shared overlay, appearance-only preference, retained walking and orb ignition")
