package de.paulkirchhoff.s3xplorer.infrastructure.storage.s3

import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import software.amazon.awssdk.core.exception.ApiCallAttemptTimeoutException
import software.amazon.awssdk.core.exception.ApiCallTimeoutException
import software.amazon.awssdk.core.exception.SdkClientException
import software.amazon.awssdk.services.s3.model.S3Exception
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Translates AWS SDK and JDK I/O failures into [StorageError]. The application
 * layer and the UI must never see raw SDK throwables (T2.5 / ADR error policy).
 */
internal object S3ErrorMapper {

    private val authErrorCodes: Set<String> = setOf(
        "SignatureDoesNotMatch",
        "InvalidAccessKeyId",
        "InvalidSecurity",
        "ExpiredToken",
        "TokenRefreshRequired",
    )

    fun toDomain(throwable: Throwable): StorageError {
        // SDK timeouts are client-side but are their own types; check before the broader SdkClientException.
        if (throwable is ApiCallTimeoutException || throwable is ApiCallAttemptTimeoutException) {
            return StorageError.Timeout
        }

        if (throwable is S3Exception) {
            return fromS3Exception(throwable)
        }

        if (throwable is SdkClientException) {
            return fromClientException(throwable)
        }

        return StorageError.Unexpected(describe(throwable))
    }

    private fun fromS3Exception(e: S3Exception): StorageError {
        val code: String? = e.awsErrorDetails()?.errorCode()
        val status = e.statusCode()
        return when {
            status == 408 -> StorageError.Timeout
            code == "AccessDenied" -> StorageError.Authorization
            code in authErrorCodes -> StorageError.Authentication
            status == 401 -> StorageError.Authentication
            status == 403 -> StorageError.Authorization
            status == 400 -> StorageError.Validation(describe(e, code))
            status in 500..599 -> StorageError.Unexpected("HTTP $status${code?.let { ": $it" }.orEmpty()}")
            else -> StorageError.Unexpected(describe(e, code))
        }
    }

    private fun fromClientException(e: SdkClientException): StorageError {
        val cause: Throwable? = unwrap(e.cause)
        return when {
            cause is UnknownHostException -> StorageError.EndpointUnreachable
            cause is ConnectException -> StorageError.EndpointUnreachable
            cause is SocketTimeoutException -> StorageError.Timeout
            containsIgnoreCase(e.message, "timeout") -> StorageError.Timeout
            containsIgnoreCase(e.message, "unable to execute http request") -> StorageError.EndpointUnreachable
            else -> StorageError.EndpointUnreachable
        }
    }

    private tailrec fun unwrap(t: Throwable?): Throwable? =
        if (t == null || t.cause == null || t.cause === t) t else unwrap(t.cause)

    private fun containsIgnoreCase(text: String?, needle: String): Boolean =
        text != null && text.contains(needle, ignoreCase = true)

    private fun describe(e: Throwable, code: String? = null): String {
        val codePart = code?.let { "$it: " }.orEmpty()
        val messagePart = e.message ?: e::class.simpleName ?: "unknown error"
        return codePart + messagePart
    }
}
