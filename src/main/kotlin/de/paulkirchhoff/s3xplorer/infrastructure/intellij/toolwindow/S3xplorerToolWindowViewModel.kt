package de.paulkirchhoff.s3xplorer.infrastructure.intellij.toolwindow

import de.paulkirchhoff.s3xplorer.application.dto.toDisplayMessage
import de.paulkirchhoff.s3xplorer.application.state.ViewState
import de.paulkirchhoff.s3xplorer.application.usecase.BrowseObjectsUseCase
import de.paulkirchhoff.s3xplorer.application.usecase.ListBucketsUseCase
import de.paulkirchhoff.s3xplorer.application.usecase.ListConnectionsUseCase
import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Orchestrates the tool window's interactions: loading connections, picking one,
 * listing its buckets, and browsing objects within a bucket (with prefix
 * navigation and pagination). Exposes [StateFlow]s for every observable piece
 * so the UI can render the four states (Loading / Loaded / Empty / Error) without
 * inferring anything from nulls.
 *
 * All mutation happens on [scope]; the use cases themselves suspend onto an
 * IO dispatcher internally, so callers on the EDT are safe.
 */
class S3xplorerToolWindowViewModel(
    private val listConnections: ListConnectionsUseCase,
    private val listBuckets: ListBucketsUseCase,
    private val browseObjects: BrowseObjectsUseCase,
    private val scope: CoroutineScope,
) {
    private val _connections = MutableStateFlow<ViewState<List<StorageConnection>>>(ViewState.Loading)
    val connections: StateFlow<ViewState<List<StorageConnection>>> = _connections.asStateFlow()

    private val _selectedConnection = MutableStateFlow<StorageConnection?>(null)
    val selectedConnection: StateFlow<StorageConnection?> = _selectedConnection.asStateFlow()

    private val _buckets = MutableStateFlow<ViewState<List<Bucket>>>(ViewState.Empty)
    val buckets: StateFlow<ViewState<List<Bucket>>> = _buckets.asStateFlow()

    private val _selectedBucket = MutableStateFlow<BucketName?>(null)
    val selectedBucket: StateFlow<BucketName?> = _selectedBucket.asStateFlow()

    private val _prefix = MutableStateFlow<ObjectKey?>(null)
    val prefix: StateFlow<ObjectKey?> = _prefix.asStateFlow()

    private val _objects = MutableStateFlow<ViewState<ObjectListing>>(ViewState.Empty)
    val objects: StateFlow<ViewState<ObjectListing>> = _objects.asStateFlow()

    private val _loadingMore = MutableStateFlow(false)
    val loadingMore: StateFlow<Boolean> = _loadingMore.asStateFlow()

    /**
     * Emits the last error that occurred while following the next-page token.
     * The UI is expected to surface it (e.g. as a notification) and then call
     * [consumeLoadMoreError] so the same message isn't reported twice.
     */
    private val _loadMoreError = MutableStateFlow<String?>(null)
    val loadMoreError: StateFlow<String?> = _loadMoreError.asStateFlow()

    fun loadConnections() {
        scope.launch {
            _connections.value = ViewState.Loading
            val list = listConnections()
            _connections.value = if (list.isEmpty()) ViewState.Empty else ViewState.Loaded(list)

            val currentId = _selectedConnection.value?.id
            val survivor = list.firstOrNull { it.id == currentId }
            if (survivor != _selectedConnection.value) {
                selectConnection(survivor)
            }
        }
    }

    fun selectConnection(connection: StorageConnection?) {
        _selectedConnection.value = connection
        _selectedBucket.value = null
        _prefix.value = null
        _objects.value = ViewState.Empty
        if (connection != null) {
            refreshBuckets()
        } else {
            _buckets.value = ViewState.Empty
        }
    }

    fun refreshBuckets() {
        val connection = _selectedConnection.value ?: return
        scope.launch {
            _buckets.value = ViewState.Loading
            _buckets.value = when (val result = listBuckets(connection)) {
                is Outcome.Ok -> if (result.value.isEmpty()) ViewState.Empty else ViewState.Loaded(result.value)
                is Outcome.Err -> ViewState.Error(result.error.toDisplayMessage())
            }
        }
    }

    fun selectBucket(name: BucketName?) {
        _selectedBucket.value = name
        _prefix.value = null
        if (name != null) {
            refreshObjects()
        } else {
            _objects.value = ViewState.Empty
        }
    }

    fun navigateTo(prefix: ObjectKey?) {
        _prefix.value = prefix
        refreshObjects()
    }

    fun refreshObjects() {
        val connection = _selectedConnection.value ?: return
        val bucket = _selectedBucket.value ?: return
        scope.launch {
            _objects.value = ViewState.Loading
            _objects.value = browseObjects(connection, bucket, _prefix.value).toObjectsViewState()
        }
    }

    /**
     * Appends the next page to the current listing. A no-op if there is no
     * current loaded listing or no continuation token. A failure during
     * pagination does **not** discard the already-loaded entries: the listing
     * is kept, [nextToken] is cleared (to avoid an infinite retry), and the
     * error message is published via [loadMoreError] for the UI to surface.
     */
    fun loadMore() {
        val current = _objects.value
        if (current !is ViewState.Loaded) return
        val token = current.data.nextToken ?: return
        val connection = _selectedConnection.value ?: return
        val bucket = _selectedBucket.value ?: return
        scope.launch {
            _loadingMore.value = true
            try {
                when (val result = browseObjects(connection, bucket, _prefix.value, token)) {
                    is Outcome.Ok -> {
                        val merged = current.data.entries + result.value.entries
                        _objects.value = ViewState.Loaded(
                            ObjectListing(entries = merged, nextToken = result.value.nextToken),
                        )
                    }
                    is Outcome.Err -> {
                        _loadMoreError.value = result.error.toDisplayMessage()
                        _objects.value = ViewState.Loaded(current.data.copy(nextToken = null))
                    }
                }
            } finally {
                _loadingMore.value = false
            }
        }
    }

    fun consumeLoadMoreError() {
        _loadMoreError.value = null
    }

    private fun Outcome<ObjectListing, StorageError>.toObjectsViewState(): ViewState<ObjectListing> = when (this) {
        is Outcome.Ok -> if (value.entries.isEmpty()) ViewState.Empty else ViewState.Loaded(value)
        is Outcome.Err -> ViewState.Error(error.toDisplayMessage())
    }
}
