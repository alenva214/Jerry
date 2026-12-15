package com.jerry.pet

import android.content.Context
import android.os.BatteryManager
import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.agents.RunConfig
import com.google.adk.kt.litertlm.LiteRtLmModel
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.tools.FunctionTool
import com.google.adk.kt.tools.ToolContext
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.FunctionDeclaration
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import com.google.adk.kt.types.Schema
import com.google.adk.kt.types.Type
import java.util.function.BooleanSupplier
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/** An opt-in Android compatibility probe, not the production chat router. */
internal object AgentAndroidProbe {
    @JvmStatic
    @Throws(java.io.IOException::class)
    fun run(androidContext: Context, live: BooleanSupplier): String = GemmaBrain.withAgentEngine(androidContext) { engine ->
        if (!live.asBoolean) return@withAgentEngine "Test cancelled."
        var requests = 0
        var verified: Int? = null
        val statusTool = object : FunctionTool(
            name = "get_battery_level",
            description = "Read the current Android battery percentage. This does not change anything."
        ) {
            override fun declaration() = FunctionDeclaration(
                name = "get_battery_level",
                description = "Check the current Android battery percentage.",
                parameters = Schema(type = Type.OBJECT, properties = emptyMap())
            )
            override suspend fun execute(context: ToolContext, args: Map<String, Any?>): Any {
                if (!live.asBoolean || args.isNotEmpty() || requests++ > 0) return mapOf("available" to false)
                val percent = readBattery(androidContext)
                verified = percent
                return if (percent == null) mapOf("available" to false)
                    else mapOf("available" to true, "percent" to percent)
            }
        }
        LiteRtLmModel.create(engine, "local_gemma").use { model ->
            val agent = LlmAgent(
                name = "android_probe",
                model = model,
                tools = listOf(statusTool),
                instruction = Instruction(
                    "You can answer using one read-only tool, get_battery_level. Check it for a live battery question. " +
                    "Use the exact value from Android or say it was unavailable. Never guess or mention internal steps."
                )
            )
            var final = ""
            InMemoryRunner(agent).use { runner ->
                runBlocking {
                    withTimeout(50_000L) {
                        runner.runAsync(
                            userId = "local-test", sessionId = "battery-probe",
                            newMessage = Content(role = Role.USER, parts = listOf(Part(text = "What is my battery percentage right now?"))),
                            runConfig = RunConfig(maxLlmCalls = 4)
                        ).collect { event ->
                            if (live.asBoolean && event.author == agent.name && event.isFinalResponse)
                                final = event.content?.text()?.trim().orEmpty()
                        }
                    }
                }
            }
            val observed = verified
            when {
                !live.asBoolean -> "Test cancelled."
                observed == null -> "The agent did not verify a battery value."
                requests != 1 -> "The agent repeated the tool request. Android reported ${observed}%."
                final.length !in 1..240 || !Regex("(?<![0-9])$observed\\s*(?:%|percent\\b)", RegexOption.IGNORE_CASE).containsMatchIn(final) ->
                    "Android reported ${observed}%, but the agent’s final reply could not be verified."
                else -> "Verified Android battery: ${observed}%."
            }
        }
    }

    private fun readBattery(context: Context): Int? = context.getSystemService(BatteryManager::class.java)
        ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
}
