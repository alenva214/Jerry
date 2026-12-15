package com.jerry.proof

import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.agents.RunConfig
import com.google.adk.kt.models.LlmRequest
import com.google.adk.kt.models.LlmResponse
import com.google.adk.kt.models.Model
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.tools.AgentTool
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.FunctionCall
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

private class FixtureModel(
    override val name: String,
    private val response: (LlmRequest) -> LlmResponse,
) : Model {
    override fun generateContent(request: LlmRequest, stream: Boolean): Flow<LlmResponse> =
        flowOf(response(request))
}

private fun model(part: Part) = LlmResponse(content = Content(role = Role.MODEL, parts = listOf(part)))

fun main() = runBlocking {
    val evidence = "fixture-only evidence 4821"
    val finalText = "Checked: " + evidence
    var parentCalls = 0
    var childCalls = 0
    val verifier = LlmAgent(name = "verify_result", model = FixtureModel("test_verifier") {
        childCalls++
        model(Part(text = evidence))
    })
    val parent = LlmAgent(
        name = "gemma_controller_fixture",
        model = FixtureModel("test_parent") { request ->
            parentCalls++
            when (parentCalls) {
                1 -> model(Part(functionCall = FunctionCall(
                    name = "verify_result", args = mapOf("request" to "Verify the fixture result."),
                    id = "fixture-call"
                )))
                2 -> {
                    val replies = request.contents.flatMap { it.parts }.mapNotNull { it.functionResponse }
                    check(replies.any { it.name == "verify_result" && it.response.toString().contains(evidence) })
                    LlmResponse(content = Content(role = Role.MODEL, parts = listOf(
                        Part(text = "private draft", thought = true),
                        Part(text = finalText)
                    )))
                }
                else -> error("The parent loop did not stop")
            }
        },
        tools = listOf(AgentTool(verifier))
    )
    val events = InMemoryRunner(parent).use { runner ->
        withTimeout(10_000) {
            runner.runAsync(
                userId = "fixture-user", sessionId = "fixture-session",
                newMessage = Content(role = Role.USER, parts = listOf(Part(text = "Verify this result."))),
                runConfig = RunConfig(maxLlmCalls = 5)
            ).toList()
        }
    }
    check(parentCalls == 2 && childCalls == 1)
    val userOutput = events.filter { it.author == parent.name && it.isFinalResponse }
        .mapNotNull { it.content?.text()?.takeIf(String::isNotBlank) }
    check(userOutput == listOf(finalText)) { "Only the polished parent reply may reach chat" }
    println("ADK host proof passed: parent → specialist → tool result → parent answer.")
}
