package de.paulkirchhoff.s3xplorer.infrastructure.storage.s3

import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ConnectionStatus
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.ObjectEntry
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import de.paulkirchhoff.s3xplorer.domain.model.fold
import de.paulkirchhoff.s3xplorer.domain.port.ConnectionTestPort
import de.paulkirchhoff.s3xplorer.domain.port.StorageBrowserPort
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request

/**
 * S3/Ceph implementation of [StorageBrowserPort] and [ConnectionTestPort].
 *
 * Each public method opens a short-lived [S3Client], runs the blocking SDK call
 * on [dispatcher] (defaults to [Dispatchers.IO]), and closes the client before
 * returning. This keeps credentials short-lived and avoids accumulated SDK state.
 *
 * Any SDK or JDK error is translated through [S3ErrorMapper]; [CancellationException]
 * is re-thrown so that structured concurrency remains intact.
 */
class S3StorageAdapter(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clientFactory: (StorageConnection, Credentials) -> S3Client = S3ClientFactory::create,
) : StorageBrowserPort, ConnectionTestPort {

    override suspend fun test(
        connection: StorageConnection,
        credentials: Credentials,
    ): ConnectionStatus = withContext(dispatcher) {
        runOnClient(connection, credentials) { client ->
            // Minimal round-trip: a list-buckets call reaches the endpoint, authenticates,
            // and surfaces Auth/Authz/Unreachable/Timeout without touching any specific bucket.
            client.listBuckets()
            ConnectionStatus.Ok
        }.fold(
            onOk = { it },
            onErr = { ConnectionStatus.Failed(it) },
        )
    }

    override suspend fun listBuckets(
        connection: StorageConnection,
        credentials: Credentials,
    ): Outcome<List<Bucket>, StorageError> = withContext(dispatcher) {
        runOnClient(connection, credentials) { client ->
            client.listBuckets().buckets().map { it.toDomain() }
        }
    }

    override suspend fun listObjects(
        connection: StorageConnection,
        credentials: Credentials,
        bucket: BucketName,
        prefix: ObjectKey?,
        continuationToken: String?,
    ): Outcome<ObjectListing, StorageError> = withContext(dispatcher) {
        runOnClient(connection, credentials) { client ->
            val request = ListObjectsV2Request.builder()
                .bucket(bucket.value)
                .delimiter(DELIMITER)
                .also {
                    if (prefix != null) it.prefix(prefix.value)
                    if (continuationToken != null) it.continuationToken(continuationToken)
                }
                .build()
            val response = client.listObjectsV2(request)
            val entries = buildList<ObjectEntry> {
                response.commonPrefixes().forEach { add(it.toDomain()) }
                response.contents().forEach { add(it.toDomain()) }
            }
            // S3-compatible servers signal "more pages" via isTruncated=true + a non-empty continuation token.
            // Treat empty strings as "no more" because some implementations return "" instead of null.
            val next = response.nextContinuationToken()?.takeIf { it.isNotEmpty() }
            ObjectListing(entries = entries, nextToken = next)
        }
    }

    private inline fun <T> runOnClient(
        connection: StorageConnection,
        credentials: Credentials,
        block: (S3Client) -> T,
    ): Outcome<T, StorageError> = try {
        clientFactory(connection, credentials).use { client ->
            Outcome.ok(block(client))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Outcome.err(S3ErrorMapper.toDomain(t))
    }

    private companion object {
        const val DELIMITER = "/"
    }
}
