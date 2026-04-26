package de.paulkirchhoff.s3xplorer.infrastructure.storage.s3

import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.BucketName
import de.paulkirchhoff.s3xplorer.domain.model.ObjectEntry
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import software.amazon.awssdk.services.s3.model.CommonPrefix
import software.amazon.awssdk.services.s3.model.S3Object
import software.amazon.awssdk.services.s3.model.Bucket as S3Bucket

internal fun S3Bucket.toDomain(): Bucket = Bucket(
    name = BucketName(name()),
    creationInstant = creationDate(),
)

internal fun S3Object.toDomain(): ObjectEntry.File = ObjectEntry.File(
    key = ObjectKey(key()),
    sizeBytes = size() ?: 0L,
    lastModified = lastModified(),
)

internal fun CommonPrefix.toDomain(): ObjectEntry.Prefix = ObjectEntry.Prefix(
    key = ObjectKey(prefix()),
)
