# v12 host proof, not the Android app

Run `mvn -B -f tests/v12-adk-host/pom.xml compile exec:java` on JDK 21. This standalone fixture runs the published Google ADK 2.1.0 JVM runner with model doubles. It asserts that the controller can invoke a specialist through AgentTool, receive its result as a tool response, and produce one final answer. It uses no API keys, network calls at runtime, device permissions, or live phone tools.

## Product contract

- Voice transcript, floating mini chat and full chat must invoke the same profile-aware runtime. Gemma identifies tasks and selects existing local functions. Each function returns a verified result, a handoff, a failure, or an uncertain effect.
- Gemma may request a bounded read-only specialist or delegate an eligible reasoning task to configured OpenRouter Free when automatic cloud is enabled. OpenRouter can do the reasoning heavy lifting, not operate Android or authorize actions. Report fallback honestly when it is unavailable.
- The final reply comes from observed tool results and the model's answer, never raw plans. Do not replay uncertain side effects. A receipt is not itself authorization.
- No Android path, real Gemma, actual OpenRouter call or tested phone upgrade is provided by this fixture. Do not label this proof or any incidental Android build as a v12 release.

The final-output fixture renders only the controller’s final text, excluding structured tool calls, tool results, child events, and thought-marked parts. Screenshot is an Android acceptance fixture, not a host feature: require native MediaProjection consent, report captured only after receiving a valid bitmap, never send the image to a cloud model, and test consent denial in all three entry points.
