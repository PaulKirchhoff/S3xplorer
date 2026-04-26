package de.paulkirchhoff.s3xplorer.domain.model

@JvmInline
value class BucketName(val value: String) {
    init {
        require(value.isNotBlank()) { "Bucket name must not be blank" }
        require(value.length in 3..63) { "Bucket name must be between 3 and 63 characters" }
        require(value.all { it.isLetterOrDigit() || it == '-' || it == '.' }) {
            "Bucket name contains invalid characters"
        }
    }
}
