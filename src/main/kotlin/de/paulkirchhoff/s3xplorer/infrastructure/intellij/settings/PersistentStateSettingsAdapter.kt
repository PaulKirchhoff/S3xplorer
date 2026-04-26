package de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings

import de.paulkirchhoff.s3xplorer.domain.model.ConnectionId
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef
import de.paulkirchhoff.s3xplorer.domain.model.Endpoint
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.port.PluginSettingsPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Maps the Domain [StorageConnection] aggregate to and from the flat XML-shaped
 * [S3xplorerSettings.ConnectionEntry] record.
 *
 * Invalid entries (e.g. a blank endpoint URL introduced by manual config-file
 * tampering or an older plugin version) are silently skipped on load so the
 * user sees their remaining valid connections instead of a hard failure.
 */
class PersistentStateSettingsAdapter(
    private val settings: S3xplorerSettings,
) : PluginSettingsPort {

    override suspend fun loadConnections(): List<StorageConnection> =
        withContext(Dispatchers.IO) {
            settings.state.connections.mapNotNull { it.toDomainOrNull() }
        }

    override suspend fun saveConnections(connections: List<StorageConnection>) {
        withContext(Dispatchers.IO) {
            settings.replaceConnections(connections.map { it.toEntry() })
        }
    }

    private fun S3xplorerSettings.ConnectionEntry.toDomainOrNull(): StorageConnection? = runCatching {
        StorageConnection(
            id = ConnectionId(id),
            displayName = displayName,
            endpoint = Endpoint(endpoint),
            region = region,
            pathStyle = pathStyle,
            credentialsRef = CredentialsRef(credentialsRef.ifEmpty { id }),
        )
    }.getOrNull()

    private fun StorageConnection.toEntry(): S3xplorerSettings.ConnectionEntry =
        S3xplorerSettings.ConnectionEntry().also {
            it.id = id.value
            it.displayName = displayName
            it.endpoint = endpoint.url
            it.region = region
            it.pathStyle = pathStyle
            it.credentialsRef = credentialsRef.value
        }
}
