package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.domain.port.CredentialStorePort
import de.paulkirchhoff.s3xplorer.domain.port.StorageBrowserPort

class BrowseObjectsUseCase(
    private val browser: StorageBrowserPort,
    private val credentials: CredentialStorePort,
) {
    suspend operator fun invoke(
        connection: StorageConnection,
        bucket: BucketName,
        prefix: ObjectKey?,
        continuationToken: String? = null,
    ): Outcome<ObjectListing, StorageError> {
        val secrets = credentials.loadCredentials(connection.credentialsRef)
            ?: return Outcome.err(StorageError.Authentication)
        return browser.listObjects(connection, secrets, bucket, prefix, continuationToken)
    }
}
