from pathlib import Path

src = Path(__file__).resolve().parents[1] / "app/src/main/java/com/jerry/pet"
render = (src / "ChatMarkdown.java").read_text()
full = (src / "ChatActivity.java").read_text()
mini = (src / "MiniChat.java").read_text()
assert all(t in render for t in ("HEADING", "LIST", "FENCE", "StyleSpan", "TypefaceSpan"))
assert "if(!item.user)ChatMarkdown.apply(body,item.text);" in full
assert "if(!line.user)ChatMarkdown.apply(bubble,line.value);" in mini
assert "messageActions(item.text)" in full
assert "setAutoLinkMask(0)" in render and "setLinksClickable(false)" in render
for forbidden in ("WebView", "Html.fromHtml", "URLSpan", "Linkify", "Intent"):
    assert forbidden not in render
print("Native Markdown: bounded renderer, assistant bubbles only, raw copy, inert HTML and URLs")
