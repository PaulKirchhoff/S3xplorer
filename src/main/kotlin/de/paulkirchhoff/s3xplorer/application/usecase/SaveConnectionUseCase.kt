package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.port.CredentialStorePort
import de.paulkirchhoff.s3xplorer.domain.port.PluginSettingsPort

/**
 * Persists a connection together with its credentials. The credential write
 * happens first so that a later failure when writing settings does not leave
 * an entry in the settings list that references a missing secret.
 */
class SaveConnectionUseCase(
    private val settings: PluginSettingsPort,
    private val credentials: CredentialStorePort,
) {
    suspend operator fun invoke(connection: StorageConnection, secrets: Credentials) {
        credentials.storeCredentials(connection.credentialsRef, secrets)
        val remaining = settings.loadConnections().filterNot { it.id == connection.id }
        settings.saveConnections(remaining + connection)
    }
}
