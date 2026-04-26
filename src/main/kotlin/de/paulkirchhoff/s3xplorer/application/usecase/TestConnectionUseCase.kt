package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.ConnectionStatus
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.domain.port.ConnectionTestPort
import de.paulkirchhoff.s3xplorer.domain.port.CredentialStorePort

class TestConnectionUseCase(
    private val connectionTest: ConnectionTestPort,
    private val credentials: CredentialStorePort,
) {
    suspend operator fun invoke(connection: StorageConnection): ConnectionStatus {
        val secrets = credentials.loadCredentials(connection.credentialsRef)
            ?: return ConnectionStatus.Failed(StorageError.Authentication)
        return connectionTest.test(connection, secrets)
    }
}
