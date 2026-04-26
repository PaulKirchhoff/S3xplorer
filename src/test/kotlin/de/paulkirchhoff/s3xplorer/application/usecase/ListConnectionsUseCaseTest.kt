package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.testsupport.FakePluginSettingsPort
import de.paulkirchhoff.s3xplorer.testsupport.sampleConnection
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ListConnectionsUseCaseTest {

    @Test
    fun `returns the stored connections`() = runBlocking {
        val conn = sampleConnection()
        val useCase = ListConnectionsUseCase(FakePluginSettingsPort(initial = listOf(conn)))

        assertEquals(listOf(conn), useCase())
    }

    @Test
    fun `returns an empty list when nothing is stored`() = runBlocking {
        val useCase = ListConnectionsUseCase(FakePluginSettingsPort())

        assertEquals(emptyList<StorageConnection>(), useCase())
    }
}
