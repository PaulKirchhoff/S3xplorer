package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SecretValueTest {

    @Test
    fun `reveal returns the raw value`() {
        assertEquals("s3cret", SecretValue("s3cret").reveal())
    }

    @Test
    fun `toString never exposes the raw value`() {
        val secret = SecretValue("top-secret")
        assertEquals("***", secret.toString())
        assertFalse(secret.toString().contains("top-secret"))
    }

    @Test
    fun `rejects empty secret`() {
        assertThrows<IllegalArgumentException> { SecretValue("") }
    }
}
