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
    check(publicOutput(events, parent.name) == listOf(finalText))
    runContextFixture()
    runCloudFixtures()
    runWebFixtures()
    println("ADK host proof passed: parent → specialist → tool result → parent answer.")
}

private fun publicOutput(events: List<com.google.adk.kt.events.Event>, agent: String) =
    events.filter { it.author == agent && it.isFinalResponse }
        .mapNotNull { it.content?.text()?.takeIf(String::isNotBlank) }

private suspend fun runCloudFixtures() {
    data class Case(val name: String, val enabled: Boolean, val eligible: Boolean,
                    val needsHelp: Boolean, val encodedReply: String,
                    val expectedCloud: Int, val expectedFinal: String)
    val cases = listOf(
        Case("greeting", true, true, false, "", 0, "Local reply"),
        Case("short factual", true, true, false, "", 0, "Local reply"),
        Case("complex public", true, true, true, """{"answer":"fixture result"}""", 1, "Verified draft accepted"),
        Case("complex cloud off", false, true, true, "", 0, "Local reply"),
        Case("private input", true, false, true, "", 0, "Local reply"),
        Case("429 rate limited", true, true, true, """{"error":"429"}""", 1, "Local fallback"),
        Case("timeout", true, true, true, """{"error":"timeout"}""", 1, "Local fallback"),
        Case("unavailable models", true, true, true, """{"error":"no_free_model"}""", 1, "Local fallback"),
        Case("malformed draft", true, true, true, "{", 1, "Local fallback"),
        Case("tool-shaped cloud draft", true, true, true, """{"tool":"send_message","answer":"fixture result"}""", 1, "Local fallback"),
        Case("blank response", true, true, true, "", 1, "Local fallback"),
    )
    // Test doubles drive selection and simulate transport outcomes. No network or real Gemma.
    for ((index, c) in cases.withIndex()) {
        var localCalls = 0
        var cloudCalls = 0
        val shouldDelegate = c.enabled && c.eligible && c.needsHelp
        val simulatedCloud = LlmAgent(
            name = "reasoning_specialist",
            model = FixtureModel("fake_openrouter") {
                cloudCalls++
                val decoded = runCatching {
                    kotlinx.serialization.json.Json.parseToJsonElement(c.encodedReply) as kotlinx.serialization.json.JsonObject
                }.getOrNull()
                val valid = decoded?.keys == setOf("answer") &&
                    decoded?.get("answer")?.toString() == "\"fixture result\""
                model(Part(text = if (valid) "candidate_ok" else "candidate_rejected"))
            }
        )
        val parent = LlmAgent(name = "local_controller", model = FixtureModel("fake_gemma") { request ->
            localCalls++
            if (localCalls == 1) {
                if (shouldDelegate) model(Part(functionCall = FunctionCall(
                    "reasoning_specialist", mapOf("request" to "Synthetic public reasoning task"), "case-$index"
                ))) else model(Part(text = "Local reply"))
            } else {
                val results = request.contents.flatMap { it.parts }.mapNotNull { it.functionResponse }
                check(results.any { it.name == "reasoning_specialist" })
                model(Part(text = if (results.any { it.response.toString().contains("candidate_ok") })
                    "Verified draft accepted" else "Local fallback"))
            }
        }, tools = if (c.enabled && c.eligible) listOf(AgentTool(simulatedCloud)) else emptyList())
        val events = InMemoryRunner(parent).use { runner ->
            withTimeout(10_000) {
                runner.runAsync(
                    userId = "test-profile", sessionId = "case-$index",
                    newMessage = Content(role = Role.USER, parts = listOf(Part(text = c.name))),
                    runConfig = RunConfig(maxLlmCalls = 5)
                ).toList()
            }
        }
        check(cloudCalls == c.expectedCloud && localCalls == 1 + c.expectedCloud)
        check(publicOutput(events, parent.name) == listOf(c.expectedFinal))
        println("PASS route /${c.name} | controller=$localCalls | simulated cloud=$cloudCalls | ${c.expectedFinal}")
    }
}

private suspend fun runContextFixture() {
    val privateMarker = "local-only-history-917"
    val scopedQuery = "Check the public definition of a quorum."
    val parentRules = "Use the trusted parent profile rules."
    val childRules = "Use only the scoped public request."
    var checkedChild = false
    var calls = 0
    val child = LlmAgent(
        name = "context_specialist",
        instruction = com.google.adk.kt.agents.Instruction(childRules),
        model = FixtureModel("context_child_fixture") { request ->
            check(request.config.systemInstruction?.text()?.contains(childRules) == true)
            check(request.contents.any { scopedQuery in it.text() })
            check(request.contents.none { privateMarker in it.text() || parentRules in it.text() })
            checkedChild = true
            model(Part(text = "Scoped result"))
        }
    )
    val parent = LlmAgent(
        name = "context_parent",
        instruction = com.google.adk.kt.agents.Instruction(parentRules),
        tools = listOf(AgentTool(child, includePlugins = false)),
        model = FixtureModel("context_parent_fixture") { request ->
            calls++
            check(request.config.systemInstruction?.text()?.contains(parentRules) == true)
            check(request.contents.any { privateMarker in it.text() })
            when (calls) {
                1 -> model(Part(text = "Noted for this fixture"))
                2 -> model(Part(functionCall = FunctionCall(
                    "context_specialist", mapOf("request" to scopedQuery), "scope-1"
                )))
                3 -> model(Part(text = "A quorum is the minimum presence required."))
                else -> error("Unexpected extra turn")
            }
        }
    )
    InMemoryRunner(parent).use { runner ->
        withTimeout(10_000) {
            suspend fun submit(text: String) = runner.runAsync(
                userId = "same-profile", sessionId = "same-chat",
                newMessage = Content(role = Role.USER, parts = listOf(Part(text = text))),
                runConfig = RunConfig(maxLlmCalls = 5)
            ).toList()
            check(publicOutput(submit(privateMarker), parent.name) == listOf("Noted for this fixture"))
            check(publicOutput(submit(scopedQuery), parent.name) ==
                listOf("A quorum is the minimum presence required."))
        }
    }
    check(checkedChild && calls == 3)
    println("PASS context / parent instructions and local history persist; specialist sees scoped request only")
}
