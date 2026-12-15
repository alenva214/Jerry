#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/jerry/pet/JerryMotion.java app/src/main/java/com/jerry/pet/LipTrack.java app/src/main/java/com/jerry/pet/MoveTarget.java app/src/main/java/com/jerry/pet/AppMatch.java app/src/main/java/com/jerry/pet/VoiceJournal.java app/src/main/java/com/jerry/pet/VoiceIntent.java app/src/main/java/com/jerry/pet/OrbMesh.java tests/OrbMeshTest.java app/src/main/java/com/jerry/pet/OrbDepth.java tests/OrbDepthTest.java app/src/main/java/com/jerry/pet/IdleTimeout.java tests/IdleTimeoutTest.java app/src/main/java/com/jerry/pet/SpeechPulse.java tests/SpeechPulseTest.java app/src/main/java/com/jerry/pet/OrbLifecycle.java tests/OrbLifecycleTest.java app/src/main/java/com/jerry/pet/EmoEntrance.java tests/EmoEntranceTest.java app/src/main/java/com/jerry/pet/EmoRoute.java tests/EmoRouteTest.java tests/JerryMotionTest.java tests/CharacterControlTest.java
java -cp "$out" com.jerry.pet.JerryMotionTest
java -cp "$out" com.jerry.pet.CharacterControlTest
java -cp "$out" com.jerry.pet.OrbMeshTest
java -cp "$out" com.jerry.pet.IdleTimeoutTest
java -cp "$out" com.jerry.pet.SpeechPulseTest
java -cp "$out" com.jerry.pet.OrbDepthTest

java -cp "$out" com.jerry.pet.OrbLifecycleTest

java -cp "$out" com.jerry.pet.EmoEntranceTest

java -cp "$out" com.jerry.pet.EmoRouteTest
javac -d "$out" app/src/main/java/com/jerry/pet/MarkupGeometry.java tests/MarkupGeometryTest.java
java -cp "$out" com.jerry.pet.MarkupGeometryTest

javac -d "$out" app/src/main/java/com/jerry/pet/CompanionLook.java app/src/main/java/com/jerry/pet/OrbVoiceMotion.java tests/CompanionLookTest.java
java -cp "$out" com.jerry.pet.CompanionLookTest
javac -cp "$out" -d "$out" tests/OrbVoiceStrengthTest.java
java -cp "$out" com.jerry.pet.OrbVoiceStrengthTest

javac -d "$out" app/src/main/java/com/jerry/pet/OrbHalo.java tests/OrbHaloTest.java
java -cp "$out" com.jerry.pet.OrbHaloTest
