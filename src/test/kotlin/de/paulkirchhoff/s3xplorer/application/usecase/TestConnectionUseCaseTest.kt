package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.ConnectionStatus
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.testsupport.FakeConnectionTestPort
import de.paulkirchhoff.s3xplorer.testsupport.FakeCredentialStorePort
import de.paulkirchhoff.s3xplorer.testsupport.sampleConnection
import de.paulkirchhoff.s3xplorer.testsupport.sampleCredentials
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class TestConnectionUseCaseTest {

    @Test
    fun `returns Authentication failure when credentials are missing`() = runBlocking {
        val useCase = TestConnectionUseCase(
            connectionTest = FakeConnectionTestPort(),
            credentials = FakeCredentialStorePort(),
        )

        val status = useCase(sampleConnection())

        assertEquals(ConnectionStatus.Failed(StorageError.Authentication), status)
    }

    @Test
    fun `delegates to port with connection and credentials`() = runBlocking {
        val conn = sampleConnection()
        val creds = sampleCredentials()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, creds) }
        val port = FakeConnectionTestPort(result = ConnectionStatus.Ok)
        val useCase = TestConnectionUseCase(port, credStore)

        val status = useCase(conn)

        assertEquals(ConnectionStatus.Ok, status)
        assertEquals(1, port.calls.size)
        assertEquals(conn, port.calls[0].connection)
        assertEquals(creds, port.calls[0].credentials)
    }

    @Test
    fun `propagates a port failure`() = runBlocking {
        val conn = sampleConnection()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, sampleCredentials()) }
        val failure = ConnectionStatus.Failed(StorageError.EndpointUnreachable)
        val port = FakeConnectionTestPort(result = failure)
        val useCase = TestConnectionUseCase(port, credStore)

        assertEquals(failure, useCase(conn))
    }
}
