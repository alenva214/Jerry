from pathlib import Path
p = Path(__file__).resolve().parents[1] / 'app/src/main/java/com/jerry/pet'
pet=(p/'PetService.java').read_text()
service=(p/'ScreenCaptureService.java').read_text()
projection=(p/'OneShotScreen.java').read_text()
bridge=(p/'AttachmentActivity.java').read_text()
assert pet.index('mouse.setVisibility(View.INVISIBLE)', pet.index('private void requestScreen')) < pet.index('startActivity(new Intent(this,AttachmentActivity.class)')
assert 'if(capturingScreen||!captions()' in pet and 'mouse.getVisibility()==View.INVISIBLE&&cloud==null&&guidePointer==null' in pet
assert 'isScreenRequest(request)&&!isGuideLocked()' in pet
assert 'if(!finished&&captureIsSafe())' in service and 'this::captureIsSafe,this::complete' in service
assert 'onCapturedContentVisibilityChanged' in projection and '!regionReady||!regionVisible' in projection
assert projection.index('if(!canCapture.getAsBoolean())',projection.index('private void accept(')) < projection.index('source.acquireLatestImage()')
assert 'RESULT_OK&&data!=null' in bridge and bridge.count('createScreenCaptureIntent(')>=1
print('EMO capture: consent, hidden companion, lock/request gating and visible one-shot frame')
