package com.jerry.pet

import android.app.Activity
import android.app.Instrumentation
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityNodeInfo
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import java.util.function.BooleanSupplier
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.agents.RunConfig
import com.google.adk.kt.models.LlmRequest
import com.google.adk.kt.models.LlmResponse
import com.google.adk.kt.models.Model
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.FunctionCall
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/** Runs the actual Android ADK stack with a simulated controller, never a live model/provider. */
class V12ToolInstrumentation : Instrumentation() {
    private var realGemma = false
    private var visionFixture = false
    private var timerReview = false
    private var pairReview = false
    private var settingsReview = false
    private var bluetoothReview = false
    private var volumeReview = false
    private var screenDecline = false
    private var screenApprove = false
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        realGemma = arguments?.getString("real_gemma") == "1"
        visionFixture = arguments?.getString("vision_fixture") == "1"
        pairReview = arguments?.getString("pair_review") == "1"
        settingsReview = arguments?.getString("settings_review") == "1"
        bluetoothReview = arguments?.getString("bluetooth_review") == "1"
        volumeReview = arguments?.getString("volume_review") == "1"
        timerReview = arguments?.getString("timer_review") == "1"
        screenDecline = arguments?.getString("screen_decline") == "1"
        screenApprove = arguments?.getString("screen_approve") == "1"
        start()
    }
    override fun onStart() {
        val message = Bundle()
        try {
            if (visionFixture) {
                verifyVision()
                message.putString("stream", "\nV12_ANDROID_VISION_COMPLETE\n")
                finish(Activity.RESULT_OK, message)
                return
            }
            if (pairReview) {
                verifyPairReview()
                message.putString("stream", "\nV12_ANDROID_PAIR_REVIEW_COMPLETE\n")
                finish(Activity.RESULT_OK, message)
                return
            }
            if (settingsReview || bluetoothReview) {
                verifySettingsReview(bluetoothReview)
                val marker = if (bluetoothReview) "BLUETOOTH" else "SETTINGS"
                message.putString("stream", "\nV12_ANDROID_${marker}_REVIEW_COMPLETE\n")
                finish(Activity.RESULT_OK, message)
                return
            }
            if (volumeReview) {
                verifyVolumeReview()
                message.putString("stream", "\nV12_ANDROID_VOLUME_REVIEW_COMPLETE\n")
                finish(Activity.RESULT_OK, message)
                return
            }
            if (screenDecline || screenApprove) {
                verifyScreenReview(screenApprove)
                val outcome = if (screenApprove) "APPROVE" else "DECLINE"
                message.putString("stream", "\nV12_ANDROID_SCREEN_${outcome}_COMPLETE\n")
                finish(Activity.RESULT_OK, message)
                return
            }
            if (timerReview) {
                verifyTimerReview()
                message.putString("stream", "\nV12_ANDROID_TIMER_REVIEW_COMPLETE\n")
                finish(Activity.RESULT_OK, message)
                return
            }
            if (realGemma) {
                verifyRealGemma()
                verifyFullChatSurface()
                verifyMiniChatSurface()
                verifyCapturedAudioFixture()
                message.putString("stream", "\nV12_ANDROID_REAL_GEMMA_PASS cloud_enabled=false entry=shared_runner\n")
                finish(Activity.RESULT_OK, message)
                return
            }
            runBlocking { verifyDelegation() }
            message.putString("stream", "\nV12_ANDROID_DELEGATION_PASS simulated_controller_calls=2 verified_specialist_calls=1 cloud_attempts=0\n")
            finish(Activity.RESULT_OK, message)
        } catch (failure: Throwable) {
            message.putString("stream", "\nV12_ANDROID_FIXTURE_FAILED: " + failure.stackTraceToString().take(2600) + "\n")
            finish(Activity.RESULT_CANCELED, message)
        }
    }
    /** Known artificial pixels, no private screen, microphone, external provider or device effects. */
    private fun verifyVision() {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        val previous = AgentAndroidChat.enabled(scope)
        val bitmap = android.graphics.Bitmap.createBitmap(640, 320, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            textSize = 66f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        canvas.drawText("ORCHID 428", 40f, 120f, paint)
        canvas.drawText("PANEL A", 40f, 220f, paint)
        val started = SystemClock.elapsedRealtime()
        AgentAndroidChat.setEnabled(scope, true)
        try {
            val result = AgentAndroidChat.reply(scope, "Read the large words and digits on this picture. Return the exact visible label.",
                "A previous conversation discussed an unrelated number.", BooleanSupplier { true },
                { error("An image turn must not propose a phone effect") },
                { error("An image turn must not start a capture") }, null, bitmap)
            val answer = result.answer.lowercase(java.util.Locale.ROOT)
            val passed = answer.contains("orchid") && answer.contains("428") && result.proposedCalls == 0
            Log.i("V12GemmaFixture", "V12_ANDROID_VISION label_ok=$passed calls=${result.proposedCalls} elapsed_ms=${SystemClock.elapsedRealtime()-started}")
            check(passed) { "Image label not recovered by local ADK multimodal turn" }
        } finally {
            AgentAndroidChat.setEnabled(scope, previous)
            bitmap.recycle()
        }
    }

    // Uses the same entry as voice, mini and full chat; this test does not exercise individual UIs.
    private fun verifyRealGemma() {
        val scope = ProfileScope.pin(targetContext)
        val previous = AgentAndroidChat.enabled(scope)
        check(GemmaModel.installed(scope)) { "Pinned Gemma file missing on the emulator" }
        AgentAndroidChat.setEnabled(scope, true)
        try {
            val mathFlag = AgentActivitySummary.mathOutcome(true)
            val audio = requireNotNull(scope.getSystemService(android.media.AudioManager::class.java))
            val music = android.media.AudioManager.STREAM_MUSIC
            val beforeLevel = audio.getStreamVolume(music)
            val wasMuted = audio.isStreamMute(music)
            val min = audio.getStreamMinVolume(music)
            val max = audio.getStreamMaxVolume(music)
            check(max > min && beforeLevel in min..max)
            val expectedPercent = kotlin.math.floor(0.5 + 100.0 * (beforeLevel - min) / (max - min)).toInt()
            val volumeFlag = AgentActivitySummary.outcome("read_media_volume", true)
            val cases = listOf(
                Triple("greeting", "Hello! Please greet me in one short sentence.", 0),
                Triple("battery", "How much charge does this phone have left right now?", AgentActivitySummary.outcome("get_battery_level", true)),
                Triple("discussion_only", "What is a decimal calculator for? Explain without working anything out.", 0),
                Triple("exact_decimals", "What is 0.142857 plus 0.019843? Give the exact decimal.", mathFlag),
                Triple("paraphrase", "I poured one tenth of a litre and then two tenths more. What is the total in litres as a decimal?", mathFlag),
                Triple("media_volume", "What is the media volume on this phone right now? Report it as a percentage without changing it.", volumeFlag)
            )
            val expected = mapOf("exact_decimals" to "0.1627", "paraphrase" to "0.3")
            val failed = mutableListOf<String>()
            for ((id, prompt, expectedFlags) in cases) {
                val start = SystemClock.elapsedRealtime()
                val history = if (id == "discussion_only") "Earlier request: compute one tenth plus two tenths." else ""
                val reply = AgentAndroidChat.reply(scope, prompt, history, BooleanSupplier { true }, null, null, null)
                val elapsed = SystemClock.elapsedRealtime() - start
                val selected = reply.activityFlags == expectedFlags && ((reply.proposedCalls > 0) == (expectedFlags != 0))
                val answerOk = reply.answer.isNotBlank() && (expected[id]?.let { reply.answer.contains(it) } ?: true) &&
                    (id != "media_volume" || (reply.proposedCalls == 1 &&
                        Regex("""\b${expectedPercent}\s*(?:%|percent\b)""", RegexOption.IGNORE_CASE).containsMatchIn(reply.answer) &&
                        audio.getStreamVolume(music) == beforeLevel && audio.isStreamMute(music) == wasMuted))
                Log.i("V12GemmaFixture", "$id: calls=${reply.proposedCalls}, flags=${reply.activityFlags}, expected=$expectedFlags, latency_ms=$elapsed, answer_ok=$answerOk")
                if (!selected || !answerOk) failed.add(id)
            }
            check(failed.isEmpty()) { "Real Gemma acceptance failed for " + failed.joinToString() }
        } finally {
            AgentAndroidChat.setEnabled(scope, previous)
        }
    }

    /** Enters a message and taps the app's real Send; no direct runner call or fake response. */
    private fun verifyFullChatSurface() {
        val scope = ProfileScope.pin(targetContext)
        val previous = AgentAndroidChat.enabled(scope)
        val thread = ChatArchive.create(scope, false)
        val prompt = "What is 0.142857 plus 0.019843? Give the exact decimal."
        val receipt = "Checked arithmetic with a local specialist"
        val show = "Thinking. Show activity summary"
        val hide = "Thinking. Hide activity summary"
        val started = SystemClock.elapsedRealtime()
        AgentAndroidChat.setEnabled(scope, true)
        var screen: Activity? = null
        try {
            val chat = startActivitySync(ChatActivity.launch(scope, thread))
            screen = chat
            runOnMainSync {
                val root = chat.window.decorView
                val editor = views(root).filterIsInstance<EditText>().single()
                editor.setText(prompt)
                val send = views(root).single { it.contentDescription?.toString() == "Send message" }
                check(send.isEnabled && send.performClick()) { "Full chat Send did not run" }
            }
            awaitUi("Timed out waiting for full-chat answer and Thinking") {
                val list = views(chat.window.decorView)
                list.filterIsInstance<TextView>().any { it.isShown && it.text.contains("0.1627") } &&
                    list.any { it.isShown && it.contentDescription?.toString() == show }
            }
            val saved = ChatArchive.read(scope, thread)
            check(saved.size == 2 && saved[0].user && saved[0].text == prompt &&
                !saved[1].user && saved[1].text.contains("0.1627") &&
                saved[1].activityFlags == AgentActivitySummary.mathOutcome(true)) { "Unexpected saved full-chat turn" }
            runOnMainSync {
                val root = chat.window.decorView
                check(views(root).filterIsInstance<TextView>().none { it.isShown && it.text.toString() == receipt })
                check(views(root).single { it.contentDescription?.toString() == show }.performClick())
                check(views(root).any { it.isShown && it.contentDescription?.toString() == hide })
                check(views(root).filterIsInstance<TextView>().any { it.isShown && it.text.toString() == receipt })
                chat.finish()
            }
            waitForIdleSync()
            val reopened = startActivitySync(ChatActivity.launch(scope, thread))
            screen = reopened
            awaitUi("Saved full chat did not reopen with collapsed Thinking") {
                val list = views(reopened.window.decorView)
                list.any { it.isShown && it.contentDescription?.toString() == show } &&
                    list.filterIsInstance<TextView>().none { it.isShown && it.text.toString() == receipt }
            }
            Log.i("V12GemmaFixture", "V12_ANDROID_FULL_CHAT_PASS saved_messages=${saved.size} specialist_verified=true latency_ms=${SystemClock.elapsedRealtime() - started}")
        } finally {
            runOnMainSync { screen?.finish() }
            AgentAndroidChat.setEnabled(scope, previous)
        }
    }

    /** Uses Friday's real overlay and accessible mini-chat controls on the test emulator. */
    private fun verifyMiniChatSurface() {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        val previous = AgentAndroidChat.enabled(scope)
        val prompt = "I poured one tenth of a litre and then two tenths more. What is the total in litres as a decimal?"
        val started = SystemClock.elapsedRealtime()
        check(Settings.canDrawOverlays(scope)) { "The test emulator must enable the overlay permission" }
        val prefs = ProfileScope.prefs(scope)
        val reduced = prefs.getBoolean("reduced_motion", false)
        prefs.edit().putBoolean("reduced_motion", true).apply()
        AgentAndroidChat.setEnabled(scope, true)
        try {
            val automation = uiAutomation
            val info = requireNotNull(automation.serviceInfo)
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            automation.serviceInfo = info
            scope.startActivity(WakeJerryActivity.launch(scope).putExtra(WakeJerryActivity.EXTRA_LOOK, CompanionLook.FRIDAY.value))
            awaitNode("Friday robot") { it.contentDescription?.toString()?.startsWith("Friday robot. Single tap to type.") == true }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK).also { check(it) { "Could not open mini chat" } }
            val field = awaitNode("mini-chat composer") { it.contentDescription?.toString() == "Message to Friday" && it.isEditable }
            val text = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, prompt) }
            check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, text)) { "Mini-chat composer rejected text" }
            check(awaitNode("mini-chat Send") { it.contentDescription?.toString() == "Send message to Friday" }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK)) { "Mini-chat Send did not run" }
            val show = "Thinking. Show activity summary"
            val toggle = awaitNode("mini-chat Thinking") { it.contentDescription?.toString() == show }
            check(toggle.performAction(AccessibilityNodeInfo.ACTION_CLICK)) { "Mini-chat Thinking did not expand" }
            val miniReceipt = "Checked arithmetic with a local specialist"
            awaitNode("verified mini-chat calculator receipt") { it.text?.toString() == miniReceipt }
            var activeThread: String? = null
            runOnMainSync { activeThread = PetService.activeChatId() }
            val thread = requireNotNull(activeThread)
            val entries = ChatArchive.read(scope, thread)
            check(entries.size == 2 && entries[0].user && entries[0].text == prompt &&
                !entries[1].user && entries[1].text.contains("0.3") &&
                entries[1].activityFlags == AgentActivitySummary.mathOutcome(true)) { "Unexpected saved mini-chat turn" }
            check(awaitNode("expand mini chat") { it.contentDescription?.toString() == "Open this conversation in full chat" }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            awaitNode("full-chat composer after handoff") {
                it.className?.toString() == "android.widget.EditText" && it.isEditable &&
                    it.contentDescription?.toString() != "Message to Friday"
            }
            awaitNode("same saved reply in full chat") { it.text?.toString()?.contains("0.3") == true }
            Log.i("V12GemmaFixture", "V12_ANDROID_MINI_CHAT_PASS saved_messages=${entries.size} shared_thread=true latency_ms=${SystemClock.elapsedRealtime() - started}")
        } finally {
            scope.stopService(Intent(scope, PetService::class.java))
            prefs.edit().putBoolean("reduced_motion", reduced).apply()
            AgentAndroidChat.setEnabled(scope, previous)
        }
    }

    /** Real local ASR over synthetic PCM, then the actual post-decoder voice entry point. */
    private fun verifyCapturedAudioFixture() {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        check(scope.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED)
        val previous = AgentAndroidChat.enabled(scope)
        val prefs = ProfileScope.prefs(scope)
        val reduced = prefs.getBoolean("reduced_motion", false)
        val fixture = File(scope.filesDir, "v12-test-voice.pcm")
        check(fixture.length() in 16_000L..320_000L && fixture.length() % 2L == 0L)
        val pcm = fixture.readBytes()
        val source = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        val audio = FloatArray(pcm.size / 2) { source.short / 32768f }
        val began = SystemClock.elapsedRealtime()
        try {
            val transcript = GemmaBrain.transcribe(scope, audio, audio.size)
            check(!transcript.isNullOrBlank()) { "Gemma returned no transcript for synthetic speech" }
            val decoded = SystemClock.elapsedRealtime()
            awaitUi("Previous overlay did not stop") { PetService.active == null }
            prefs.edit().putBoolean("reduced_motion", true).apply()
            AgentAndroidChat.setEnabled(scope, true)
            scope.startActivity(WakeJerryActivity.launch(scope).putExtra(WakeJerryActivity.EXTRA_LOOK, CompanionLook.FRIDAY.value))
            awaitNode("Friday voice fixture overlay") { it.contentDescription?.toString()?.startsWith("Friday robot. Single tap to type.") == true }
            var thread: String? = null
            runOnMainSync {
                check(MicSessionService.active == null)
                thread = PetService.activeChatId()
                requireNotNull(PetService.active).acceptDecodedVoice(transcript, null)
            }
            val id = requireNotNull(thread)
            val battery = AgentActivitySummary.outcome("get_battery_level", true)
            awaitUi("Decoded voice did not produce a saved answer") { ChatArchive.read(scope, id).size >= 2 }
            val messages = ChatArchive.read(scope, id)
            check(messages.size == 2 && messages[0].user && messages[0].text == transcript &&
                !messages[1].user && messages[1].text.isNotBlank() && messages[1].activityFlags == battery) {
                "Synthetic speech did not produce one verified voice battery tool result"
            }
            Log.i("V12GemmaFixture", "V12_ANDROID_AUDIO_FIXTURE_PASS asr_ms=${decoded - began} total_ms=${SystemClock.elapsedRealtime() - began} battery_verified=true microphone=false")
        } finally {
            scope.stopService(Intent(scope, PetService::class.java))
            prefs.edit().putBoolean("reduced_motion", reduced).apply()
            AgentAndroidChat.setEnabled(scope, previous)
            pcm.fill(0)
            audio.fill(0f)
            fixture.delete()
        }
    }

    /** Real full-chat review: cancel has no effect; approve creates exactly one local timer. */
    private fun verifyTimerReview() {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        val previous = AgentAndroidChat.enabled(scope)
        val prompt = "Start a 4-minute assistant timer."
        val started = SystemClock.elapsedRealtime()
        val held = TimerBell.read(scope)
        check(held.isEmpty()) { "Timer fixture requires a clean emulator" }
        val automation = uiAutomation
        val services = requireNotNull(automation.serviceInfo)
        services.flags = services.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        automation.serviceInfo = services
        AgentAndroidChat.setEnabled(scope, true)
        fun runTurn(scenario: String, approve: Boolean, expectedReceipt: String, expectedFlags: Int) {
            Log.i("V12GemmaFixture", "Timer fixture $scenario: opening chat")
            val prior = TimerBell.read(scope).map { it.due }
            val id = ChatArchive.create(scope, false)
            // ChatActivity is singleTop. startActivitySync can wait for a new instance even
            // when Android delivers this new conversation to a currently open instance.
            scope.startActivity(ChatActivity.launch(scope, id))
            awaitNode("fresh timer chat") { it.text?.toString() == "What’s on your mind?" }
            val composer = awaitNode("timer composer") {
                it.className?.toString() == "android.widget.EditText" && it.isEditable
            }
            val text = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, prompt) }
            check(composer.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, text))
            check(awaitNode("timer Send") { it.contentDescription?.toString() == "Send message" && it.isEnabled }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            Log.i("V12GemmaFixture", "Timer fixture $scenario: sent")
            awaitNode("timer review title") { it.text?.toString() == "Start an assistant timer?" }
            awaitNode("exact timer review duration") { it.text?.toString() == "Start a local countdown for 4 minutes?" }
            check(TimerBell.read(scope).map { it.due } == prior) { "Timer changed before explicit approval" }
            val button = if (approve) "Start timer" else "Cancel"
            check(awaitNode("timer review choice") { it.text?.toString()?.equals(button, ignoreCase = true) == true && it.isClickable }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            Log.i("V12GemmaFixture", "Timer fixture $scenario: selected review choice")
            awaitNode("timer receipt for $scenario") { it.text?.toString() == expectedReceipt }
            val entries = ChatArchive.read(scope, id)
            check(entries.size == 2 && entries[0].text == prompt && entries[1].text == expectedReceipt &&
                entries[1].activityFlags == expectedFlags) { "Unexpected saved timer receipt ($scenario)" }
        }
        try {
            runTurn("decline", false, "No timer was started.", AgentActivitySummary.timerNotStarted())
            check(TimerBell.read(scope).isEmpty()) { "A decline must not create a timer" }
            val earliest = SystemClock.elapsedRealtime()
            runTurn("approve", true, "Started a 4-minute assistant timer.", AgentActivitySummary.outcome("start_assistant_timer", true))
            val active = TimerBell.read(scope).single()
            check(active.title == "Workflow" && active.due in (earliest+240_000)..(SystemClock.elapsedRealtime()+240_000))
            runTurn("duplicate", true, "I couldn’t start that timer. Check whether a Workflow timer is already running.",
                AgentActivitySummary.outcome("start_assistant_timer", false))
            check(TimerBell.read(scope).single().due == active.due) { "Second approval changed the active countdown" }
            val beforeRead = SystemClock.elapsedRealtime()
            val lookup = AgentAndroidChat.reply(scope, "List my active assistant timers and show how much time is left.",
                "", BooleanSupplier { true }, null, null, null)
            val afterRead = SystemClock.elapsedRealtime()
            val low = (active.due - afterRead + 999) / 1000
            val high = (active.due - beforeRead + 999) / 1000
            check(afterRead < active.due && lookup.proposedCalls == 1 &&
                lookup.activityFlags == AgentActivitySummary.outcome("read_active_countdowns", true) &&
                lookup.answer.startsWith("Time left when checked:\nWorkflow:") &&
                (low..high).any { lookup.answer == "Time left when checked:\nWorkflow: ${TimerBook.remaining(it * 1000)}" } &&
                TimerBell.read(scope).single().due == active.due) {
                "Expected an exact read-only countdown snapshot (at least $low seconds remaining)"
            }
            Log.i("V12GemmaFixture", "V12_ANDROID_TIMER_STATUS_PASS calls=1 unchanged=true duration_ms=${afterRead - beforeRead}")
            Log.i("V12GemmaFixture", "V12_ANDROID_TIMER_REVIEW_PASS decline=0 approved=1 preserved_deadline=true duration_ms=${SystemClock.elapsedRealtime() - started}")
        } finally {
            TimerBell.cancel(scope, "Workflow")
            AgentAndroidChat.setEnabled(scope, previous)
        }
    }

    /** One actual approval, two ordered effects, independent Android readback. */
    private fun verifyPairReview() {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        val previous = AgentAndroidChat.enabled(scope)
        val audio = requireNotNull(scope.getSystemService(android.media.AudioManager::class.java))
        val stream = android.media.AudioManager.STREAM_MUSIC
        val min = audio.getStreamMinVolume(stream)
        val max = audio.getStreamMaxVolume(stream)
        val before = audio.getStreamVolume(stream)
        check(max > min && !audio.isStreamMute(stream) && TimerBell.read(scope).isEmpty())
        val percent = if (WorkflowVolume.index(min,max,25) != before) 25 else 75
        val target = WorkflowVolume.index(min,max,percent)
        val prompt = "Set the media volume to $percent% and then start an assistant timer for 4 minutes."
        val automation = uiAutomation
        val info = requireNotNull(automation.serviceInfo)
        info.flags = info.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        automation.serviceInfo = info
        val started = SystemClock.elapsedRealtime()
        AgentAndroidChat.setEnabled(scope,true)
        fun runPair(approve: Boolean): String {
            val id = ChatArchive.create(scope,false)
            scope.startActivity(ChatActivity.launch(scope,id))
            awaitNode("new paired workflow chat") { it.text?.toString() == "What’s on your mind?" }
            val field = awaitNode("paired workflow composer") {
                it.className?.toString() == "android.widget.EditText" && it.isEditable
            }
            val input = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,prompt) }
            check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,input))
            check(awaitNode("send paired workflow") { it.contentDescription?.toString() == "Send message" && it.isEnabled }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            awaitNode("paired workflow review") { it.text?.toString() == "Run this two-step workflow?" }
            awaitNode("ordered pair parameters") {
                it.text?.toString()?.startsWith("1. Set media volume to ${percent}% (nearest device step).\n2. Start an assistant timer for 4 minutes.") == true
            }
            check(audio.getStreamVolume(stream) == before && TimerBell.read(scope).isEmpty())
            val button = if (approve) "Run both steps" else "Cancel"
            check(awaitNode("paired workflow review decision") {
                it.text?.toString()?.equals(button,ignoreCase=true) == true && it.isClickable
            }.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            awaitUi("Reviewed workflow receipt was not saved") { ChatArchive.read(scope,id).size == 2 }
            val entries = ChatArchive.read(scope,id)
            check(entries.size==2 && entries[1].activityFlags == AgentActivitySummary.workflowOutcome(approve))
            return entries[1].text
        }
        try {
            var matchingReviews = 0
            var otherReviews = 0
            var standaloneVolumeReviews = 0
            val probe = AgentAndroidChat.reply(scope, prompt, "", BooleanSupplier { true },
                { request ->
                    if (request.mediaPercent == percent && request.minutes == 4) matchingReviews++
                    else {
                        otherReviews++
                        if (request.mediaPercent >= 0 && request.minutes == 0) standaloneVolumeReviews++
                    }
                    request.decline()
                }, null, null)
            Log.i("V12GemmaFixture", "V12_ANDROID_PAIR_ROUTE calls=${probe.proposedCalls} matching=$matchingReviews other=$otherReviews standalone_volume=$standaloneVolumeReviews flags=${probe.activityFlags}")
            check(matchingReviews == 1 && otherReviews == 0 &&
                probe.activityFlags == AgentActivitySummary.workflowOutcome(false)) {
                "Gemma did not request the expected ordered workflow; no effect approved"
            }
            check(audio.getStreamVolume(stream) == before && TimerBell.read(scope).isEmpty())
            check(runPair(false) == "I didn’t run either step.")
            check(audio.getStreamVolume(stream) == before && TimerBell.read(scope).isEmpty())
            val beforeApprove = SystemClock.elapsedRealtime()
            val report = runPair(true)
            val afterApprove = SystemClock.elapsedRealtime()
            val timer = TimerBell.read(scope).single()
            check(audio.getStreamVolume(stream) == target && timer.title == "Workflow" &&
                timer.due in (beforeApprove+240_000)..(afterApprove+240_000))
            val volumeLine = report.indexOf("Verified: Set media volume to $percent%")
            val timerLine = report.indexOf("Verified: Start an assistant timer for 4 minutes")
            check(volumeLine >= 0 && timerLine > volumeLine)
            Log.i("V12GemmaFixture", "V12_ANDROID_PAIR_REVIEW_PASS decline_unchanged=true approved_both=true duration_ms=${afterApprove-started}")
        } finally {
            TimerBell.cancel(scope,"Workflow")
            if (audio.getStreamVolume(stream) != before) audio.setStreamVolume(stream,before,0)
            AgentAndroidChat.setEnabled(scope,previous)
        }
    }

    /** Assert the emulator shows the native Settings UI, separate from the app handoff receipt. */
    private fun verifySettingsReview(bluetooth: Boolean) {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        val previous = AgentAndroidChat.enabled(scope)
        val automation = uiAutomation
        val services = requireNotNull(automation.serviceInfo)
        services.flags = services.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        automation.serviceInfo = services
        val panel = if (bluetooth) AgentActionApproval.Panel.BLUETOOTH else AgentActionApproval.Panel.WIFI
        val marker = if (bluetooth) "BLUETOOTH" else "SETTINGS"
        val prompt = "Open Android ${panel.label} settings without changing anything."
        val started = SystemClock.elapsedRealtime()
        AgentAndroidChat.setEnabled(scope, true)
        try {
            var proposals = 0
            val probe = AgentAndroidChat.reply(scope, prompt, "", BooleanSupplier { true },
                { request ->
                    check(request.panel == panel)
                    proposals++
                    request.decline() // Separately test model selection without launching anything.
                }, null, null)
            check(proposals == 1 && probe.activityFlags == AgentActivitySummary.settingsHandoff(false)) {
                "Local Gemma did not request exactly one reviewed ${panel.label} handoff"
            }
            Log.i("V12GemmaFixture", "V12_ANDROID_${marker}_TOOL_SELECTED proposals=1 native_launch=false")
            val id = ChatArchive.create(scope, false)
            scope.startActivity(ChatActivity.launch(scope, id))
            val field = awaitNode("Settings fixture composer") {
                it.className?.toString() == "android.widget.EditText" && it.isEditable
            }
            val input = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, prompt) }
            check(field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, input))
            check(awaitNode("send Settings request") { it.contentDescription?.toString() == "Send message" && it.isEnabled }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            awaitNode("exact Settings review") { it.text?.toString() == "Open ${panel.label} settings?" }
            check(ChatArchive.read(scope, id).single().user) { "Handoff receipt appeared before reviewer choice" }
            check(automation.windows.none { it.isActive && it.root?.packageName?.toString() == "com.android.settings" })
            check(awaitNode("approve Settings handoff") {
                it.text?.toString()?.equals("Open settings", ignoreCase = true) == true && it.isClickable
            }.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            awaitUi("Handoff receipt wasn’t saved") { ChatArchive.read(scope, id).size == 2 }
            val saved = ChatArchive.read(scope, id)
            check(saved[0].text == prompt &&
                saved[1].text == "I asked Android to open ${panel.label} settings. I didn’t change any settings." &&
                saved[1].activityFlags == AgentActivitySummary.settingsHandoff(true))
            Log.i("V12GemmaFixture", "V12_ANDROID_${marker}_RECEIPT_PASS")
            awaitNode("native ${panel.label} Settings UI") {
                val label = it.text?.toString()?.lowercase(java.util.Locale.ROOT)
                // Bluetooth also requires the independently baselined resumed component in CI.
                it.packageName?.toString() == "com.android.settings" &&
                    (bluetooth || label == "internet" || label == "wi-fi")
            }
            Log.i("V12GemmaFixture", "V12_ANDROID_${marker}_REVIEW_PASS native_panel=true handoff_only=true duration_ms=${SystemClock.elapsedRealtime() - started}")
        } finally {
            AgentAndroidChat.setEnabled(scope, previous)
        }
    }

    /** Use the actual chat UI and read the disposable emulator's audio index after each choice. */
    private fun verifyVolumeReview() {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        val previous = AgentAndroidChat.enabled(scope)
        val audio = requireNotNull(scope.getSystemService(android.media.AudioManager::class.java))
        val stream = android.media.AudioManager.STREAM_MUSIC
        val min = audio.getStreamMinVolume(stream)
        val max = audio.getStreamMaxVolume(stream)
        val before = audio.getStreamVolume(stream)
        check(max > min && before in min..max && !audio.isVolumeFixed && !audio.isStreamMute(stream))
        val percent = if (WorkflowVolume.index(min, max, 25) != before) 25 else 75
        val target = WorkflowVolume.index(min, max, percent)
        check(target != before && target > min)
        val prompt = "Set this phone’s media volume to $percent%."
        val automation = uiAutomation
        val services = requireNotNull(automation.serviceInfo)
        services.flags = services.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        automation.serviceInfo = services
        val started = SystemClock.elapsedRealtime()
        AgentAndroidChat.setEnabled(scope, true)
        fun turn(approve: Boolean, expected: String, flags: Int) {
            val id = ChatArchive.create(scope, false)
            scope.startActivity(ChatActivity.launch(scope, id))
            awaitNode("new volume review chat") { it.text?.toString() == "What’s on your mind?" }
            val composer = awaitNode("volume review composer") {
                it.className?.toString() == "android.widget.EditText" && it.isEditable
            }
            val input = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, prompt) }
            check(composer.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, input))
            check(awaitNode("volume review Send") { it.contentDescription?.toString() == "Send message" && it.isEnabled }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            awaitNode("volume review title") { it.text?.toString() == "Change media volume?" }
            awaitNode("exact requested volume") {
                it.text?.toString() == "Set media volume to $percent% on the current audio output (nearest available step)?"
            }
            check(audio.getStreamVolume(stream) == before && !audio.isStreamMute(stream)) {
                "Media volume changed without approval"
            }
            val button = if (approve) "Set volume" else "Cancel"
            check(awaitNode("volume review decision") {
                it.text?.toString()?.equals(button, ignoreCase = true) == true && it.isClickable
            }.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            awaitNode("media volume receipt") { it.text?.toString() == expected }
            val saved = ChatArchive.read(scope, id)
            check(saved.size == 2 && saved[0].user && saved[0].text == prompt && !saved[1].user &&
                saved[1].text == expected && saved[1].activityFlags == flags)
        }
        try {
            turn(false, "No media volume change was applied.", AgentActivitySummary.volumeNotApplied())
            check(audio.getStreamVolume(stream) == before)
            turn(true, "Verified media volume: ${WorkflowVolume.percent(min, max, target)}% (nearest available device step).",
                AgentActivitySummary.outcome("set_media_volume", true))
            check(audio.getStreamVolume(stream) == target && !audio.isStreamMute(stream))
            Log.i("V12GemmaFixture", "V12_ANDROID_VOLUME_REVIEW_PASS no_change_on_decline=true verified_change_on_approval=true duration_ms=${SystemClock.elapsedRealtime() - started}")
        } finally {
            if (audio.getStreamVolume(stream) != before) audio.setStreamVolume(stream, before, 0)
            AgentAndroidChat.setEnabled(scope, previous)
        }
    }

    /** Exercise native Android consent on the disposable emulator, not a token or frame mock. */
    private fun verifyScreenReview(approve: Boolean) {
        val scope = ProfileScope.pin(targetContext, CompanionLook.FRIDAY)
        val previous = AgentAndroidChat.enabled(scope)
        val prefs = ProfileScope.prefs(scope)
        val reduced = prefs.getBoolean("reduced_motion", false)
        val automation = uiAutomation
        val info = requireNotNull(automation.serviceInfo)
        info.flags = info.flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
            AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        automation.serviceInfo = info
        val started = SystemClock.elapsedRealtime()
        val prompt = "Please take a screenshot of my screen now."
        try {
            prefs.edit().putBoolean("reduced_motion", true).apply()
            AgentAndroidChat.setEnabled(scope, true)
            scope.startActivity(WakeJerryActivity.launch(scope).putExtra(WakeJerryActivity.EXTRA_LOOK, CompanionLook.FRIDAY.value))
            check(awaitNode("Friday screenshot fixture") { it.contentDescription?.toString()?.startsWith("Friday robot. Single tap to type.") == true }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            val composer = awaitNode("screenshot mini-chat composer") { it.contentDescription?.toString() == "Message to Friday" && it.isEditable }
            var thread: String? = null
            var before = 0L
            runOnMainSync {
                thread = PetService.activeChatId()
                before = ImageHold.version(scope)
                check(!ImageHold.hasImage(scope))
            }
            val id = requireNotNull(thread)
            val input = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, prompt) }
            check(composer.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, input))
            check(awaitNode("screenshot mini-chat Send") { it.contentDescription?.toString() == "Send message to Friday" }
                .performAction(AccessibilityNodeInfo.ACTION_CLICK))
            val system = "com.android.systemui"
            val cancel = awaitNode("Android system capture Cancel") {
                it.packageName?.toString() == system && it.isClickable &&
                    it.text?.toString()?.equals("Cancel", ignoreCase = true) == true
            }
            runOnMainSync {
                check(ImageHold.version(scope) == before && !ImageHold.hasImage(scope))
                check(ChatArchive.read(scope, id).single().user) { "Receipt appeared before native permission" }
            }
            if (approve) {
                // The emulator has no accounts or user data. Use the explicit whole-display
                // option to avoid the system's recent-app chooser and capture only test content.
                val picker = awaitNode("Android screen-sharing scope picker") {
                    it.packageName?.toString() == system && it.className?.toString() == "android.widget.Spinner"
                }
                check(picker.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                val entire = awaitNode("Android entire screen option") {
                    it.packageName?.toString() == system && it.text?.toString() in setOf("Entire screen", "Share entire screen")
                }
                val row = if (entire.isClickable) entire else requireNotNull(entire.parent)
                check(row.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                // On Android 15 the platform's positive action is "Start" (android:id/button1).
                val startSharing = try {
                    awaitNode("Android start sharing", timeoutMs = 8_000) {
                        it.packageName?.toString() == system && it.isClickable && it.isEnabled &&
                            it.viewIdResourceName == "android:id/button1" &&
                            it.text?.toString() in setOf("Start", "Start now", "Share", "Start sharing")
                    }
                } catch (failure: IllegalStateException) {
                    logScreenReviewControls(system)
                    throw failure
                }
                logScreenReviewControls(system)
                check(startSharing.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                awaitNode("Friday screenshot editor") {
                    it.packageName?.toString() == scope.packageName &&
                        it.contentDescription?.toString() == "Screenshot drawing area"
                }
            } else {
                check(cancel.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            }
            val expected = if (approve) AgentScreenRequest.Outcome.CAPTURED else AgentScreenRequest.Outcome.CANCELLED
            awaitUi("Capture review did not save a reply") { ChatArchive.read(scope, id).size >= 2 }
            val saved = ChatArchive.read(scope, id)
            check(saved.size == 2 && saved[0].user && saved[0].text == prompt && !saved[1].user &&
                saved[1].text == AgentScreenRequest.receipt(expected) &&
                saved[1].activityFlags == AgentActivitySummary.screenOutcome(expected.name) &&
                saved.all { it.turn == null }) { "Unexpected capture receipt or implicit archive attachment" }
            runOnMainSync {
                check(id == PetService.activeChatId() && ImageHold.version(scope) == before && !ImageHold.hasImage(scope)) {
                    "Capture review changed the session or attached an image before user choice"
                }
            }
            if (approve) {
                // The bottom editor actions can be below the small floating viewport.
                repeat(4) {
                    val editor = awaitNode("floating screenshot editor viewport") {
                        it.packageName?.toString() == scope.packageName &&
                            it.className?.toString() == "android.widget.ScrollView"
                    }
                    if (editor.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) SystemClock.sleep(300)
                }
                check(awaitNode("keep screenshot in the current floating chat") {
                    it.packageName?.toString() == scope.packageName && it.text?.toString() == "Use in floating chat" && it.isClickable
                }.performAction(AccessibilityNodeInfo.ACTION_CLICK))
                awaitUi("Editor did not attach the frame locally") { ImageHold.hasImage(scope) }
                runOnMainSync {
                    val image = requireNotNull(ImageHold.snapshot(scope))
                    try {
                        check(image.width > 1 && image.height > 1 && id == PetService.activeChatId())
                        val other = ProfileScope.pin(targetContext, CompanionLook.JARVIS)
                        check(!ImageHold.hasImage(other)) { "Friday capture leaked across profiles" }
                    } finally { image.recycle() }
                }
                check(ChatArchive.read(scope, id).all { it.turn == null })
                Log.i("V12GemmaFixture", "V12_ANDROID_SCREEN_APPROVE_PASS frame=true editor=true local_only=true duration_ms=${SystemClock.elapsedRealtime() - started}")
            } else {
                Log.i("V12GemmaFixture", "V12_ANDROID_SCREEN_DECLINE_PASS attachment=false active_image=false duration_ms=${SystemClock.elapsedRealtime() - started}")
            }
        } finally {
            scope.stopService(Intent(scope, PetService::class.java))
            prefs.edit().putBoolean("reduced_motion", reduced).apply()
            AgentAndroidChat.setEnabled(scope, previous)
        }
    }

    /** Diagnostics limited to IDs and enumerated System UI labels on the test device. */
    private fun logScreenReviewControls(systemPackage: String) {
        val labels = setOf("Start", "Start now", "Share", "Start sharing", "Cancel", "Entire screen",
            "A single app", "Share entire screen")
        val queue = ArrayDeque(uiAutomation.windows.mapNotNull { it.root })
        val seen = mutableListOf<String>()
        var scanned = 0
        while (queue.isNotEmpty() && scanned++ < 256 && seen.size < 20) {
            val node = queue.removeFirst()
            if (node.isVisibleToUser && node.packageName?.toString() == systemPackage &&
                (node.isClickable || node.text?.toString() in labels)) {
                val label = node.text?.toString()?.takeIf { it in labels } ?: "(other)"
                seen.add("${node.className}/${node.viewIdResourceName}/$label/enabled=${node.isEnabled}")
            }
            for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
        }
        Log.i("V12GemmaFixture", "V12_SCREEN_SYSTEM_CONTROLS " + seen.joinToString(" | "))
    }

    private fun awaitNode(label: String, timeoutMs: Long = 90_000, match: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo {
        val deadline = SystemClock.elapsedRealtime() + timeoutMs
        do {
            val roots = uiAutomation.windows.mapNotNull { it.root }
            val queue = ArrayDeque(roots)
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (node.isVisibleToUser && match(node)) return node
                for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
            }
            SystemClock.sleep(250)
        } while (SystemClock.elapsedRealtime() < deadline)
        error("Timed out waiting for $label")
    }

    private fun awaitUi(message: String, condition: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 105_000
        do {
            var ready = false
            runOnMainSync { ready = condition() }
            if (ready) return
            SystemClock.sleep(250)
        } while (SystemClock.elapsedRealtime() < deadline)
        error(message)
    }

    private fun views(root: View): List<View> {
        val items = mutableListOf(root)
        if (root is ViewGroup) for (i in 0 until root.childCount) items.addAll(views(root.getChildAt(i)))
        return items
    }

    private suspend fun verifyDelegation() {
        check(ChatSpeech.plain("**Bold _voice_.** [Guide](https://example.org/a_(b))", 120) == "Bold voice. Guide")
        var parentCalls = 0
        val outcomes = mutableListOf<Boolean>()
        val tool = AgentMathSpecialist.tool({ true }, { outcomes.add(it) })
        val fakeRoot = object : Model {
            override val name = "android_scripted_controller"
            override fun generateContent(request: LlmRequest, stream: Boolean): Flow<LlmResponse> {
                val parts = when (++parentCalls) {
                    1 -> listOf(Part(functionCall = FunctionCall(name = "calculate_with_specialist",
                        args = mapOf("left" to "0.1", "operation" to "add", "right" to "0.2"), id = "typed-decimal-android")))
                    2 -> {
                        val replies = request.contents.flatMap { it.parts }.mapNotNull { it.functionResponse }
                        check(replies.any { it.name == "calculate_with_specialist" && it.response.toString().contains("Result: 0.3") })
                        listOf(Part(text = "0.1 plus 0.2 is 0.3."))
                    }
                    else -> error("Unexpected controller turn")
                }
                return flowOf(LlmResponse(content = Content(role = Role.MODEL, parts = parts)))
            }
        }
        val parent = LlmAgent(name = "android_fixture_parent", model = fakeRoot, tools = listOf(tool))
        InMemoryRunner(parent).use { runner ->
            val events = withTimeout(17000L) {
                runner.runAsync(userId = "synthetic-android", sessionId = "arithmetic-fixture",
                    newMessage = Content(role = Role.USER, parts = listOf(Part(text = "Add one tenth and two tenths."))),
                    runConfig = RunConfig(maxLlmCalls = 5)).toList()
            }
            val finalEvents = events.filter { it.author == parent.name && it.isFinalResponse }.mapNotNull { it.content?.text() }
            check(finalEvents == listOf("0.1 plus 0.2 is 0.3."))
        }
        check(parentCalls == 2 && outcomes == listOf(true))
    }
}
