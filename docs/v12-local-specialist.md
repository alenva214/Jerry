# Offline decimal specialist in the v12 preview

Gemma can delegate a narrow arithmetic request to a local [Google ADK Kotlin AgentTool child](https://github.com/google/adk-kotlin/blob/711c0e607766752ff7311aeb64590bc56ee26ba9/core/src/commonMain/kotlin/com/google/adk/kt/tools/AgentTool.kt). The existing ADK dependency is Apache-2.0; this change adds no dependency or model download.

The child receives only typed decimal operands and one of four operations. It uses deterministic BigDecimal arithmetic rather than a second LLM. It does not receive app tools, plugins, or the parent's chat transcript, and cannot read files, use the internet, or change phone state. The root model writes the final chat reply; Thinking records a label, not operands or output. Division by zero is reported as unavailable, and a rounded non-terminating quotient is marked approximate.

Host checks cover the arithmetic and wiring, and an earlier separate ADK host proof used simulated model routing. This does not establish that real Gemma consistently picks the child on a handset. This is one bounded specialist, not a general research or autonomy system.
