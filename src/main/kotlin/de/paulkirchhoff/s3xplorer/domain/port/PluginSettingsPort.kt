package de.paulkirchhoff.s3xplorer.domain.port

import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection

/**
 * Persistence of non-sensitive plugin configuration (the list of configured
 * connections and their metadata). Credentials must never pass through this
 * port — they belong to [CredentialStorePort].
 */
interface PluginSettingsPort {
    suspend fun loadConnections(): List<StorageConnection>
    suspend fun saveConnections(connections: List<StorageConnection>)
}
