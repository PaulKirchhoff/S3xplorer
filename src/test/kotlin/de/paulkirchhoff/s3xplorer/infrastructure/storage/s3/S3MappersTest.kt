package de.paulkirchhoff.s3xplorer.infrastructure.storage.s3

import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ObjectEntry
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import org.junit.jupiter.api.Test
import software.amazon.awssdk.services.s3.model.CommonPrefix
import software.amazon.awssdk.services.s3.model.S3Object
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import software.amazon.awssdk.services.s3.model.Bucket as S3Bucket

class S3MappersTest {

    @Test
    fun `maps an S3 bucket to the domain bucket`() {
        val created = Instant.parse("2024-01-01T00:00:00Z")
        val s3 = S3Bucket.builder().name("my-bucket").creationDate(created).build()

        val domain = s3.toDomain()

        assertEquals(BucketName("my-bucket"), domain.name)
        assertEquals(created, domain.creationInstant)
    }

    @Test
    fun `maps an S3 object to a File entry`() {
        val lm = Instant.parse("2024-06-01T12:00:00Z")
        val obj = S3Object.builder().key("folder/a.txt").size(42L).lastModified(lm).build()

        assertEquals(ObjectEntry.File(ObjectKey("folder/a.txt"), sizeBytes = 42L, lastModified = lm), obj.toDomain())
    }

    @Test
    fun `an S3 object without size is treated as zero bytes`() {
        val obj = S3Object.builder().key("empty.txt").build()
        assertEquals(0L, obj.toDomain().sizeBytes)
    }

    @Test
    fun `an S3 object without lastModified keeps it null in the domain`() {
        val obj = S3Object.builder().key("x").size(1L).build()
        assertNull(obj.toDomain().lastModified)
    }

    @Test
    fun `maps a common prefix to a Prefix entry`() {
        val cp = CommonPrefix.builder().prefix("folder/").build()
        assertEquals(ObjectEntry.Prefix(ObjectKey("folder/")), cp.toDomain())
    }
}
