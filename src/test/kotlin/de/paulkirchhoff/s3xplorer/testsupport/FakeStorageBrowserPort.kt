package de.paulkirchhoff.s3xplorer.testsupport

import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.domain.port.StorageBrowserPort

class FakeStorageBrowserPort(
    private var bucketsResult: Outcome<List<Bucket>, StorageError> = Outcome.ok(emptyList()),
    private var objectsResult: Outcome<ObjectListing, StorageError> = Outcome.ok(ObjectListing.EMPTY),
) : StorageBrowserPort {

    data class ListBucketsCall(
        val connection: StorageConnection,
        val credentials: Credentials,
    )

    data class ListObjectsCall(
        val connection: StorageConnection,
        val credentials: Credentials,
        val bucket: BucketName,
        val prefix: ObjectKey?,
        val continuationToken: String?,
    )

    val listBucketsCalls: MutableList<ListBucketsCall> = mutableListOf()
    val listObjectsCalls: MutableList<ListObjectsCall> = mutableListOf()

    fun respondBuckets(result: Outcome<List<Bucket>, StorageError>) {
        bucketsResult = result
    }

    fun respondObjects(result: Outcome<ObjectListing, StorageError>) {
        objectsResult = result
    }

    override suspend fun listBuckets(
        connection: StorageConnection,
        credentials: Credentials,
    ): Outcome<List<Bucket>, StorageError> {
        listBucketsCalls += ListBucketsCall(connection, credentials)
        return bucketsResult
    }

    override suspend fun listObjects(
        connection: StorageConnection,
        credentials: Credentials,
        bucket: BucketName,
        prefix: ObjectKey?,
        continuationToken: String?,
    ): Outcome<ObjectListing, StorageError> {
        listObjectsCalls += ListObjectsCall(connection, credentials, bucket, prefix, continuationToken)
        return objectsResult
    }
}
