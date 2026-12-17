package com.jerry.pet

import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.models.LlmRequest
import com.google.adk.kt.models.LlmResponse
import com.google.adk.kt.models.Model
import com.google.adk.kt.tools.AgentTool
import com.google.adk.kt.tools.ToolContext
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Role
import com.google.adk.kt.types.Schema
import com.google.adk.kt.types.Type
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.json.JSONObject

/** Task-specific ADK child with a deterministic backend, no access to the OS, network, or another LLM. */
internal object AgentMathSpecialist {
    fun tool(live: () -> Boolean, record: (Boolean) -> Unit): AgentTool {
        val once = AtomicBoolean()
        val fields = listOf("left", "operation", "right")
        val oneString = Schema(type = Type.STRING)
        val schema = Schema(type = Type.OBJECT, properties = fields.associateWith { oneString }, required = fields)
        val model = object : Model {
            override val name = "local_decimal_worker"
            override fun generateContent(request: LlmRequest, stream: Boolean): Flow<LlmResponse> {
                val data = request.contents.lastOrNull { it.role == Role.USER }?.text()
                val result = if (!live() || data == null || data.length > 180) AgentArithmetic.INVALID else try {
                    val obj = JSONObject(data)
                    val args = obj.keys().asSequence().associateWith { obj.opt(it) }
                    AgentArithmetic.calculate(args)
                } catch (_: org.json.JSONException) { AgentArithmetic.INVALID }
                return flowOf(LlmResponse(content = Content(role = Role.MODEL, parts = listOf(Part(text = result)))))
            }
        }
        val child = LlmAgent(name = "calculate_with_specialist",
            description = "Use for decimal arithmetic. Send left and right as decimal strings and operation as add, subtract, multiply, or divide.",
            model = model, instruction = Instruction("Return the locally computed result only."), inputSchema = schema)
        return object : AgentTool(child, includePlugins = false) {
            override suspend fun run(context: ToolContext, args: Map<String, Any?>): String {
                if (!live() || !AgentArithmetic.valid(args) || !once.compareAndSet(false, true))
                    return AgentArithmetic.INVALID
                val result = super.run(context, args)
                if (!live()) return AgentArithmetic.INVALID
                record(result.startsWith("Result: ") || result.startsWith("Approximately "))
                return result
            }
        }
    }
}
