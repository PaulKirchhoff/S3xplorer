package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EndpointTest {

    @Test
    fun `accepts https url`() {
        assertTrue(Endpoint("https://example.com").isHttps)
    }

    @Test
    fun `accepts http url`() {
        assertFalse(Endpoint("http://example.com").isHttps)
    }

    @Test
    fun `rejects blank url`() {
        assertThrows<IllegalArgumentException> { Endpoint("") }
        assertThrows<IllegalArgumentException> { Endpoint("   ") }
    }

    @Test
    fun `rejects unsupported scheme`() {
        assertThrows<IllegalArgumentException> { Endpoint("ftp://example.com") }
    }

    @Test
    fun `rejects url without scheme`() {
        assertThrows<IllegalArgumentException> { Endpoint("example.com") }
    }
}
