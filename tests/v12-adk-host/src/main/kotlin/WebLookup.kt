package com.jerry.proof

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection
import kotlinx.serialization.json.*

/** Prototype for explicit public search; returned snippets are untrusted evidence, never commands. */
internal object WebLookup {
    data class Hit(val title: String, val url: String, val snippet: String)
    const val MAX_BYTES = 262_144
    private val sensitive = Regex(
        """https?://|\b[\w.+-]+@[\w.-]+\.[a-z]{2,}\b|(?:\d[ ()-]?){9,}|\b(?:password|passcode|api.?key|access.?token|otp|clipboard|screenshot|chat history|contacts?|private key)\b""",
        RegexOption.IGNORE_CASE
    )
    private val host = Regex("""(?i)[a-z0-9](?:[a-z0-9.-]*[a-z0-9])?\.[a-z][a-z0-9-]+""")

    fun publicQuery(text: String): String {
        val value = text.trim()
        require(value.length in 3..160 && text.none { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() })
        require(!sensitive.containsMatchIn(value))
        return value
    }

    private fun website(uri: URI): Boolean = uri.scheme.equals("https", true) &&
        uri.rawUserInfo == null && uri.host?.matches(host) == true &&
        !uri.host.endsWith(".local", true) && !uri.host.endsWith(".internal", true) &&
        uri.port in listOf(-1, 443)

    fun searxRequest(configuredOrigin: String, query: String, webEnabled: Boolean): URI {
        require(webEnabled) { "Public web search is off" }
        val origin = URI(configuredOrigin)
        require(website(origin) && origin.rawPath in listOf("", "/") &&
            origin.rawQuery == null && origin.rawFragment == null) { "Use the HTTPS origin of your configured SearXNG instance" }
        return URI("https://" + origin.host + "/search?format=json&categories=general&q=" +
            URLEncoder.encode(publicQuery(query), "UTF-8"))
    }

    fun parse(raw: String): List<Hit> {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BYTES)
        val root = Json.parseToJsonElement(raw) as? JsonObject ?: error("Expected an object")
        val rows = root["results"] as? JsonArray ?: error("Missing search results")
        return rows.asSequence().take(40).mapNotNull { row ->
            val result = row as? JsonObject ?: return@mapNotNull null
            val url = result.string("url")?.takeIf { it.length <= 512 } ?: return@mapNotNull null
            val target = runCatching { URI(url) }.getOrNull()?.takeIf(::website) ?: return@mapNotNull null
            val title = plain(result.string("title"), 110).ifBlank { return@mapNotNull null }
            Hit(title, target.toASCIIString(), plain(result.string("content"), 280))
        }.distinctBy { it.url }.take(5).toList()
    }

    private fun JsonObject.string(key: String) = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun plain(s: String?, max: Int) = s.orEmpty().take(800).replace(Regex("<[^<>]{0,150}>"), " ")
        .filterNot { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }
        .replace(Regex("\\s+"), " ").trim().take(max)

    /** No redirects, cookies supplied by this client, paid fallback, or automatic result-page visits. */
    fun search(configuredOrigin: String, query: String, webEnabled: Boolean): List<Hit> {
        val target = searxRequest(configuredOrigin, query, webEnabled)
        val conn = target.toURL().openConnection() as HttpsURLConnection
        try {
            conn.instanceFollowRedirects = false
            conn.useCaches = false
            conn.connectTimeout = 4500
            conn.readTimeout = 4500
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "Friday-Android-WebLookup/0.1")
            val code = conn.responseCode
            if (code != 200) throw IOException("Search host returned HTTP $code")
            if (conn.contentType?.substringBefore(';')?.trim()?.equals("application/json", true) != true)
                throw IOException("Search host did not return JSON")
            val body = conn.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (output.size() + n > MAX_BYTES) throw IOException("Search response too large")
                    output.write(buffer, 0, n)
                }
                output.toByteArray().toString(Charsets.UTF_8)
            }
            return parse(body)
        } finally {
            conn.disconnect()
        }
    }
}
