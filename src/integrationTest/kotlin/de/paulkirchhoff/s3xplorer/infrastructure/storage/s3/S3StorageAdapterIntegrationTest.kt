package de.paulkirchhoff.s3xplorer.infrastructure.storage.s3

import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ConnectionId
import de.paulkirchhoff.s3xplorer.domain.model.ConnectionStatus
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef
import de.paulkirchhoff.s3xplorer.domain.model.Endpoint
import de.paulkirchhoff.s3xplorer.domain.model.ObjectEntry
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.Outcome
import de.paulkirchhoff.s3xplorer.domain.model.SecretValue
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.testcontainers.containers.localstack.LocalStackContainer
import org.testcontainers.containers.localstack.LocalStackContainer.Service
import org.testcontainers.utility.DockerImageName
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.model.CreateBucketRequest
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import java.net.URI
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Integration tests for [S3StorageAdapter] against a real S3-compatible backend
 * (LocalStack) booted via Testcontainers. Verifies that the SDK glue, mappers,
 * and pagination logic behave correctly end-to-end — something the unit tests
 * (which fake the port) cannot prove.
 *
 * Requires a working Docker on the host. CI hosts without Docker should skip
 * this task; `./gradlew test` does not invoke it.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class S3StorageAdapterIntegrationTest {

    private lateinit var localstack: LocalStackContainer
    private lateinit var connection: StorageConnection
    private lateinit var credentials: Credentials

    @BeforeAll
    fun setup() {
        localstack = LocalStackContainer(DockerImageName.parse("localstack/localstack:3.4"))
            .withServices(Service.S3)
        localstack.start()

        connection = StorageConnection(
            id = ConnectionId("integration"),
            displayName = "LocalStack",
            endpoint = Endpoint(localstack.getEndpointOverride(Service.S3).toString()),
            region = localstack.region,
            pathStyle = true,
            credentialsRef = CredentialsRef("integration"),
        )
        credentials = Credentials(
            accessKey = SecretValue(localstack.accessKey),
            secretKey = SecretValue(localstack.secretKey),
        )
        seedTestData()
    }

    @AfterAll
    fun teardown() {
        localstack.stop()
    }

    @Test
    fun `listBuckets returns the seeded buckets`() = runBlocking {
        val adapter = S3StorageAdapter()

        val result = adapter.listBuckets(connection, credentials)

        assertTrue(result is Outcome.Ok, "got $result")
        assertEquals(listOf("alpha", "beta"), result.value.map { it.name.value }.sorted())
    }

    @Test
    fun `listObjects on the bucket root returns files plus common prefixes`() = runBlocking {
        val adapter = S3StorageAdapter()

        val result = adapter.listObjects(
            connection = connection,
            credentials = credentials,
            bucket = BucketName("alpha"),
            prefix = null,
            continuationToken = null,
        )

        assertTrue(result is Outcome.Ok, "got $result")
        val labelled = result.value.entries.map {
            when (it) {
                is ObjectEntry.File -> "F:${it.key.value}"
                is ObjectEntry.Prefix -> "P:${it.key.value}"
            }
        }.sorted()
        assertEquals(listOf("F:a.txt", "P:dir/"), labelled)
    }

    @Test
    fun `listObjects with a prefix returns files inside that subtree`() = runBlocking {
        val adapter = S3StorageAdapter()

        val result = adapter.listObjects(
            connection = connection,
            credentials = credentials,
            bucket = BucketName("alpha"),
            prefix = ObjectKey("dir/"),
            continuationToken = null,
        )

        assertTrue(result is Outcome.Ok, "got $result")
        val keys = result.value.entries
            .filterIsInstance<ObjectEntry.File>()
            .map { it.key.value }
            .sorted()
        assertEquals(listOf("dir/b.txt", "dir/c.txt"), keys)
    }

    @Test
    fun `listObjects paginates large buckets via continuation token`() = runBlocking {
        val adapter = S3StorageAdapter()

        val firstPage = adapter.listObjects(
            connection = connection,
            credentials = credentials,
            bucket = BucketName("beta"),
            prefix = null,
            continuationToken = null,
        )
        assertTrue(firstPage is Outcome.Ok, "got $firstPage")
        assertEquals(1000, firstPage.value.entries.size)
        assertNotNull(firstPage.value.nextToken, "expected a continuation token after first 1000 objects")

        val secondPage = adapter.listObjects(
            connection = connection,
            credentials = credentials,
            bucket = BucketName("beta"),
            prefix = null,
            continuationToken = firstPage.value.nextToken,
        )
        assertTrue(secondPage is Outcome.Ok, "got $secondPage")
        assertEquals(LARGE_BUCKET_SIZE - 1000, secondPage.value.entries.size)
        assertNull(secondPage.value.nextToken, "expected no further token after the last page")
    }

    @Test
    fun `listObjects on a non-existent bucket maps to a domain error`() = runBlocking {
        val adapter = S3StorageAdapter()

        val result = adapter.listObjects(
            connection = connection,
            credentials = credentials,
            bucket = BucketName("ghost"),
            prefix = null,
            continuationToken = null,
        )

        assertTrue(result is Outcome.Err, "got $result")
    }

    @Test
    fun `test returns Ok with valid credentials`() = runBlocking {
        val adapter = S3StorageAdapter()

        val status = adapter.test(connection, credentials)

        assertEquals(ConnectionStatus.Ok, status)
    }

    @Test
    fun `test returns Failed with bad credentials`() = runBlocking {
        val adapter = S3StorageAdapter()
        val bad = Credentials(SecretValue("wrong-access"), SecretValue("wrong-secret"))

        val status = adapter.test(connection, bad)

        assertTrue(status is ConnectionStatus.Failed, "got $status")
    }

    private fun seedTestData() {
        rawClient().use { client ->
            client.createBucket(CreateBucketRequest.builder().bucket("alpha").build())
            client.createBucket(CreateBucketRequest.builder().bucket("beta").build())

            client.putObject(
                PutObjectRequest.builder().bucket("alpha").key("a.txt").build(),
                RequestBody.fromString("aaa"),
            )
            client.putObject(
                PutObjectRequest.builder().bucket("alpha").key("dir/b.txt").build(),
                RequestBody.fromString("bbb"),
            )
            client.putObject(
                PutObjectRequest.builder().bucket("alpha").key("dir/c.txt").build(),
                RequestBody.fromString("ccc"),
            )

            // Enough objects to force a second page (S3 returns up to 1000 per call by default).
            repeat(LARGE_BUCKET_SIZE) { i ->
                client.putObject(
                    PutObjectRequest.builder().bucket("beta").key("o-%05d".format(i)).build(),
                    RequestBody.empty(),
                )
            }
        }
    }

    private fun rawClient(): S3Client = S3Client.builder()
        .endpointOverride(URI.create(connection.endpoint.url))
        .region(Region.of(localstack.region))
        .credentialsProvider(
            StaticCredentialsProvider.create(
                AwsBasicCredentials.create(
                    credentials.accessKey.reveal(),
                    credentials.secretKey.reveal(),
                ),
            ),
        )
        .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
        .build()

    private companion object {
        // Keep > 1000 to verify pagination, but small enough to keep seeding under ~30s.
        const val LARGE_BUCKET_SIZE = 1100
    }
}
