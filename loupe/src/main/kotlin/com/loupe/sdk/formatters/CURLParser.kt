package com.loupe.sdk.formatters

data class CURLParsed(
    val url: String,
    val method: String,
    val headers: List<Pair<String, String>>,
    val body: String
)

object CURLParser {

    fun parse(input: String): CURLParsed? {
        val cleaned = input.replace("\\\n", " ").trim()
        val tokens = tokenize(cleaned)
        if (tokens.isEmpty()) return null

        var i = 0
        if (tokens[i].lowercase() == "curl") i++

        var url = ""
        var method = ""
        val headers = mutableListOf<Pair<String, String>>()
        var body = ""

        while (i < tokens.size) {
            when (val tok = tokens[i]) {
                "-X", "--request" -> {
                    i++
                    if (i < tokens.size) method = tokens[i].uppercase()
                }
                "-H", "--header" -> {
                    i++
                    if (i < tokens.size) {
                        val raw = tokens[i]
                        val colon = raw.indexOf(':')
                        if (colon >= 0) {
                            val k = raw.substring(0, colon).trim()
                            val v = raw.substring(colon + 1).trim()
                            headers.add(k to v)
                        }
                    }
                }
                "-d", "--data", "--data-raw", "--data-binary", "--data-urlencode" -> {
                    i++
                    if (i < tokens.size) {
                        body = tokens[i]
                        if (method.isEmpty()) method = "POST"
                    }
                }
                "--url" -> {
                    i++
                    if (i < tokens.size) url = tokens[i]
                }
                "-A", "--user-agent" -> {
                    i++
                    if (i < tokens.size) headers.add("User-Agent" to tokens[i])
                }
                "-e", "--referer" -> {
                    i++
                    if (i < tokens.size) headers.add("Referer" to tokens[i])
                }
                "-b", "--cookie" -> {
                    i++
                    if (i < tokens.size) headers.add("Cookie" to tokens[i])
                }
                "-I", "--head" -> method = "HEAD"
                "-G", "--get" -> method = "GET"
                "-u", "--user", "-o", "--output", "-K", "--config",
                "--cacert", "--cert", "--key", "--proxy", "-x",
                "--connect-timeout", "--max-time", "-m" -> i++
                "-L", "--location", "-k", "--insecure", "-s", "--silent",
                "-v", "--verbose", "-i", "--include", "--compressed",
                "-f", "--fail", "-n", "--netrc" -> { /* skip boolean flags */ }
                else -> {
                    if (url.isEmpty() && !tok.startsWith("-")) url = tok
                }
            }
            i++
        }

        if (method.isEmpty()) method = "GET"
        if (url.isEmpty()) return null
        return CURLParsed(url = url, method = method, headers = headers, body = body)
    }

    fun tokenize(input: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inSingle = false
        var inDouble = false
        var escapeNext = false
        var hasToken = false

        for (ch in input) {
            if (escapeNext) {
                current.append(ch)
                escapeNext = false
                hasToken = true
                continue
            }
            if (ch == '\\' && !inSingle) {
                escapeNext = true
                continue
            }
            if (ch == '\'' && !inDouble) {
                inSingle = !inSingle
                hasToken = true
                continue
            }
            if (ch == '"' && !inSingle) {
                inDouble = !inDouble
                hasToken = true
                continue
            }
            if (ch.isWhitespace() && !inSingle && !inDouble) {
                if (hasToken) {
                    tokens.add(current.toString())
                    current.clear()
                    hasToken = false
                }
                continue
            }
            current.append(ch)
            hasToken = true
        }
        if (hasToken) tokens.add(current.toString())
        return tokens
    }
}
