"""Download and validate one pinned model at build time. The Android app stays offline."""
import hashlib
from pathlib import Path
import subprocess
import sys

SHA256 = "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498"
SIZE = 41_205_931
URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"


def verified(path):
    if not path.is_file() or path.stat().st_size != SIZE:
        return False
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest() == SHA256


def main():
    target = Path(sys.argv[1]) / "voice" / "wake" / "friday-vosk.zip"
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
            raise RuntimeError("Friday wake model size or SHA-256 mismatch")
        part.replace(target)
    finally:
        part.unlink(missing_ok=True)


if __name__ == "__main__":
    main()
