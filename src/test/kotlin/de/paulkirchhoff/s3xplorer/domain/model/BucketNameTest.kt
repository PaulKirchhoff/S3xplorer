package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class BucketNameTest {

    @Test
    fun `accepts a simple name`() {
        assertEquals("my-bucket", BucketName("my-bucket").value)
    }

    @Test
    fun `accepts digits and dots`() {
        BucketName("bucket-123")
        BucketName("my.bucket.name")
    }

    @Test
    fun `rejects a name shorter than 3 characters`() {
        assertThrows<IllegalArgumentException> { BucketName("ab") }
    }

    @Test
    fun `rejects a name longer than 63 characters`() {
        assertThrows<IllegalArgumentException> { BucketName("a".repeat(64)) }
    }

    @Test
    fun `rejects underscore`() {
        assertThrows<IllegalArgumentException> { BucketName("my_bucket") }
    }

    @Test
    fun `rejects whitespace`() {
        assertThrows<IllegalArgumentException> { BucketName("my bucket") }
    }

    @Test
    fun `rejects blank name`() {
        assertThrows<IllegalArgumentException> { BucketName("") }
        assertThrows<IllegalArgumentException> { BucketName("   ") }
    }
}
