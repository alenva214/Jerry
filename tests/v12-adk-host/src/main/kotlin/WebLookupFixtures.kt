package com.jerry.proof

internal fun runWebFixtures() {
    val host = "https://search.example.org"
    fun reject(name: String, body: () -> Any?) {
        check(runCatching(body).isFailure) { "Expected rejection: $name" }
        println("PASS web /$name")
    }
    val request = WebLookup.searxRequest(host, "Android & Kotlin", true)
    check(request.host == "search.example.org" && request.rawQuery.endsWith("Android+%26+Kotlin"))
    println("PASS web / encoding")
    reject("disabled") { WebLookup.searxRequest(host, "Public search", false) }
    reject("non-HTTPS") { WebLookup.searxRequest("http://search.example.org", "Public search", true) }
    reject("userinfo") { WebLookup.searxRequest("https://user@search.example.org", "Public search", true) }
    reject("IP literal") { WebLookup.searxRequest("https://127.0.0.1", "Public search", true) }
    reject("private query") { WebLookup.searxRequest(host, "my API key", true) }
    reject("email query") { WebLookup.searxRequest(host, "look up a@example.org", true) }
    reject("control characters") { WebLookup.searxRequest(host, "line\nline", true) }
    reject("oversized query") { WebLookup.searxRequest(host, "x".repeat(161), true) }
    reject("wrong schema") { WebLookup.parse("""{"message":"failure"}""") }
    reject("invalid JSON") { WebLookup.parse("not JSON") }
    reject("oversized result") { WebLookup.parse("x".repeat(WebLookup.MAX_BYTES + 1)) }
    check(WebLookup.parse("""{"results":[]}""").isEmpty())
    println("PASS web / valid empty result")
    val hits = WebLookup.parse("""{"results":[
        {"title":"<b>Android</b>", "url":"https://developer.android.com/", "content":"<i>Documentation</i>"},
        {"title":"duplicate", "url":"https://developer.android.com/"},
        {"title":"bad", "url":"javascript:alert(1)"},
        {"title":"bad", "url":"http://example.org/"},
        {"title":"bad", "url":"https://unknown@site.example.org/"},
        null]}""")
    check(hits == listOf(WebLookup.Hit("Android", "https://developer.android.com/", "Documentation")))
    println("PASS web / unsafe links filtered, duplicate removed, display markup stripped")
    check(WebLookup.parse("{\"results\":["+(1..9).joinToString(",") {
        """{"title":"Source $it","url":"https://example.org/$it"}"""
    }+"]}").size == 5)
    println("PASS web / bounded source count")
}
