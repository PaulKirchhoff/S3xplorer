package de.paulkirchhoff.s3xplorer.domain.model

import java.time.Instant

/**
 * An entry inside a bucket listing. Modeled as a sealed hierarchy so that
 * "folders" (S3 common prefixes) and actual objects are distinguishable
 * without attribute sniffing.
 */
sealed interface ObjectEntry {
    val key: ObjectKey

    data class File(
        override val key: ObjectKey,
        val sizeBytes: Long,
        val lastModified: Instant?,
    ) : ObjectEntry {
        init {
            require(sizeBytes >= 0) { "Size must be non-negative" }
        }
    }

    /** A common prefix ("folder") in a delimited object listing. */
    data class Prefix(
        override val key: ObjectKey,
    ) : ObjectEntry
}
