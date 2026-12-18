package com.jerry.pet

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import java.util.function.BooleanSupplier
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
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        realGemma = arguments?.getString("real_gemma") == "1"
        start()
    }
    override fun onStart() {
        val message = Bundle()
        try {
            if (realGemma) {
                verifyRealGemma()
                verifyFullChatSurface()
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
    // Uses the same entry as voice, mini and full chat; this test does not exercise individual UIs.
    private fun verifyRealGemma() {
        val scope = ProfileScope.pin(targetContext)
        val previous = AgentAndroidChat.enabled(scope)
        check(GemmaModel.installed(scope)) { "Pinned Gemma file missing on the emulator" }
        AgentAndroidChat.setEnabled(scope, true)
        try {
            val mathFlag = AgentActivitySummary.mathOutcome(true)
            val cases = listOf(
                Triple("greeting", "Hello! Please greet me in one short sentence.", 0),
                Triple("battery", "How much charge does this phone have left right now?", AgentActivitySummary.outcome("get_battery_level", true)),
                Triple("discussion_only", "What is a decimal calculator for? Explain without working anything out.", 0),
                Triple("exact_decimals", "What is 0.142857 plus 0.019843? Give the exact decimal.", mathFlag),
                Triple("paraphrase", "I poured one tenth of a litre and then two tenths more. What is the total in litres as a decimal?", mathFlag)
            )
            val expected = mapOf("exact_decimals" to "0.1627", "paraphrase" to "0.3")
            val failed = mutableListOf<String>()
            for ((id, prompt, expectedFlags) in cases) {
                val start = SystemClock.elapsedRealtime()
                val history = if (id == "discussion_only") "Earlier request: compute one tenth plus two tenths." else ""
                val reply = AgentAndroidChat.reply(scope, prompt, history, BooleanSupplier { true }, null, null, null)
                val elapsed = SystemClock.elapsedRealtime() - start
                val selected = reply.activityFlags == expectedFlags && ((reply.proposedCalls > 0) == (expectedFlags != 0))
                val answerOk = reply.answer.isNotBlank() && (expected[id]?.let { reply.answer.contains(it) } ?: true)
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
