package de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings

import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.testsupport.sampleConnection
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class PersistentStateSettingsAdapterTest {

    @Test
    fun `round trips a connection through the settings state`() = runBlocking {
        val settings = S3xplorerSettings()
        val adapter = PersistentStateSettingsAdapter(settings)
        val conn = sampleConnection(id = "conn-1", displayName = "Test")

        adapter.saveConnections(listOf(conn))

        assertEquals(listOf(conn), adapter.loadConnections())
    }

    @Test
    fun `skips entries with invalid data on load`() = runBlocking {
        val settings = S3xplorerSettings()
        settings.replaceConnections(
            listOf(
                S3xplorerSettings.ConnectionEntry().apply {
                    id = "broken"
                    displayName = "broken"
                    endpoint = "" // invalid: Endpoint requires http:// or https://
                    credentialsRef = "broken"
                },
            ),
        )
        val adapter = PersistentStateSettingsAdapter(settings)

        assertEquals(emptyList<StorageConnection>(), adapter.loadConnections())
    }

    @Test
    fun `falls back to connection id when credentialsRef is empty`() = runBlocking {
        val settings = S3xplorerSettings()
        settings.replaceConnections(
            listOf(
                S3xplorerSettings.ConnectionEntry().apply {
                    id = "conn-abc"
                    displayName = "name"
                    endpoint = "https://example.com"
                    credentialsRef = "" // legacy or manually-edited config
                    pathStyle = true
                },
            ),
        )
        val adapter = PersistentStateSettingsAdapter(settings)

        val loaded = adapter.loadConnections()

        assertEquals(1, loaded.size)
        assertEquals("conn-abc", loaded.single().credentialsRef.value)
    }

    @Test
    fun `save replaces existing entries`() = runBlocking {
        val settings = S3xplorerSettings()
        val adapter = PersistentStateSettingsAdapter(settings)
        val first = sampleConnection(id = "conn-1", displayName = "first")
        val second = sampleConnection(id = "conn-2", displayName = "second")

        adapter.saveConnections(listOf(first))
        adapter.saveConnections(listOf(second))

        assertEquals(listOf(second), adapter.loadConnections())
    }
}
