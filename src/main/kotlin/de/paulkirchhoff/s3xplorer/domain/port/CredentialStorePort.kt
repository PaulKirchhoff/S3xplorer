package de.paulkirchhoff.s3xplorer.domain.port

import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef

/**
 * Secret-store access for access/secret keys. The infrastructure implementation
 * is expected to use IntelliJ's Password Safe, never ordinary state persistence
 * (see ADR-0007 and Rule 5 in CLAUDE.md).
 */
interface CredentialStorePort {
    suspend fun loadCredentials(ref: CredentialsRef): Credentials?
    suspend fun storeCredentials(ref: CredentialsRef, credentials: Credentials)
    suspend fun deleteCredentials(ref: CredentialsRef)
}
