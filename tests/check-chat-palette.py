from pathlib import Path
import re

root=Path("app/src/main/java/com/jerry/pet")
s=(root/"ChatPalette.java").read_text()
def rgb(value):
    return [int(value[i:i+2],16)/255 for i in (0,2,4)]
def light(value):
    return sum(w*(c/12.92 if c<=.04045 else ((c+.055)/1.055)**2.4)
               for w,c in zip((.2126,.7152,.0722),rgb(value)))
def ratio(a,b):
    x,y=sorted((light(a),light(b)))
    return (y+.05)/(x+.05)
values=dict(re.findall(r"int (\w+)=0xff([0-9a-f]{6})",s))
accents=re.findall(r"0xff([0-9a-f]{6})",s.split("accent=profile",1)[1])
for bg in ("canvas","surface","raised"):
    for value in (values["text"],values["muted"],*accents):
        assert ratio(value,values[bg])>=4.5
for value in accents:
    assert ratio(values["ink"],value)>=4.5
for name in ("MainActivity.java","SectionNav.java","MiniChat.java","ToolkitActivity.java"):
    assert "ChatPalette.of(" in (root/name).read_text()
print("Shared chat palette: body, secondary, and both profile accents meet 4.5:1")
