# Local multimodal agent trial

The current model already supports pixels. The Google ADK Kotlin adapter at [711c0e6](https://github.com/google/adk-kotlin/blob/711c0e607766752ff7311aeb64590bc56ee26ba9/litertlm/src/commonJvmAndroidMain/kotlin/com/google/adk/kt/litertlm/LiteRtLmConversationDto.kt) (Apache-2.0) transforms an inline image Blob into LiteRT-LM ImageBytes. Use the same shared ADK runner with a bounded PNG part attached to the current user's text, rather than a different keyword command or external image service. No new dependency or upstream source copied.

Image input is available only from existing user-selected or consented image context. Tool and cloud authority is disabled for the whole image turn, so visible text cannot invoke phone actions or send the image off device. Ask a separate text-only action request after clearing the image. Existing local media retention and profile boundaries remain in force.

An Android 35 test creates a synthetic label bitmap, asks the actual pinned Gemma to read it using the common entry, and checks the visible label and zero tool calls. No private screen, live provider, camera, or physical handset is involved. This direct runner fixture does not prove the separate mini/full/voice UI injection paths.
