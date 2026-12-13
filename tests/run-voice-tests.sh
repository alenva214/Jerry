#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/jerry/pet/VoiceIntent.java app/src/main/java/com/jerry/pet/QuietMic.java app/src/main/java/com/jerry/pet/TapCapture.java tests/VoiceIntentTest.java tests/QuietMicTest.java tests/TapCaptureTest.java
java -cp "$out" com.jerry.pet.VoiceIntentTest
java -cp "$out" com.jerry.pet.QuietMicTest
java -cp "$out" com.jerry.pet.TapCaptureTest
