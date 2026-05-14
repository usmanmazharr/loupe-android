package com.loupe.sdk.formatters

import org.junit.Assert.*
import org.junit.Test

class CURLParserTest {

    @Test
    fun `parse simple GET`() {
        val result = CURLParser.parse("curl https://api.example.com/users")
        assertNotNull(result)
        assertEquals("https://api.example.com/users", result!!.url)
        assertEquals("GET", result.method)
        assertTrue(result.headers.isEmpty())
        assertEquals("", result.body)
    }

    @Test
    fun `parse POST with data`() {
        val result = CURLParser.parse("""curl -X POST -d '{"key":"value"}' https://api.example.com/posts""")
        assertNotNull(result)
        assertEquals("https://api.example.com/posts", result!!.url)
        assertEquals("POST", result.method)
        assertEquals("""{"key":"value"}""", result.body)
    }

    @Test
    fun `parse with headers`() {
        val result = CURLParser.parse("""curl -H "Content-Type: application/json" -H "Authorization: Bearer token" https://api.example.com""")
        assertNotNull(result)
        assertEquals(2, result!!.headers.size)
        assertEquals("Content-Type" to "application/json", result.headers[0])
        assertEquals("Authorization" to "Bearer token", result.headers[1])
    }

    @Test
    fun `parse data-raw implies POST`() {
        val result = CURLParser.parse("""curl --data-raw '{"test":true}' https://example.com""")
        assertNotNull(result)
        assertEquals("POST", result!!.method)
        assertEquals("""{"test":true}""", result.body)
    }

    @Test
    fun `parse HEAD method`() {
        val result = CURLParser.parse("curl -I https://example.com")
        assertNotNull(result)
        assertEquals("HEAD", result!!.method)
    }

    @Test
    fun `parse with line continuation`() {
        val result = CURLParser.parse("curl \\\nhttps://example.com \\\n-X PUT")
        assertNotNull(result)
        assertEquals("https://example.com", result!!.url)
        assertEquals("PUT", result.method)
    }

    @Test
    fun `returns null for empty input`() {
        assertNull(CURLParser.parse(""))
        assertNull(CURLParser.parse("   "))
    }

    @Test
    fun `returns null for no URL`() {
        assertNull(CURLParser.parse("curl -X GET"))
    }

    @Test
    fun `tokenize handles single quotes`() {
        val tokens = CURLParser.tokenize("hello 'world foo' bar")
        assertEquals(listOf("hello", "world foo", "bar"), tokens)
    }

    @Test
    fun `tokenize handles double quotes`() {
        val tokens = CURLParser.tokenize("""hello "world foo" bar""")
        assertEquals(listOf("hello", "world foo", "bar"), tokens)
    }

    @Test
    fun `tokenize handles escaped characters`() {
        val tokens = CURLParser.tokenize("""hello\ world foo""")
        assertEquals(listOf("hello world", "foo"), tokens)
    }

    @Test
    fun `parse user-agent flag`() {
        val result = CURLParser.parse("""curl -A "MyAgent/1.0" https://example.com""")
        assertNotNull(result)
        assertEquals(listOf("User-Agent" to "MyAgent/1.0"), result!!.headers)
    }

    @Test
    fun `parse cookie flag`() {
        val result = CURLParser.parse("""curl -b "session=abc123" https://example.com""")
        assertNotNull(result)
        assertEquals(listOf("Cookie" to "session=abc123"), result!!.headers)
    }
}
