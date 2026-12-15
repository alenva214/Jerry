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
assert 'button("Run reviewed workflow"' in orb and 'WorkflowAndroid.execute' in orb and 'reviewed.runConfirmed' in body('WorkflowAndroid')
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

router=body("GraphMessageRouter")
pet=body("PetService")
full=body("ChatActivity")
network=body("OpenRouterCloud")
vault=body("CloudKeyVault")
assert '.addConditionalEdges(' in router and 'if(hasImage)' in router
assert 'GraphMessageRouter.pick(raw' in pet and 'GraphMessageRouter.pick(raw' in full
assert 'handle(text);' in pet and 'try{handle(raw);}' in pet
assert 'askCloud(raw,route.cloudText' in pet and 'sendCloud(raw,decision.cloudText)' in full
assert 'Enable automatic free cloud replies?' in body('MainActivity')
assert 'OpenRouterCloud.send(CloudKeyVault.load(scope),exactText,false)' in pet
assert 'setInstanceFollowRedirects(false)' in network and 'x-goog-api-key' not in network
assert 'openrouter.ai/api/v1/chat/completions' in network
assert 'getNoBackupFilesDir()' in vault and 'AES/GCM/NoPadding' in vault
assert 'setSaveEnabled(false)' in body("MainActivity") and 'FLAG_SECURE' in body("MainActivity")
print("Cloud boundary: opt-in current text, fixed TLS endpoint, encrypted local vault")
assert 'connection.setRequestProperty("Authorization","Bearer "+key)' in network
assert 'openrouter-key-' in vault and 'openrouter/free' in body('OpenRouterCatalog')
assert 'put("prompt",0).put("completion",0).put("request",0)' in network
assert 'put("allow_fallbacks",false)' in network
assert "api.groq.com" not in network and "generativelanguage.googleapis.com" not in network
assert not (src/"CloudGemini.java").exists()
print("Only OpenRouter Free; zero-price limits, no cloud fallback")

# Removing a saved routine is inline, explicitly confirmed, keyed by ID, and does not stop timers.
remove_view=orb.split("private void confirmRemove",1)[1].split("private EditText",1)[0]
remove_store=body("RoutineStore").split("String remove",1)[1].split("String save",1)[0]
assert 'button("Keep routine"' in remove_view and 'button("Remove routine"' in remove_view
assert "store.remove(r.id)" in remove_view and "routines.remove(r.id)" in body("RoutineActivity")
assert "row.id.equals(id)" in remove_store and "RoutineShortcutActivity.disable(context,id)" in remove_store
assert "TimerBell" not in remove_view+remove_store
assert "chat.showInline(page)" in remove_view
print("Orb routine removal: confirm, scope by ID, preserve running timers")

consult=body("CompanionConsultation")
assert "CompanionConsultation.reply(scope,question,earlier,image" in pet
assert "CompanionConsultation.reply(app,question,earlier,attached" in full
assert 'if(image!=null||PocketTools.parse(question)!=null||PocketTools.translationCommand(question))return GemmaBrain.ask(' in consult
assert 'ProfileScope.prefs(scope).getBoolean(CloudKeyVault.AUTOMATIC,false)' in consult
assert 'OpenRouterCloud.send(CloudKeyVault.load(scope),text,false)' in consult
assert 'lock!=null&&!lock.isKeyguardLocked()' in consult
assert 'GemmaBrain.withDraft(scope,question,history,draft,external)' in consult
assert "Collections.emptyList(),rules" in gemma
print("Agent entry points: pinned profile, opt-in, image-local, exact text, advice returns to Gemma")

assert "CompanionPrompts.capabilities(cloudEligible)" in gemma
assert "decide.get(allowed.getAsBoolean())" in body("GraphConsultation")

copy_view=orb.split("private void copyRoutine",1)[1].split("private void edit",1)[0]
assert 'button("Copy as new routine",()->copyRoutine(r))' in orb
assert 'edit(null,"",source.checklist,source.minutes,source.volume,source.target,source)' in copy_view
assert 'source==null?this::library:()->preview(source)' in orb
assert 'previous==null?UUID.randomUUID().toString():previous.id' in orb
assert 'previous==null?title:previous.timerLabel' in orb
assert 'store.save(draft,previous!=null)' in orb
assert 'RoutineRunner.run' not in copy_view and 'store.save' not in copy_view
print("Orb routine copy: prefilled draft, fresh identity and timer name, no automatic save or run")

