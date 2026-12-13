#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/jerry/pet/AudioClip.java tests/AudioClipTest.java
java -cp "$out" com.jerry.pet.AudioClipTest
