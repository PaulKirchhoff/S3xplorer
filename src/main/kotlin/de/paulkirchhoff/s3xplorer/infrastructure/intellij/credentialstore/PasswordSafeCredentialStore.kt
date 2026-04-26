package de.paulkirchhoff.s3xplorer.infrastructure.intellij.credentialstore

import com.intellij.credentialStore.CredentialAttributes
import com.intellij.credentialStore.generateServiceName
import com.intellij.ide.passwordSafe.PasswordSafe
import com.intellij.openapi.components.Service
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef
import de.paulkirchhoff.s3xplorer.domain.model.SecretValue
import de.paulkirchhoff.s3xplorer.domain.port.CredentialStorePort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.intellij.credentialStore.Credentials as IjCredentials

/**
 * [CredentialStorePort] backed by IntelliJ's Password Safe.
 *
 * The access key is stored as the IntelliJ "user name" and the secret key as
 * the "password" for a per-[CredentialsRef] [CredentialAttributes] entry.
 * Entries are scoped under the `"S3xplorer"` subsystem via [generateServiceName],
 * so they cannot collide with other plugins using Password Safe.
 *
 * All calls run on [Dispatchers.IO] to keep the port suspend-contract EDT-safe:
 * the underlying store can delegate to the OS keychain, which may block briefly.
 */
@Service(Service.Level.APP)
class PasswordSafeCredentialStore : CredentialStorePort {

    override suspend fun loadCredentials(ref: CredentialsRef): Credentials? =
        withContext(Dispatchers.IO) {
            val ij = PasswordSafe.instance.get(attributesFor(ref))
            ij?.toDomainOrNull()
        }

    override suspend fun storeCredentials(ref: CredentialsRef, credentials: Credentials) {
        withContext(Dispatchers.IO) {
            val ij = IjCredentials(
                credentials.accessKey.reveal(),
                credentials.secretKey.reveal(),
            )
            PasswordSafe.instance.set(attributesFor(ref), ij)
        }
    }

    override suspend fun deleteCredentials(ref: CredentialsRef) {
        withContext(Dispatchers.IO) {
            PasswordSafe.instance.set(attributesFor(ref), null)
        }
    }

    private fun attributesFor(ref: CredentialsRef): CredentialAttributes =
        CredentialAttributes(generateServiceName(SUBSYSTEM, ref.value))

    private fun IjCredentials.toDomainOrNull(): Credentials? {
        val access = userName?.takeIf { it.isNotEmpty() } ?: return null
        val secret = getPasswordAsString()?.takeIf { it.isNotEmpty() } ?: return null
        return Credentials(SecretValue(access), SecretValue(secret))
    }

    private companion object {
        const val SUBSYSTEM = "S3xplorer"
    }
}
