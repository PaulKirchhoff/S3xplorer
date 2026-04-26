package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class ConnectionIdTest {

    @Test
    fun `accepts a non-blank value`() {
        assertEquals("abc", ConnectionId("abc").value)
    }

    @Test
    fun `rejects an empty value`() {
        assertThrows<IllegalArgumentException> { ConnectionId("") }
    }

    @Test
    fun `rejects a whitespace-only value`() {
        assertThrows<IllegalArgumentException> { ConnectionId("   ") }
    }

    @Test
    fun `random produces distinct ids`() {
        assertNotEquals(ConnectionId.random(), ConnectionId.random())
    }
}
