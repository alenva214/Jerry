#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/jerry/pet/JerryMotion.java app/src/main/java/com/jerry/pet/LipTrack.java app/src/main/java/com/jerry/pet/MoveTarget.java app/src/main/java/com/jerry/pet/AppMatch.java app/src/main/java/com/jerry/pet/VoiceJournal.java app/src/main/java/com/jerry/pet/VoiceIntent.java app/src/main/java/com/jerry/pet/OrbMesh.java tests/OrbMeshTest.java tests/JerryMotionTest.java tests/CharacterControlTest.java
java -cp "$out" com.jerry.pet.JerryMotionTest
java -cp "$out" com.jerry.pet.CharacterControlTest
java -cp "$out" com.jerry.pet.OrbMeshTest
