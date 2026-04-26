package de.paulkirchhoff.s3xplorer.application.dto

import de.paulkirchhoff.s3xplorer.domain.model.StorageError
import org.junit.jupiter.api.Test
import kotlin.test.assertTrue

class ErrorPresentationTest {

    @Test
    fun `validation carries the original message`() {
        val message = StorageError.Validation("region must not be empty").toDisplayMessage()
        assertTrue(message.contains("region must not be empty"), "got: $message")
    }

    @Test
    fun `authentication points users to their keys`() {
        val message = StorageError.Authentication.toDisplayMessage()
        assertTrue(message.contains("access key", ignoreCase = true))
        assertTrue(message.contains("secret key", ignoreCase = true))
    }

    @Test
    fun `authorization indicates access denied`() {
        val message = StorageError.Authorization.toDisplayMessage()
        assertTrue(message.contains("denied", ignoreCase = true), "got: $message")
    }

    @Test
    fun `endpoint unreachable mentions reachability`() {
        val message = StorageError.EndpointUnreachable.toDisplayMessage()
        assertTrue(message.contains("reachable", ignoreCase = true), "got: $message")
    }

    @Test
    fun `timeout message mentions timing out`() {
        val message = StorageError.Timeout.toDisplayMessage()
        assertTrue(message.contains("timed out", ignoreCase = true), "got: $message")
    }

    @Test
    fun `unexpected carries the original message`() {
        val message = StorageError.Unexpected("queue overflow").toDisplayMessage()
        assertTrue(message.contains("queue overflow"), "got: $message")
    }
}
