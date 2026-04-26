package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class CredentialsRefTest {

    @Test
    fun `accepts a non-blank value`() {
        assertEquals("ref-1", CredentialsRef("ref-1").value)
    }

    @Test
    fun `rejects blank value`() {
        assertThrows<IllegalArgumentException> { CredentialsRef("") }
        assertThrows<IllegalArgumentException> { CredentialsRef("   ") }
    }

    @Test
    fun `forConnection derives ref from connection id`() {
        val id = ConnectionId("conn-42")
        assertEquals("conn-42", CredentialsRef.forConnection(id).value)
    }
}
