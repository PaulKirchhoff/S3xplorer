package de.paulkirchhoff.s3xplorer.domain.port

import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError

/**
 * Outbound port for read-only browsing of Ceph/S3 storage.
 * Implementations live in infrastructure/storage and translate SDK errors
 * into [StorageError] variants.
 *
 * Credentials are passed explicitly per call so that they are not retained
 * beyond the scope of the operation.
 */
interface StorageBrowserPort {
    suspend fun listBuckets(
        connection: StorageConnection,
        credentials: Credentials,
    ): Outcome<List<Bucket>, StorageError>

    /**
     * List one page of objects. [prefix] == null means the bucket root.
     * [continuationToken] is an opaque value that was returned by a previous
     * call via [ObjectListing.nextToken]; pass null to fetch the first page.
     */
    suspend fun listObjects(
        connection: StorageConnection,
        credentials: Credentials,
        bucket: BucketName,
        prefix: ObjectKey?,
        continuationToken: String?,
    ): Outcome<ObjectListing, StorageError>
}
