from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/com/jerry/pet'
pet=(p/'PetService.java').read_text()
orbit=(p/'OrbRoutines.java').read_text()
markup=(p/'FloatingMarkup.java').read_text()
manifest=p.parents[3]/'AndroidManifest.xml'
share=(p/'SharedImageActivity.java').read_text()
assert 'button("Capture & mark screen",markScreen)' in orbit
assert 'pet.openSharedMarkup(expectedThread,pending)' in share and '!expectedChat.equals(overlayChat)' in pet
assert 'if(mark){openFloatingMarkup(result);return;}' in pet
assert 'captureMediaTurn=goal==null&&!mark&&LocalChatMedia.enabled(this)' in pet
assert 'Objects.equals(chat,overlayChat)' in pet and 'miniChat.showInline(panel)' in pet
assert 'button(this,"Save a copy",this::saveCopy)' in markup and 'IS_PENDING,1' in markup
assert 'ACTION_VIEW' not in markup and 'http' not in markup.split('package com.jerry.pet;',1)[1]
assert 'android.permission.WRITE_EXTERNAL_STORAGE' not in manifest.read_text()
print('Floating markup: same-chat action, transient capture, explicit local PNG export')

assert 'if(ImageHold.hasImage(c))' in orbit and 'Remove current image' in orbit
clear=pet[pet.index('private boolean clearCurrentImage()'):pet.index('private void markCurrentScreenshot()')]
assert 'ImageHold.clear(PetService.this)' in clear and 'thinking' in clear and 'capturingScreen' in clear
assert 'LocalChatMedia' not in clear and 'ChatArchive' not in clear
