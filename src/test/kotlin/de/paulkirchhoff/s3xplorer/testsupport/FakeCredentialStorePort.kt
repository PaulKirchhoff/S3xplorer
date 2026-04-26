package de.paulkirchhoff.s3xplorer.testsupport

import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef
import de.paulkirchhoff.s3xplorer.domain.port.CredentialStorePort

class FakeCredentialStorePort : CredentialStorePort {
    private val store: MutableMap<CredentialsRef, Credentials> = mutableMapOf()

    override suspend fun loadCredentials(ref: CredentialsRef): Credentials? = store[ref]

    override suspend fun storeCredentials(ref: CredentialsRef, credentials: Credentials) {
        store[ref] = credentials
    }

    override suspend fun deleteCredentials(ref: CredentialsRef) {
        store.remove(ref)
    }

    fun put(ref: CredentialsRef, credentials: Credentials) {
        store[ref] = credentials
    }

    fun contains(ref: CredentialsRef): Boolean = ref in store

    fun peek(ref: CredentialsRef): Credentials? = store[ref]
}
