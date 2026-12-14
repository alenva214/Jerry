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
assert 'button("Save and preview"' in panel and 'preview(entry);' in panel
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
