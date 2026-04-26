package de.paulkirchhoff.s3xplorer.infrastructure.intellij.toolwindow

import de.paulkirchhoff.s3xplorer.application.state.ViewState
import de.paulkirchhoff.s3xplorer.application.usecase.BrowseObjectsUseCase
import de.paulkirchhoff.s3xplorer.application.usecase.ListBucketsUseCase
import de.paulkirchhoff.s3xplorer.application.usecase.ListConnectionsUseCase
import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ObjectEntry
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.testsupport.FakeCredentialStorePort
import de.paulkirchhoff.s3xplorer.testsupport.FakePluginSettingsPort
import de.paulkirchhoff.s3xplorer.testsupport.FakeStorageBrowserPort
import de.paulkirchhoff.s3xplorer.testsupport.sampleConnection
import de.paulkirchhoff.s3xplorer.testsupport.sampleCredentials
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The view model only mutates state from inside `scope.launch { ... }`. By running the
 * scope on [Dispatchers.Unconfined], every launched coroutine executes synchronously
 * up to the first real suspension point; because our fakes never actually suspend,
 * each public call completes before returning and we can assert on state directly.
 */
class S3xplorerToolWindowViewModelTest {

    private val scope = CoroutineScope(Job() + Dispatchers.Unconfined)

    @AfterEach
    fun tearDown() {
        scope.cancel()
    }

    private class Harness(initialConnections: List<StorageConnection> = emptyList()) {
        val settings = FakePluginSettingsPort(initial = initialConnections)
        val credentialStore = FakeCredentialStorePort().also { store ->
            initialConnections.forEach { conn -> store.put(conn.credentialsRef, sampleCredentials()) }
        }
        val browser = FakeStorageBrowserPort()

        fun viewModel(scope: CoroutineScope) = S3xplorerToolWindowViewModel(
            listConnections = ListConnectionsUseCase(settings),
            listBuckets = ListBucketsUseCase(browser, credentialStore),
            browseObjects = BrowseObjectsUseCase(browser, credentialStore),
            scope = scope,
        )
    }

    @Test
    fun `loadConnections emits Empty when no connections are stored`() {
        val vm = Harness().viewModel(scope)

        vm.loadConnections()

        assertEquals(ViewState.Empty, vm.connections.value)
        assertNull(vm.selectedConnection.value)
    }

    @Test
    fun `loadConnections emits Loaded when connections are stored`() {
        val c1 = sampleConnection(id = "a")
        val c2 = sampleConnection(id = "b")
        val vm = Harness(initialConnections = listOf(c1, c2)).viewModel(scope)

        vm.loadConnections()

        assertEquals(ViewState.Loaded(listOf(c1, c2)), vm.connections.value)
    }

    @Test
    fun `loadConnections preserves a surviving selection`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val vm = h.viewModel(scope)
        vm.loadConnections()
        vm.selectConnection(conn)
        assertEquals(conn, vm.selectedConnection.value)

        vm.loadConnections()

