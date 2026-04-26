package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.domain.port.CredentialStorePort
import de.paulkirchhoff.s3xplorer.domain.port.StorageBrowserPort

class ListBucketsUseCase(
    private val browser: StorageBrowserPort,
    private val credentials: CredentialStorePort,
) {
    suspend operator fun invoke(connection: StorageConnection): Outcome<List<Bucket>, StorageError> {
        val secrets = credentials.loadCredentials(connection.credentialsRef)
            ?: return Outcome.err(StorageError.Authentication)
        return browser.listBuckets(connection, secrets)
    }
}
