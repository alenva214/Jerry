package com.jerry.pet

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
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
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }
    override fun onStart() {
        val message = Bundle()
        try {
            runBlocking { verifyDelegation() }
            message.putString("stream", "\nV12_ANDROID_DELEGATION_PASS simulated_controller_calls=2 verified_specialist_calls=1 cloud_attempts=0\n")
            finish(Activity.RESULT_OK, message)
        } catch (failure: Throwable) {
            message.putString("stream", "\nV12_ANDROID_DELEGATION_FAILED: " + failure.stackTraceToString().take(2600) + "\n")
            finish(Activity.RESULT_CANCELED, message)
        }
    }
    private suspend fun verifyDelegation() {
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
