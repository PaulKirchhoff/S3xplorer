package de.paulkirchhoff.s3xplorer.domain.model

/**
 * One page of a bucket listing together with the opaque token needed to fetch
 * the next page. When [nextToken] is null, the listing is complete.
 *
 * The token is kept as an opaque string so the adapter can pass whatever the
 * S3-compatible server emitted (continuation-token, marker, …) without the
 * application layer caring about the specifics.
 */
data class ObjectListing(
    val entries: List<ObjectEntry>,
    val nextToken: String?,
) {
    val hasMore: Boolean get() = nextToken != null

    companion object {
        val EMPTY: ObjectListing = ObjectListing(entries = emptyList(), nextToken = null)
    }
}