        assertEquals(conn, vm.selectedConnection.value)
    }

    @Test
    fun `loadConnections resets selection when the selected connection was removed`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val vm = h.viewModel(scope)
        vm.loadConnections()
        vm.selectConnection(conn)

        h.settings.saveConnectionsSuspendingFromTest(emptyList())

        vm.loadConnections()

        assertNull(vm.selectedConnection.value)
        assertEquals(ViewState.Empty, vm.buckets.value)
        assertEquals(ViewState.Empty, vm.objects.value)
    }

    @Test
    fun `selectConnection null clears buckets and objects`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val vm = h.viewModel(scope)
        vm.loadConnections()
        vm.selectConnection(conn)

        vm.selectConnection(null)

        assertNull(vm.selectedConnection.value)
        assertEquals(ViewState.Empty, vm.buckets.value)
        assertNull(vm.selectedBucket.value)
        assertEquals(ViewState.Empty, vm.objects.value)
    }

    @Test
    fun `selectConnection triggers a bucket refresh`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo-bucket"), creationInstant = null)
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))
        val vm = h.viewModel(scope)

        vm.selectConnection(conn)

        assertEquals(ViewState.Loaded(listOf(bucket)), vm.buckets.value)
        assertEquals(1, h.browser.listBucketsCalls.size)
    }

    @Test
    fun `refreshBuckets maps an empty result to the Empty state`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        h.browser.respondBuckets(Outcome.ok(emptyList()))
        val vm = h.viewModel(scope)

        vm.selectConnection(conn)

        assertEquals(ViewState.Empty, vm.buckets.value)
    }

    @Test
    fun `refreshBuckets maps a port error to the Error state`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        h.browser.respondBuckets(Outcome.err(StorageError.Authorization))
        val vm = h.viewModel(scope)

        vm.selectConnection(conn)

        val state = vm.buckets.value
        assertTrue(state is ViewState.Error, "got $state")
        assertTrue(state.message.contains("denied", ignoreCase = true), "got $state")
    }

    @Test
    fun `selectBucket null clears objects`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo-bucket"), creationInstant = null)
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))
        val vm = h.viewModel(scope)
        vm.selectConnection(conn)
        vm.selectBucket(bucket.name)

        vm.selectBucket(null)

        assertNull(vm.selectedBucket.value)
        assertEquals(ViewState.Empty, vm.objects.value)
    }

    @Test
    fun `selectBucket triggers object refresh and passes null prefix`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo-bucket"), creationInstant = null)
        val entries: List<ObjectEntry> = listOf(
            ObjectEntry.Prefix(ObjectKey("sub/")),
            ObjectEntry.File(ObjectKey("a.txt"), sizeBytes = 10, lastModified = null),
        )
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))
        h.browser.respondObjects(Outcome.ok(ObjectListing(entries, nextToken = null)))
        val vm = h.viewModel(scope)
        vm.selectConnection(conn)

        vm.selectBucket(bucket.name)

        assertEquals(ViewState.Loaded(ObjectListing(entries, nextToken = null)), vm.objects.value)
        assertEquals(1, h.browser.listObjectsCalls.size)
        assertNull(h.browser.listObjectsCalls[0].prefix)
        assertNull(h.browser.listObjectsCalls[0].continuationToken)
    }

    @Test
    fun `navigateTo updates prefix and forwards it to the port`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo-bucket"), creationInstant = null)
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))
        h.browser.respondObjects(Outcome.ok(ObjectListing.EMPTY))
        val vm = h.viewModel(scope)
        vm.selectConnection(conn)
        vm.selectBucket(bucket.name)

        val prefix = ObjectKey("dir/")
        vm.navigateTo(prefix)

        assertEquals(prefix, vm.prefix.value)
        val last = h.browser.listObjectsCalls.last()
        assertEquals(prefix, last.prefix)
    }

    @Test
    fun `refreshObjects maps a port error to the Error state`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo-bucket"), creationInstant = null)
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))
        h.browser.respondObjects(Outcome.err(StorageError.EndpointUnreachable))
        val vm = h.viewModel(scope)
        vm.selectConnection(conn)

        vm.selectBucket(bucket.name)

        val state = vm.objects.value
        assertTrue(state is ViewState.Error, "got $state")
        assertTrue(state.message.contains("reachable", ignoreCase = true), "got $state")
    }

    @Test
    fun `loadMore does nothing when there is no current listing`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val vm = h.viewModel(scope)

        vm.loadMore()

        assertEquals(0, h.browser.listObjectsCalls.size)
    }

    @Test
    fun `loadMore is a no-op when the current listing has no next token`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo"), creationInstant = null)
        val firstEntries = listOf<ObjectEntry>(ObjectEntry.File(ObjectKey("a"), 1L, null))
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))
        h.browser.respondObjects(Outcome.ok(ObjectListing(firstEntries, nextToken = null)))
        val vm = h.viewModel(scope)
        vm.selectConnection(conn)
        vm.selectBucket(bucket.name)
        val callsBefore = h.browser.listObjectsCalls.size

        vm.loadMore()

        assertEquals(callsBefore, h.browser.listObjectsCalls.size)
    }

    @Test
    fun `loadMore appends the next page and forwards the continuation token`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo"), creationInstant = null)
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))

        val firstEntries = listOf<ObjectEntry>(ObjectEntry.File(ObjectKey("a"), 1L, null))
        val secondEntries = listOf<ObjectEntry>(ObjectEntry.File(ObjectKey("b"), 2L, null))

        // First page returned for the initial selection.
        h.browser.respondObjects(Outcome.ok(ObjectListing(firstEntries, nextToken = "page-2")))
        val vm = h.viewModel(scope)
        vm.selectConnection(conn)
        vm.selectBucket(bucket.name)
        assertEquals(firstEntries, (vm.objects.value as ViewState.Loaded).data.entries)

        // Arrange the second page and ask for it.
        h.browser.respondObjects(Outcome.ok(ObjectListing(secondEntries, nextToken = null)))
        vm.loadMore()

        val state = vm.objects.value
        assertTrue(state is ViewState.Loaded, "got $state")
        assertEquals(firstEntries + secondEntries, state.data.entries)
        assertNull(state.data.nextToken)
        // The second request must carry the continuation token.
        assertEquals("page-2", h.browser.listObjectsCalls.last().continuationToken)
        assertFalse(vm.loadingMore.value)
    }

    @Test
    fun `loadMore preserves existing entries and publishes an error on failure`() {
        val conn = sampleConnection(id = "a")
        val h = Harness(initialConnections = listOf(conn))
        val bucket = Bucket(BucketName("foo"), creationInstant = null)
        h.browser.respondBuckets(Outcome.ok(listOf(bucket)))
        val firstEntries = listOf<ObjectEntry>(ObjectEntry.File(ObjectKey("a"), 1L, null))
        h.browser.respondObjects(Outcome.ok(ObjectListing(firstEntries, nextToken = "page-2")))

        val vm = h.viewModel(scope)
        vm.selectConnection(conn)
        vm.selectBucket(bucket.name)

        h.browser.respondObjects(Outcome.err(StorageError.EndpointUnreachable))
        vm.loadMore()

        val state = vm.objects.value
        assertTrue(state is ViewState.Loaded, "expected loaded entries preserved, got $state")
        assertEquals(firstEntries, state.data.entries)
        // Token cleared so the UI cannot infinitely retry the broken follow-up.
        assertNull(state.data.nextToken)

        val error = vm.loadMoreError.value
        assertNotNull(error, "expected an error message")
        assertTrue(error.contains("reachable", ignoreCase = true))

        vm.consumeLoadMoreError()
        assertNull(vm.loadMoreError.value)
    }
}

// Test-only extension to mutate the fake settings without paying the suspend ceremony
// from inside these sync assertions. The fake itself is sync; the suspend only exists
// for the port contract.
private fun FakePluginSettingsPort.saveConnectionsSuspendingFromTest(list: List<StorageConnection>) {
    kotlinx.coroutines.runBlocking { saveConnections(list) }
}
