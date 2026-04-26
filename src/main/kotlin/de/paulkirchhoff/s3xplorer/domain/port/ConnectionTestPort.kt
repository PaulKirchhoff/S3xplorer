package de.paulkirchhoff.s3xplorer.domain.port

import de.paulkirchhoff.s3xplorer.domain.model.ConnectionStatus
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection

/**
 * Performs a minimal round-trip against an endpoint to classify its reachability
 * and the validity of the provided credentials (see R2).
 */
interface ConnectionTestPort {
    suspend fun test(connection: StorageConnection, credentials: Credentials): ConnectionStatus
}
