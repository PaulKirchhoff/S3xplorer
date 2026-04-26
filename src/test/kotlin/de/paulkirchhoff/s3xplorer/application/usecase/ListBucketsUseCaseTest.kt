package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.testsupport.FakeCredentialStorePort
import de.paulkirchhoff.s3xplorer.testsupport.FakeStorageBrowserPort
import de.paulkirchhoff.s3xplorer.testsupport.sampleConnection
import de.paulkirchhoff.s3xplorer.testsupport.sampleCredentials
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class ListBucketsUseCaseTest {

    @Test
    fun `returns Authentication error when credentials are missing`() = runBlocking {
        val useCase = ListBucketsUseCase(
            browser = FakeStorageBrowserPort(),
            credentials = FakeCredentialStorePort(),
        )

        val result = useCase(sampleConnection())

        assertEquals(Outcome.Err(StorageError.Authentication), result)
    }

    @Test
    fun `forwards port success result and passes credentials`() = runBlocking {
        val conn = sampleConnection()
        val creds = sampleCredentials()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, creds) }
        val bucket = Bucket(BucketName("foo-bucket"), creationInstant = null)
        val browser = FakeStorageBrowserPort(bucketsResult = Outcome.ok(listOf(bucket)))
        val useCase = ListBucketsUseCase(browser, credStore)

        val result = useCase(conn)

        assertEquals(Outcome.Ok(listOf(bucket)), result)
        assertEquals(1, browser.listBucketsCalls.size)
        assertEquals(conn, browser.listBucketsCalls[0].connection)
        assertEquals(creds, browser.listBucketsCalls[0].credentials)
    }

    @Test
    fun `forwards a port failure`() = runBlocking {
        val conn = sampleConnection()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, sampleCredentials()) }
        val browser = FakeStorageBrowserPort(bucketsResult = Outcome.err(StorageError.Authorization))
        val useCase = ListBucketsUseCase(browser, credStore)

        assertEquals(Outcome.Err(StorageError.Authorization), useCase(conn))
    }
}
