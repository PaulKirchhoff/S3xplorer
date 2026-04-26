package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ObjectEntry
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.testsupport.FakeCredentialStorePort
import de.paulkirchhoff.s3xplorer.testsupport.FakeStorageBrowserPort
import de.paulkirchhoff.s3xplorer.testsupport.sampleConnection
import de.paulkirchhoff.s3xplorer.testsupport.sampleCredentials
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BrowseObjectsUseCaseTest {

    @Test
    fun `returns Authentication error when credentials are missing`() = runBlocking {
        val useCase = BrowseObjectsUseCase(
            browser = FakeStorageBrowserPort(),
            credentials = FakeCredentialStorePort(),
        )

        val result = useCase(sampleConnection(), BucketName("foo-bucket"), prefix = null)

        assertEquals(Outcome.Err(StorageError.Authentication), result)
    }

    @Test
    fun `passes null prefix for the bucket root`() = runBlocking {
        val conn = sampleConnection()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, sampleCredentials()) }
        val browser = FakeStorageBrowserPort()
        val useCase = BrowseObjectsUseCase(browser, credStore)

        useCase(conn, BucketName("foo-bucket"), prefix = null)

        assertEquals(1, browser.listObjectsCalls.size)
        assertNull(browser.listObjectsCalls[0].prefix)
        assertNull(browser.listObjectsCalls[0].continuationToken)
    }

    @Test
    fun `passes a given prefix through unchanged`() = runBlocking {
        val conn = sampleConnection()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, sampleCredentials()) }
        val browser = FakeStorageBrowserPort()
        val useCase = BrowseObjectsUseCase(browser, credStore)
        val prefix = ObjectKey("dir/")

        useCase(conn, BucketName("foo-bucket"), prefix)

        assertEquals(prefix, browser.listObjectsCalls[0].prefix)
    }

    @Test
    fun `passes a continuation token through to the port`() = runBlocking {
        val conn = sampleConnection()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, sampleCredentials()) }
        val browser = FakeStorageBrowserPort()
        val useCase = BrowseObjectsUseCase(browser, credStore)

        useCase(conn, BucketName("foo-bucket"), prefix = null, continuationToken = "token-42")

        assertEquals("token-42", browser.listObjectsCalls[0].continuationToken)
    }

    @Test
    fun `forwards the listing from the port including the next token`() = runBlocking {
        val conn = sampleConnection()
        val credStore = FakeCredentialStorePort().apply { put(conn.credentialsRef, sampleCredentials()) }
        val listing = ObjectListing(
            entries = listOf(
                ObjectEntry.Prefix(ObjectKey("sub/")),
                ObjectEntry.File(ObjectKey("a.txt"), sizeBytes = 42L, lastModified = null),
            ),
            nextToken = "next-token",
        )
        val browser = FakeStorageBrowserPort(objectsResult = Outcome.ok(listing))
        val useCase = BrowseObjectsUseCase(browser, credStore)

        val result = useCase(conn, BucketName("foo-bucket"), prefix = null)

        assertEquals(Outcome.Ok(listing), result)
    }
}
