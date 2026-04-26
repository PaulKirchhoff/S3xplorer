package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.testsupport.FakeCredentialStorePort
import de.paulkirchhoff.s3xplorer.testsupport.FakePluginSettingsPort
import de.paulkirchhoff.s3xplorer.testsupport.sampleConnection
import de.paulkirchhoff.s3xplorer.testsupport.sampleCredentials
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveConnectionUseCaseTest {

    @Test
    fun `persists credentials and connection`() = runBlocking {
        val settings = FakePluginSettingsPort()
        val credStore = FakeCredentialStorePort()
        val useCase = SaveConnectionUseCase(settings, credStore)
        val conn = sampleConnection(id = "conn-1")
        val creds = sampleCredentials()

        useCase(conn, creds)

        assertEquals(listOf(conn), settings.current())
        assertEquals(creds, credStore.peek(conn.credentialsRef))
    }

    @Test
    fun `replaces an existing connection with the same id`() = runBlocking {
        val original = sampleConnection(id = "conn-1", displayName = "Old")
        val updated = sampleConnection(id = "conn-1", displayName = "New")
        val settings = FakePluginSettingsPort(initial = listOf(original))
        val useCase = SaveConnectionUseCase(settings, FakeCredentialStorePort())

        useCase(updated, sampleCredentials())

        assertEquals(listOf(updated), settings.current())
    }

    @Test
    fun `keeps other connections untouched when adding a new one`() = runBlocking {
        val other = sampleConnection(id = "conn-other")
        val newOne = sampleConnection(id = "conn-new")
        val settings = FakePluginSettingsPort(initial = listOf(other))
        val useCase = SaveConnectionUseCase(settings, FakeCredentialStorePort())

        useCase(newOne, sampleCredentials())

        val after = settings.current()
        assertEquals(2, after.size)
        assertTrue(other in after)
        assertTrue(newOne in after)
    }
}
