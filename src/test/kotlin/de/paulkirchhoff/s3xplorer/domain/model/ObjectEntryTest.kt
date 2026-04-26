package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class ObjectEntryTest {

    @Test
    fun `File accepts non-negative size`() {
        val file = ObjectEntry.File(ObjectKey("a.txt"), sizeBytes = 0, lastModified = null)
        assertEquals(0L, file.sizeBytes)
    }

    @Test
    fun `File rejects negative size`() {
        assertThrows<IllegalArgumentException> {
            ObjectEntry.File(ObjectKey("a.txt"), sizeBytes = -1, lastModified = null)
        }
    }

    @Test
    fun `Prefix exposes the key`() {
        val prefix = ObjectEntry.Prefix(ObjectKey("folder/"))
        assertEquals("folder/", prefix.key.value)
    }
}
