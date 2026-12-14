"""Check route and privacy wiring for visual-only screen guidance."""
from pathlib import Path
root = Path(__file__).resolve().parents[1]
code = root / "app/src/main/java/com/jerry/pet"
pet = (code / "PetService.java").read_text()
consent = (code / "AttachmentActivity.java").read_text()
capture = (code / "ScreenCaptureService.java").read_text()
pointer = (code / "GuidePointer.java").read_text()
marker = pet[pet.index("    private boolean showGuideMarker"):pet.index("    boolean acceptSharedImage")]
work = pet[pet.index("    private void findGuideTarget"):pet.index("    private static boolean hasGuideDetails")]
assert "MediaProjectionConfig.createConfigForDefaultDisplay()" in consent
assert "acceptedOwner.screenshotTurn(request)!=null" in capture
assert "captureMediaTurn=goal==null&&!mark&&LocalChatMedia.enabled(this)" in pet
assert "FLAG_NOT_TOUCHABLE" in marker and "mark.alpha=.55f" in marker
assert "windows.addView(arrow,mark)" in marker and "postDelayed(guideExpiry,8_000)" in marker
assert "GemmaBrain.locate" in work and "finally{frame.recycle();}" in work
assert "allowed.contains(x,y)" in work and "isGuideLocked()" in work and "stillFresh" in work
assert "PointTapService" not in marker+work+pointer and "dispatchGesture" not in marker+work+pointer
assert "isGuideScreenRequest" in pet and "ImageHold" not in work
print("Screen guide wiring: system consent, one ephemeral frame, no touch injection, auto-expiring pointer")
