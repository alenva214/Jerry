#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/com/jerry/pet/VoiceIntent.java app/src/main/java/com/jerry/pet/QuietMic.java app/src/main/java/com/jerry/pet/TapCapture.java tests/VoiceIntentTest.java tests/QuietMicTest.java app/src/main/java/com/jerry/pet/CaptionText.java app/src/main/java/com/jerry/pet/LocalSkills.java tests/TapCaptureTest.java app/src/main/java/com/jerry/pet/VoiceJournal.java tests/PolishTest.java app/src/main/java/com/jerry/pet/TimerBook.java tests/JournalTest.java app/src/main/java/com/jerry/pet/AssistantExtras.java app/src/main/java/com/jerry/pet/LocalDialogue.java tests/TimerBookTest.java app/src/main/java/com/jerry/pet/DotHandoff.java tests/AssistantExtrasTest.java tests/DotHandoffTest.java app/src/main/java/com/jerry/pet/AudioClip.java app/src/main/java/com/jerry/pet/GemmaInput.java tests/GemmaInputTest.java app/src/main/java/com/jerry/pet/PetGesture.java tests/PetGestureTest.java app/src/main/java/com/jerry/pet/DeviceCommand.java tests/DeviceCommandTest.java app/src/main/java/com/jerry/pet/ChatDock.java tests/ChatDockTest.java app/src/main/java/com/jerry/pet/ContactCommand.java tests/ContactCommandTest.java app/src/main/java/com/jerry/pet/TapPoint.java tests/TapPointTest.java app/src/main/java/com/jerry/pet/ChatHistoryText.java tests/ChatHistoryTextTest.java app/src/main/java/com/jerry/pet/SharedImagePolicy.java tests/SharedImagePolicyTest.java app/src/main/java/com/jerry/pet/LiveKitWakeGate.java tests/LiveKitWakeGateTest.java app/src/main/java/com/jerry/pet/WakeLatch.java tests/WakeLatchTest.java app/src/main/java/com/jerry/pet/RawChatWav.java tests/RawChatWavTest.java app/src/main/java/com/jerry/pet/LauncherWake.java tests/LauncherWakeTest.java app/src/main/java/com/jerry/pet/GuideTarget.java tests/GuideTargetTest.java app/src/main/java/com/jerry/pet/MemoryCommand.java tests/MemoryCommandTest.java app/src/main/java/com/jerry/pet/RoutineSpec.java tests/RoutineSpecTest.java app/src/main/java/com/jerry/pet/DirectCallPolicy.java tests/DirectCallPolicyTest.java app/src/main/java/com/jerry/pet/SharedText.java tests/SharedTextTest.java app/src/main/java/com/jerry/pet/NativeClockCommand.java tests/NativeClockCommandTest.java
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
java -cp "$out" com.jerry.pet.PetGestureTest
java -cp "$out" com.jerry.pet.DeviceCommandTest
java -cp "$out" com.jerry.pet.ChatDockTest
java -cp "$out" com.jerry.pet.ContactCommandTest
java -cp "$out" com.jerry.pet.TapPointTest
java -cp "$out" com.jerry.pet.ChatHistoryTextTest

python3 tests/check-chat-session.py
java -cp "$out" com.jerry.pet.SharedImagePolicyTest
java -cp "$out" com.jerry.pet.LiveKitWakeGateTest
java -cp "$out" com.jerry.pet.WakeLatchTest
java -cp "$out" com.jerry.pet.RawChatWavTest
python3 tests/check-voice-media.py
python3 tests/check-chat-media.py
python3 tests/check-screenshot-capture.py
java -cp "$out" com.jerry.pet.LauncherWakeTest
java -cp "$out" com.jerry.pet.GuideTargetTest
python3 tests/check-screen-guide.py
java -cp "$out" com.jerry.pet.MemoryCommandTest
java -cp "$out" com.jerry.pet.RoutineSpecTest
java -cp "$out" com.jerry.pet.DirectCallPolicyTest
python3 tests/check-circle-ask.py
java -cp "$out" com.jerry.pet.SharedTextTest
java -cp "$out" com.jerry.pet.NativeClockCommandTest
python3 tests/check-android-entrypoints.py

python3 tests/check-emo-screen-frame.py
python3 tests/check-floating-markup.py

javac -d "$out" app/src/main/java/com/jerry/pet/FridayPhrase.java tests/FridayPhraseTest.java
java -cp "$out" com.jerry.pet.FridayPhraseTest

javac -d "$out" app/src/main/java/com/jerry/pet/CompanionLook.java app/src/main/java/com/jerry/pet/WakeMode.java tests/WakeModeTest.java
java -cp "$out" com.jerry.pet.WakeModeTest

sh tests/run-workflow-tests.sh

javac -cp "$out" -d "$out" app/src/main/java/com/jerry/pet/CompanionPrompts.java tests/CompanionPromptsTest.java
java -cp "$out" com.jerry.pet.CompanionPromptsTest
python3 tests/check-camera-ask.py
curl -fsSL --retry 3 --retry-delay 2 https://repo.maven.apache.org/maven2/org/commonmark/commonmark/0.30.0/commonmark-0.30.0.jar -o "$out/commonmark.jar"
printf '%s  %s\n' '090f0a758ac2f4f51aa86dff9dff0fdf7403666d0efd29f59886dc8e8b1eac53' "$out/commonmark.jar" | sha256sum -c -
javac -cp "$out/commonmark.jar" -d "$out" app/src/main/java/com/jerry/pet/ChatSpeech.java tests/ChatSpeechTest.java
java -cp "$out:$out/commonmark.jar" com.jerry.pet.ChatSpeechTest

python3 tests/check-chat-palette.py
python3 tests/check-v10-history.py
python3 tests/check-v11-adaptations.py
python3 tests/check-v11-1-agent.py

python3 tests/check-orb-routine-draft.py

python3 tests/check-v12-android-preview.py
javac -d "$out" app/src/main/java/com/jerry/pet/AgentActivitySummary.java tests/AgentActivitySummaryTest.java
java -cp "$out" com.jerry.pet.AgentActivitySummaryTest
javac -d "$out" app/src/main/java/com/jerry/pet/AgentActionApproval.java tests/AgentActionApprovalTest.java
java -cp "$out" com.jerry.pet.AgentActionApprovalTest
javac -d "$out" app/src/main/java/com/jerry/pet/AgentScreenRequest.java tests/AgentScreenRequestTest.java
java -cp "$out" com.jerry.pet.AgentScreenRequestTest

javac -d "$out" app/src/main/java/com/jerry/pet/AgentActivitySummary.java app/src/main/java/com/jerry/pet/AgentDeviceClock.java tests/AgentDeviceClockTest.java
java -cp "$out" com.jerry.pet.AgentDeviceClockTest
javac -d "$out" app/src/main/java/com/jerry/pet/AgentArithmetic.java tests/AgentArithmeticTest.java
java -cp "$out" com.jerry.pet.AgentArithmeticTest
