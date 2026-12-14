"""Exercise Android-independent screenshot sizing and inspect capture lifecycle boundaries."""
from pathlib import Path
import subprocess
import tempfile

root = Path(__file__).resolve().parent.parent
app = root / "app/src/main/java/com/jerry/pet"
one = (app / "OneShotScreen.java").read_text()
service = (app / "ScreenCaptureService.java").read_text()
assert one.count("projection.createVirtualDisplay(") == 1
assert "onCapturedContentResize" in one and "display.resize(" in one
assert "onCapturedContentVisibilityChanged" in one and "!regionReady||!regionVisible" in one
assert "keepOriginal&&fitsOriginal" in one and "canSave&&hasVisiblePixels(source)" in one
assert "CaptureDimensions.choose(source.getWidth(),source.getHeight(),false)" in one
assert "Objects.equals(requestedThread,PetService.activeChatId())" in service
assert "requestedThread!=null&&LocalChatMedia.enabled(this)" in service
assert "pet.isScreenRequest(request)" in service
assert "finally{original.recycle();}" in service
assert "if(LocalChatMedia.enabled(application))LocalChatMedia.saveScreenshot(application,thread,turn,original);" in service
geometry = one[one.index("final class CaptureDimensions {"):]
body = """
public class CaptureSizeTest {
    static void expect(int inX,int inY,boolean keep,int outX,int outY,boolean original){
        CaptureDimensions out=CaptureDimensions.choose(inX,inY,keep);
        if(out.width!=outX||out.height!=outY||out.original!=original)
            throw new AssertionError(inX+"x"+inY+": "+out.width+"x"+out.height+", "+out.original);
    }
    public static void main(String[] args){
        expect(1080,2400,true,1080,2400,true);
        expect(1080,2400,false,576,1280,false);
        expect(3840,2160,true,3840,2160,true);
        expect(2160,3840,true,2160,3840,true);
        expect(900,430,true,900,430,true);
        expect(900,430,false,900,430,false);
        expect(4096,4096,true,1280,1280,false);
        expect(9000,4500,true,1280,640,false);
        expect(5000,1000,true,1280,256,false);
        expect(1,1,true,1,1,true);
        try{CaptureDimensions.choose(0,400,true);throw new AssertionError("invalid");}
        catch(IllegalArgumentException expected){}
        System.out.println("Capture geometry: unscaled eligible source, 4K, cap, portrait/landscape, vision and invalid inputs passed");
    }
}
"""
with tempfile.TemporaryDirectory(prefix="jerry-capture-test-") as tmp:
    java = Path(tmp) / "CaptureSizeTest.java"
    java.write_text(body + geometry)
    subprocess.run(["java", str(java)], check=True)
print("Capture lifecycle: single consented display, visible frames, pinned chat, opt-in, off-main save/recycle")
