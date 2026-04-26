package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class StorageConnectionTest {

    private fun connection(displayName: String) = StorageConnection(
        id = ConnectionId("id-1"),
        displayName = displayName,
        endpoint = Endpoint("https://example.com"),
        region = "us-east-1",
        pathStyle = true,
        credentialsRef = CredentialsRef("ref-1"),
    )

    @Test
    fun `accepts a valid connection`() {
        connection("My Ceph")
    }

    @Test
    fun `rejects blank display name`() {
        assertThrows<IllegalArgumentException> { connection("") }
        assertThrows<IllegalArgumentException> { connection("   ") }
    }
}
