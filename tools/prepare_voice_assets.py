"""Fetch pinned upstream assets at build time. Runtime listening is offline."""
import hashlib
import pathlib
import shutil
import subprocess
import sys
import tarfile

base = pathlib.Path(sys.argv[1])
base.mkdir(parents=True, exist_ok=True)
cache = base / "downloads"
cache.mkdir(exist_ok=True)
upstream = "https://github.com/k2-fsa/sherpa-onnx/releases/download/"
files = {
    "sherpa.aar": ("v1.12.30/sherpa-onnx-static-link-onnxruntime-1.12.30.aar", "6db012a1f62eb401371253f75366f8ffe8b906b6e11d18ce3f90b8415dcc3fa5"),
    "whisper.tar.bz2": ("asr-models/sherpa-onnx-whisper-tiny.en.tar.bz2", "2bd6cf965c8bb3e068ef9fa2191387ee63a9dfa2a4e37582a8109641c20005dd"),
}
def verified(path, expected):
    if not path.is_file():
        return False
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest() == expected

for name, (url, expected) in files.items():
    path = cache / name
    if not verified(path, expected):
        tmp = cache / (name + ".part")
        subprocess.run(["curl", "-fLsS", "--retry", "3", "--max-time", "220",
                        upstream + url, "-o", str(tmp)], check=True)
        if not verified(tmp, expected):
            raise ValueError("Upstream voice asset checksum mismatch: " + name)
        tmp.replace(path)

shutil.copyfile(cache / "sherpa.aar", base / "sherpa.aar")
shutil.rmtree(base / "assets" / "voice" / "kws", ignore_errors=True)
models = {
    "asr": ("whisper.tar.bz2", {
        "tiny.en-encoder.int8.onnx": "encoder.onnx",
        "tiny.en-decoder.int8.onnx": "decoder.onnx",
        "tiny.en-tokens.txt": "tokens.txt",
    }),
}
for kind, (archive, names) in models.items():
    target = base / "assets" / "voice" / kind
    target.mkdir(parents=True, exist_ok=True)
    seen = set()
    with tarfile.open(cache / archive) as listing:
        for member in listing:
            leaf = pathlib.PurePosixPath(member.name).name
            if leaf not in names or not member.isfile() or leaf in seen:
                continue
            with listing.extractfile(member) as source, (target / names[leaf]).open("wb") as out:
                shutil.copyfileobj(source, out)
            seen.add(leaf)
    if seen != names.keys():
        raise ValueError(f"Archive {archive} is missing expected assets: {names.keys()-seen}")
