"""Verify the archive schema with real SQLite and the UI entry-point wiring."""
import json
import re
import sqlite3
from pathlib import Path

sources = Path(__file__).resolve().parents[1] / "app/src/main/java/com/jerry/pet"
archive = (sources / "ChatArchive.java").read_text()
floating = (sources / "PetService.java").read_text()
mini = (sources / "MiniChat.java").read_text()
full = (sources / "ChatActivity.java").read_text()

db = sqlite3.connect(":memory:")
db.execute("PRAGMA foreign_keys=ON")
for stmt in re.findall(r'db\.execSQL\((.*?)\);', archive, re.S):
    db.execute("".join(json.loads(lit) for lit in re.findall(r'"(?:\\.|[^"\\])*"', stmt)))

revision_query = re.search(r'"(SELECT COALESCE\(MAX\(messages.sequence\).*?)"', archive)[1]
messages = lambda thread: db.execute("SELECT user,body FROM messages WHERE chat_id=? ORDER BY sequence", (thread,)).fetchall()
rev = lambda thread: db.execute(revision_query,(thread,)).fetchone()
db.execute("INSERT INTO chats(id,title,overlay,created,updated) VALUES ('awake','Floating',1,1,1)")
assert rev("awake") == (0,)
turns = [(1, "Spoken question"), (0, "Spoken answer"), (1, "Mini chat follow-up"),
         (0, "Typed answer"), (1, "Describe this screenshot."), (0, "Screenshot description"),
         (1, "Full chat follow-up"), (0, "Full chat answer")]
for index, (sender, body) in enumerate(turns, start=1):
    db.execute("INSERT INTO messages(chat_id,user,body) VALUES ('awake',?,?)", (sender,body))
    assert rev("awake") == (index,)
db.execute("UPDATE chats SET ended=2 WHERE id='awake' AND overlay=1 AND ended=0")
db.execute("INSERT INTO chats(id,title,overlay,created,updated) VALUES ('next','Floating',1,3,3)")
assert messages("awake")==turns and messages("next")==[] and rev("next")== (0,)
db.execute("DELETE FROM chats WHERE id='awake'")
assert not messages("awake") and rev("awake") is None

assert "else handle(text);" in floating and "try{handle(raw);}" in floating
assert 'archiveRequest("Describe this screenshot.");' in floating
assert "archiveRequest(raw);" in floating and "archive(overlayChat,false,message);" in floating
assert "ChatArchive.context(this,overlayChat)" in floating
assert "miniChat.sync(ChatArchive.read(this,overlayChat))" in floating
assert "openFull.run()" in mini and "ChatActivity.launch(this,overlayChat)" in floating
assert "requested=PetService.activeChatId()" in full
assert "ChatArchive.append(app,thread,false,answer.trim())" in full
assert "if(!picked&&isLive())attached=ImageHold.snapshot();" in full
assert "ImageHold.clear();try{ChatArchive.end(this,id);}" in floating
assert "ChatArchive.revision" in full and "fullChatBusy()" in floating
print("Chat session: shared chronological text, live revisions, no next-session leakage, cascade deletion")
