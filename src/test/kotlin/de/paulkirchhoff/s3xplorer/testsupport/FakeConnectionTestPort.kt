package de.paulkirchhoff.s3xplorer.testsupport

import de.paulkirchhoff.s3xplorer.domain.model.ConnectionStatus
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.port.ConnectionTestPort

class FakeConnectionTestPort(
    private var result: ConnectionStatus = ConnectionStatus.Ok,
) : ConnectionTestPort {

    data class TestCall(
        val connection: StorageConnection,
        val credentials: Credentials,
    )

    val calls: MutableList<TestCall> = mutableListOf()

    fun respondWith(status: ConnectionStatus) {
        result = status
    }

    override suspend fun test(
        connection: StorageConnection,
        credentials: Credentials,
    ): ConnectionStatus {
        calls += TestCall(connection, credentials)
        return result
    }
}
