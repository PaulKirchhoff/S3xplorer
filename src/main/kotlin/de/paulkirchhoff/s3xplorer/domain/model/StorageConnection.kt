package de.paulkirchhoff.s3xplorer.domain.model

/**
 * A configured storage endpoint. Contains only non-sensitive metadata plus a
 * [credentialsRef] that points to the actual access/secret keys held in the
 * secret store. Never place [Credentials] in this aggregate.
 */
data class StorageConnection(
    val id: ConnectionId,
    val displayName: String,
    val endpoint: Endpoint,
    val region: String?,
    val pathStyle: Boolean,
    val credentialsRef: CredentialsRef,
) {
    init {
        require(displayName.isNotBlank()) { "Display name must not be blank" }
    }
}
