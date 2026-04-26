package de.paulkirchhoff.s3xplorer.domain.model

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class ObjectKeyTest {

    @Test
    fun `accepts a non-empty key`() {
        assertEquals("folder/file.txt", ObjectKey("folder/file.txt").value)
    }

    @Test
    fun `rejects an empty key`() {
        assertThrows<IllegalArgumentException> { ObjectKey("") }
    }
}
