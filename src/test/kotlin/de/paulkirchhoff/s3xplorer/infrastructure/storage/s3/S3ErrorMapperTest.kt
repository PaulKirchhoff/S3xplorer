package de.paulkirchhoff.s3xplorer.infrastructure.storage.s3

import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import org.junit.jupiter.api.Test
import software.amazon.awssdk.awscore.exception.AwsErrorDetails
import software.amazon.awssdk.core.exception.ApiCallAttemptTimeoutException
import software.amazon.awssdk.core.exception.ApiCallTimeoutException
import software.amazon.awssdk.core.exception.SdkClientException
import software.amazon.awssdk.services.s3.model.S3Exception
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class S3ErrorMapperTest {

    private fun s3Error(status: Int, code: String? = null, message: String? = "e"): S3Exception {
        val details = AwsErrorDetails.builder()
            .apply {
                if (code != null) errorCode(code)
                if (message != null) errorMessage(message)
            }
            .build()
        return S3Exception.builder()
            .statusCode(status)
            .awsErrorDetails(details)
            .message(message)
            .build() as S3Exception
    }

    @Test
    fun `403 AccessDenied maps to Authorization`() {
        assertEquals(StorageError.Authorization, S3ErrorMapper.toDomain(s3Error(403, "AccessDenied")))
    }

    @Test
    fun `403 without code still maps to Authorization`() {
        assertEquals(StorageError.Authorization, S3ErrorMapper.toDomain(s3Error(403)))
    }

    @Test
    fun `401 SignatureDoesNotMatch maps to Authentication`() {
        assertEquals(StorageError.Authentication, S3ErrorMapper.toDomain(s3Error(401, "SignatureDoesNotMatch")))
    }

    @Test
    fun `401 InvalidAccessKeyId maps to Authentication`() {
        assertEquals(StorageError.Authentication, S3ErrorMapper.toDomain(s3Error(401, "InvalidAccessKeyId")))
    }

    @Test
    fun `400 InvalidAccessKeyId still maps to Authentication`() {
        assertEquals(StorageError.Authentication, S3ErrorMapper.toDomain(s3Error(400, "InvalidAccessKeyId")))
    }

    @Test
    fun `400 with a non-auth code maps to Validation`() {
        val err = S3ErrorMapper.toDomain(s3Error(400, "InvalidBucketName", "bad name"))
        assertTrue(err is StorageError.Validation, "got $err")
    }

    @Test
    fun `408 maps to Timeout`() {
        assertEquals(StorageError.Timeout, S3ErrorMapper.toDomain(s3Error(408)))
    }

    @Test
    fun `5xx maps to Unexpected`() {
        val err = S3ErrorMapper.toDomain(s3Error(500, "InternalError"))
        assertTrue(err is StorageError.Unexpected, "got $err")
    }

    @Test
    fun `ApiCallTimeoutException maps to Timeout`() {
        val e = ApiCallTimeoutException.builder().message("api timed out").build()
        assertEquals(StorageError.Timeout, S3ErrorMapper.toDomain(e))
    }

    @Test
    fun `ApiCallAttemptTimeoutException maps to Timeout`() {
        val e = ApiCallAttemptTimeoutException.builder().message("attempt timed out").build()
        assertEquals(StorageError.Timeout, S3ErrorMapper.toDomain(e))
    }

    @Test
    fun `UnknownHostException maps to EndpointUnreachable`() {
        val e = SdkClientException.create("host unknown", UnknownHostException("no-such.example"))
        assertEquals(StorageError.EndpointUnreachable, S3ErrorMapper.toDomain(e))
    }

    @Test
    fun `ConnectException maps to EndpointUnreachable`() {
        val e = SdkClientException.create("refused", ConnectException("connection refused"))
        assertEquals(StorageError.EndpointUnreachable, S3ErrorMapper.toDomain(e))
    }

    @Test
    fun `SocketTimeoutException maps to Timeout`() {
        val e = SdkClientException.create("socket timeout", SocketTimeoutException("read timed out"))
        assertEquals(StorageError.Timeout, S3ErrorMapper.toDomain(e))
    }

    @Test
    fun `unknown throwable falls back to Unexpected`() {
        val err = S3ErrorMapper.toDomain(IllegalStateException("nope"))
        assertTrue(err is StorageError.Unexpected, "got $err")
    }
}
