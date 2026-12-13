#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/jerry/pet/VoiceIntent.java app/src/main/java/com/jerry/pet/QuietMic.java app/src/main/java/com/jerry/pet/TapCapture.java tests/VoiceIntentTest.java tests/QuietMicTest.java app/src/main/java/com/jerry/pet/CaptionText.java app/src/main/java/com/jerry/pet/LocalSkills.java tests/TapCaptureTest.java app/src/main/java/com/jerry/pet/VoiceJournal.java tests/PolishTest.java app/src/main/java/com/jerry/pet/TimerBook.java tests/JournalTest.java app/src/main/java/com/jerry/pet/AssistantExtras.java app/src/main/java/com/jerry/pet/LocalDialogue.java tests/TimerBookTest.java app/src/main/java/com/jerry/pet/DotHandoff.java tests/AssistantExtrasTest.java tests/DotHandoffTest.java app/src/main/java/com/jerry/pet/AudioClip.java app/src/main/java/com/jerry/pet/GemmaInput.java tests/GemmaInputTest.java
java -cp "$out" com.jerry.pet.VoiceIntentTest
java -cp "$out" com.jerry.pet.QuietMicTest
java -cp "$out" com.jerry.pet.TapCaptureTest
java -cp "$out" com.jerry.pet.PolishTest
python3 tests/check-mic-boundary.py
java -cp "$out" com.jerry.pet.JournalTest
java -cp "$out" com.jerry.pet.TimerBookTest
java -cp "$out" com.jerry.pet.AssistantExtrasTest
java -cp "$out" com.jerry.pet.DotHandoffTest
java -cp "$out" com.jerry.pet.GemmaInputTest
