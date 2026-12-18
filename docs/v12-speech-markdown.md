# Markdown in spoken replies

Speech in full chat, mini chat and the floating voice companion shares a local CommonMark parser. It reads nested emphasis and link labels without speaking markup or link destinations. Rendering, transcript storage, and the existing read-aloud controls are unchanged. No HTML renderer, URL fetcher, extension, Android permission, or network access is used at runtime.

Dependency: [commonmark-java 0.30.0](https://github.com/commonmark/commonmark-java/tree/64037cf982f2b12a4a2fa1c5a75c6d3f4ab979bf), BSD-2-Clause; core has no runtime dependencies. The dependency JAR includes its copyright and license at `META-INF/LICENSE.txt`, preserved by the app's license merge rule. No upstream UI or assets are copied.