call_panel=orb.split("private void call()",1)[1].split("void editWorkflow",1)[0]
call_bridge=pet.split("private boolean openContactReview",1)[1].split("private void handleTyped",1)[0]
assert 'button("Call a contact or number",this::call)' in orb
assert 'button("Review recipient"' in call_panel and 'ContactCommand.parse(' in call_panel
assert 'callReview.test(command)' in call_panel and 'recipient.setSaveEnabled(false)' in call_panel
assert 'panel.enableCallReview(contact->Objects.equals(workflowChat,overlayChat)&&openContactReview(contact))' in pet
assert 'isGuideLocked()' in call_bridge and 'ContactDialActivity.launch(this,contact)' in call_bridge
assert 'ACTION_CALL' not in call_panel+call_bridge and 'archive' not in call_panel+call_bridge
print("Orb call form: validates recipient, reuses native review and has no direct dial or archive")

assert "CompanionConsultation.polishCloud(scope,text,result)" in full
assert "CompanionConsultation.polishCloud(scope,exactText,result)" in pet
assert "[Cloud · " not in full and "[Cloud · " not in pet


pocket=body("PocketTools")
status=body("PhoneStatus")
assert "PocketTools.parse(question)" in gemma
assert 'new Content.Text(tool.text)' in gemma and 'Collections.emptyList(),tool.prompt()' in gemma
assert "if(image==null)return" in gemma
assert "registerReceiver(null" in status and "StatFs" in status and "getCurrentThermalStatus" in status
assert all(w not in status for w in ("OpenRouterCloud", "ACTION_CALL", "SharedPreferences", "sendBroadcast"))
assert "PhoneStatus.read(this)" in pet and "PhoneStatus.read(this)" in full
assert '"Solve or read current image"' in orb and "ImageHold.hasImage(c)" in orb
print("Pocket tools: scoped offline inference and on-demand native telemetry")

gesture=body("AirGestureSession")
panel=body("AirGesturePanel")
toolkit=body("ToolkitActivity")
assert "TYPE_PROXIMITY" in gesture and "TIME_LIMIT_MS=45_000" in gesture
assert 'isKeyguardLocked()' in gesture and 'isInteractive()' in gesture
assert 'stop(); // Disarm before any effect' in gesture and 'unregisterListener(this)' in gesture
assert 'onDetachedFromWindow(){stop();' in panel and 'isAttachedToWindow()&&isShown()' in panel
assert 'gestures.stop();super.onPause()' in toolkit
assert 'ACTION_CREATE_DOCUMENT' in toolkit and '"content".equals(destination.getScheme())' in toolkit
assert "GemmaBrain.ask(ProfileScope.pin(this)" in toolkit and "ProfileScope.Owner" in toolkit
assert 'AirGesturePanel(c,workflowLive,screenshot)' in orb and 'requestScreen' in pet
assert all(w not in gesture+panel for w in ("AudioRecord", "Camera2", "ACTION_CALL", "ScreenCaptureService", "OpenRouter"))
print("Toolbox: visible one-shot sensor, native screen consent, Android file picker and pinned local translation")
translator=body("VoiceTranslateActivity")
home=body("HomeLightActivity")
net=body("ToolTransport")
watch=body("MotionWatchActivity")
manifest=Path("app/src/main/AndroidManifest.xml").read_text()
assert 'new VoiceLoop(context,null,null' in translator and 'if(!voice.isNetworkConnectionRequired()' in translator
assert 'onPause(){foreground=false;clear(' in translator and 'GemmaBrain.ask(context,request,"",null)' in translator
assert 'setPositiveButton("Send request"' in home and 'FLAG_SECURE' in home
assert 'setInstanceFollowRedirects(false)' in net and '"https".equals(uri.getScheme())' in net
assert 'TYPE_ACCELEROMETER' in watch and 'unregisterListener(this)' in watch
assert all(word not in watch for word in ('MediaProjection','Camera','Telegram','HttpURLConnection'))
for activity in ('NativeDocumentActivity','LocalUsageActivity','ExpenseActivity','IntakeInboxActivity','VoiceTranslateActivity','MotionWatchActivity','PublicInfoActivity','HomeLightActivity'):
    assert 'android:name=".{}" android:exported="false"'.format(activity) in manifest
    assert activity+'.launch(' in orb and activity+'.launch(' in body('ToolkitActivity')
print("9.0 tools: private activities, dual entrypoints, no recorded translation or silent motion capture")
