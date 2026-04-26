package de.paulkirchhoff.s3xplorer.domain.model

import java.time.Instant

data class Bucket(
    val name: BucketName,
    val creationInstant: Instant?,
)
