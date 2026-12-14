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
