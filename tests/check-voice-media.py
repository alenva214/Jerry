"""Guard original microphone clip consent, boundaries and input ownership."""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
java = root / "app/src/main/java/com/jerry/pet"
voice = (java / "VoiceLoop.java").read_text()
mic = (java / "MicSessionService.java").read_text()
assert mic.index("overlay.wantsMic(token)") < mic.index("LocalChatMedia.enabled(this)?PetService.activeChatId()")
assert "getStringExtra(" not in mic and mic.count("new VoiceLoop(") == 1
assert "String thread=LocalChatMedia.enabled(this)?PetService.activeChatId():null;" in mic
assert "if(mediaThread!=null)original=new short[command.length]" in voice
assert voice.index("System.arraycopy(pcm,0,original,used,n)") < voice.index("frontEnd.read(pcm,chunk)")
assert voice.index("releaseRecording();", voice.index("while(!cancelled()")) < voice.index("LocalChatMedia.saveVoice") < voice.index("GemmaBrain.transcribe")
assert "if(!announced){events.phrase(\"\");return;}" in voice
assert "LocalChatMedia.enabled(context)" in voice
assert "saveVoice(context,mediaThread,mediaTurn,original,used,rate)" in voice
assert "Arrays.fill(original,(short)0)" in voice and "Arrays.fill(pcm,(short)0)" in voice
assert "static final int MAX_SECONDS=28" in voice
for src in java.glob("*.java"):
    if src.name != "VoiceLoop.java":
        assert "LocalChatMedia.saveVoice(" not in src.read_text(), src.name
print("Original voice media: opt-in authorized chat, raw bounded capture, no wake recording, memory cleanup")
