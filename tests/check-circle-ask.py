from pathlib import Path
s = (Path(__file__).resolve().parent.parent / "app/src/main/java/com/jerry/pet/CircleAskActivity.java").read_text()
assert "ImageHold.snapshot(this)" in s and "Intent.ACTION_OPEN_DOCUMENT" in s
assert "new Rect(left,top,right,bottom)" in s and "canvas.clipPath(mask)" in s
assert 'text,"",selected)' in s and "finally{selected.recycle();}" in s
assert s.count("GemmaBrain.ask(") == 1
assert all(k not in s for k in ("LocalChatMedia", "ACTION_SEND", "MediaProjection", "ChatArchive"))
print("Circle & Ask routes only the opted-in crop to the local model, without persistence or sharing.")
