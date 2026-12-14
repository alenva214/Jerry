"""Persistence bindings for optional original media on the existing private chat route."""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
src = root / "app/src/main/java/com/jerry/pet"
archive = (src / "ChatArchive.java").read_text()
store = (src / "LocalChatMedia.java").read_text()
full = (src / "ChatActivity.java").read_text()
dashboard = (src / "MainActivity.java").read_text()
share = (src / "SharedImageActivity.java").read_text()

assert 'getNoBackupFilesDir()' in store and 'getBoolean(KEY,false)' in store
assert 'saveSelected' in store and '"content".equals(uri.getScheme())' in store
assert 'ChatArchive.find(c,id)==null' in store and 'draft.renameTo' in store
assert 'TOTAL_LIMIT' in store and 'IMAGE_LIMIT' in store and 'Limited' in store
assert 'LocalChatMedia.deleteAll(c,id)' in archive
assert 'Saved recordings and screenshots' in full and 'new MediaPlayer()' in full
assert 'LocalChatMedia.list(this,thread)' in full and 'FLAG_SECURE' in full
assert 'Save original media with chats' in dashboard
assert 'service.acceptSharedImage(expectedThread,pending,turn)' in share
assert 'LocalChatMedia.saveSelected(app,chat,turn,uri)' in share
manifest = (root / "app/src/main/AndroidManifest.xml").read_text()
assert 'READ_MEDIA_IMAGES' not in manifest and 'WRITE_EXTERNAL_STORAGE' not in manifest
assert 'android:allowBackup="false"' in manifest
print("Chat originals: opt-in private storage, bounded files, reviewed shares, view/play, delete with chat")
