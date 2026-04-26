package de.paulkirchhoff.s3xplorer.domain.model

/**
 * Identifier that resolves to a [Credentials] record in the secret store.
 * Kept separate from [ConnectionId] so that credentials can, in principle,
 * be shared or rotated independently of a specific connection entry.
 */
@JvmInline
value class CredentialsRef(val value: String) {
    init {
        require(value.isNotBlank()) { "CredentialsRef must not be blank" }
    }

    companion object {
        fun forConnection(id: ConnectionId): CredentialsRef = CredentialsRef(id.value)
    }
}
