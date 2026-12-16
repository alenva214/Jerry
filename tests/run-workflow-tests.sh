#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
maven=https://maven-central.storage-download.googleapis.com/maven2
fetch(){
  curl -fsSL --retry 3 --max-time 45 "$maven/$1" -o "$out/$2"
  printf '%s  %s\n' "$3" "$out/$2" | sha256sum -c -
}
fetch org/bsc/langgraph4j/langgraph4j-core/1.8.24/langgraph4j-core-1.8.24.jar graph.jar 9cbe772b840fbd12c59ee9b4971a6b685fdb01d4983161f3601e3338256fd195
fetch org/bsc/async/async-generator/4.3.1/async-generator-4.3.1.jar async.jar 59561296ca50b1717697f1182f70c787993c295bb31ec4c5a189769edc8cd70b
fetch org/slf4j/slf4j-api/2.0.9/slf4j-api-2.0.9.jar slf4j.jar 0818930dc8d7debb403204611691da58e49d42c50b6ffcfdce02dadb7c3c2b6c
fetch org/json/json/20240303/json-20240303.jar json.jar 3cf6cd6892e32e2b4c1c39e0f52f5248a2f5b37646fdfbb79a66b46b618414ed
cp="$out/graph.jar:$out/async.jar:$out/slf4j.jar:$out/json.jar:$out"
javac -cp "$cp" -d "$out" app/src/main/java/com/jerry/pet/BoundedWorkflow.java app/src/main/java/com/jerry/pet/GraphWorkflowEngine.java \
 app/src/main/java/com/jerry/pet/WorkflowProposal.java tests/BoundedWorkflowTest.java tests/WorkflowProposalTest.java \
 app/src/main/java/com/jerry/pet/MessageRoute.java app/src/main/java/com/jerry/pet/GraphMessageRouter.java \
 app/src/main/java/com/jerry/pet/OpenRouterCatalog.java app/src/main/java/com/jerry/pet/OpenRouterCloud.java \
 tests/MessageRouteTest.java tests/GraphMessageRouterTest.java tests/OpenRouterCloudTest.java tests/OpenRouterCatalogTest.java \
 app/src/main/java/com/jerry/pet/GraphConsultation.java tests/GraphConsultationTest.java
java -cp "$cp" com.jerry.pet.BoundedWorkflowTest
java -cp "$cp" com.jerry.pet.WorkflowProposalTest
java -cp "$cp" com.jerry.pet.MessageRouteTest
java -cp "$cp" com.jerry.pet.GraphMessageRouterTest
java -cp "$cp" com.jerry.pet.GraphConsultationTest
python3 tests/check-profile-workflows.py

java -cp "$cp" com.jerry.pet.OpenRouterCloudTest
java -cp "$cp" com.jerry.pet.OpenRouterCatalogTest

javac -cp "$cp" -d "$out" app/src/main/java/com/jerry/pet/PocketTools.java tests/PocketToolsTest.java
java -cp "$cp" com.jerry.pet.PocketToolsTest

javac -cp "$cp" -d "$out" app/src/main/java/com/jerry/pet/AirGestureGate.java tests/AirGestureGateTest.java
java -cp "$cp" com.jerry.pet.AirGestureGateTest

javac -cp "$cp" -d "$out" \
 app/src/main/java/com/jerry/pet/NativeTextDocument.java tests/NativeTextDocumentTest.java \
 app/src/main/java/com/jerry/pet/ExpenseAmount.java app/src/main/java/com/jerry/pet/IntakeDraft.java tests/LedgerIntakeTest.java \
 app/src/main/java/com/jerry/pet/VoiceTranslation.java tests/VoiceTranslationTest.java \
 app/src/main/java/com/jerry/pet/HomeLightRequest.java app/src/main/java/com/jerry/pet/ToolTransport.java tests/HomeLightRequestTest.java
for test in NativeTextDocumentTest LedgerIntakeTest VoiceTranslationTest HomeLightRequestTest; do
 java -cp "$cp" "com.jerry.pet.$test"
done
python3 tests/check-chat-markdown.py

javac -cp "$cp" -d "$out" app/src/main/java/com/jerry/pet/BrainDump.java tests/BrainDumpTest.java
java -cp "$cp" com.jerry.pet.BrainDumpTest
javac -d "$out" app/src/main/java/com/jerry/pet/WorkflowVolume.java tests/WorkflowVolumeTest.java
java -cp "$out" com.jerry.pet.WorkflowVolumeTest
javac -cp "$cp" -d "$out" app/src/main/java/com/jerry/pet/SearxPreview.java tests/SearxPreviewTest.java
java -cp "$cp" com.jerry.pet.SearxPreviewTest
