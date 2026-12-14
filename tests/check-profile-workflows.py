from pathlib import Path
src=Path("app/src/main/java/com/jerry/pet")
def body(name): return (src/(name+".java")).read_text()
scope=body("ProfileScope")
assert "new BoundContext(c.getApplicationContext(),look)" in scope
assert "of(c).storageName(name)" in scope
assert 'look.storageName("assistant-chats.db")' in body("ChatArchive")
assert 'ProfileScope.of(c).storageName("chat-originals")' in body("LocalChatMedia")
assert 'look==CompanionLook.JARVIS?53:52' in body("TimerBell")
assert 'ProfileScope.pin(this)' in body("ChatActivity")
assert 'look=overlay.profile()' in body("MicSessionService")
assert 'ProfileScope.prefs(context,"jarvis_routines")' in body("RoutineStore")
orb=body("OrbRoutines")
assert 'button("Run reviewed workflow"' in orb and 'reviewed.runConfirmed' in orb
assert 'BoundedWorkflow.draft' in orb and 'workflowPlanner.accept' in orb
assert 'params.y=y;' in body("PetService") and 'travelPose=pause?Pose.SHY:Pose.WALK' in body("PetService")
print("Separate data stores, pinned scope, reviewed workflow and straight Friday arrival")
gemma=body("GemmaBrain")
assert 'ToolKt.tool(proposal)' in gemma and 'getToolCalls()' in gemma
assert 'new SamplerConfig(1,1.0,0.1,42),false' in gemma
assert 'execute(String ignored){throw new UnsupportedOperationException' in gemma
assert 'runConfirmed' not in gemma
assert 'CompanionPrompts.chat(ProfileScope.of(c))' in gemma
assert 'CompanionPrompts.planner(ProfileScope.of(c))' in gemma
assert 'new ConversationConfig(instructions,Collections.emptyList(),tools' in gemma

engine=body("GraphWorkflowEngine")
assert "new StateGraph<AgentState>" in engine and ".addConditionalEdges(" in engine and "graph.invoke(" in engine
assert 'CompileConfig.builder().recursionLimit(20)' in engine and 'cancelled.getAsBoolean()' in engine
assert 'org.bsc.langgraph4j:langgraph4j-core:1.8.24' in Path("app/build.gradle").read_text()
