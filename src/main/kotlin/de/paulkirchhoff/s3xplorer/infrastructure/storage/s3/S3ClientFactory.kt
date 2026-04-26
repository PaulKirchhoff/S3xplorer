package de.paulkirchhoff.s3xplorer.infrastructure.storage.s3

import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import java.net.URI
import java.time.Duration

/**
 * Builds a short-lived S3 client for a single logical operation. The caller is
 * responsible for closing the client (typically via Kotlin's `use`).
 *
 * Credentials are handed over to the SDK's in-memory [StaticCredentialsProvider]
 * and are not retained beyond the client's lifetime.
 */
internal object S3ClientFactory {

    private const val DEFAULT_REGION = "us-east-1"
    private val DEFAULT_API_CALL_TIMEOUT: Duration = Duration.ofSeconds(30)
    private val DEFAULT_API_CALL_ATTEMPT_TIMEOUT: Duration = Duration.ofSeconds(15)

    fun create(connection: StorageConnection, credentials: Credentials): S3Client {
        val awsCredentials = AwsBasicCredentials.create(
            credentials.accessKey.reveal(),
            credentials.secretKey.reveal(),
        )

        val serviceConfig = S3Configuration.builder()
            .pathStyleAccessEnabled(connection.pathStyle)
            .build()

        val overrideConfig = ClientOverrideConfiguration.builder()
            .apiCallTimeout(DEFAULT_API_CALL_TIMEOUT)
            .apiCallAttemptTimeout(DEFAULT_API_CALL_ATTEMPT_TIMEOUT)
            .build()

        return S3Client.builder()
            .endpointOverride(URI.create(connection.endpoint.url))
            .region(Region.of(connection.region ?: DEFAULT_REGION))
            .credentialsProvider(StaticCredentialsProvider.create(awsCredentials))
            .serviceConfiguration(serviceConfig)
            .overrideConfiguration(overrideConfig)
            .httpClientBuilder(UrlConnectionHttpClient.builder())
            .build()
    }
}
