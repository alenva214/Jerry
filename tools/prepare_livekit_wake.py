"""Download and validate one pinned model at build time. The Android app stays offline."""
import hashlib
from pathlib import Path
import subprocess
import sys

TAG = "v2.1.4"
SHA256 = "8b554c50809888ac14f67fa21acc3bd85e58f5678ee4f2be5d0041f9a2e62843"
SIZE = 7_406_177
URL = f"https://github.com/livekit/livekit-wakeword/releases/download/{TAG}/hey_jarvis.onnx"


def verified(path):
    if not path.is_file() or path.stat().st_size != SIZE:
        return False
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest() == SHA256


def main():
    target = Path(sys.argv[1]) / "voice" / "wake" / "hey_jarvis.onnx"
    target.parent.mkdir(parents=True, exist_ok=True)
    if verified(target):
        return
    part = target.with_suffix(".part")
    try:
        subprocess.run(
            ["curl", "--fail", "--location", "--silent", "--show-error",
             "--retry", "3", "--max-time", "180", "--output", str(part), URL],
            check=True,
        )
        if not verified(part):
            raise RuntimeError("LiveKit wake model size or SHA-256 mismatch")
        part.replace(target)
    finally:
        part.unlink(missing_ok=True)


if __name__ == "__main__":
    main()
