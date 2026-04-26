package de.paulkirchhoff.s3xplorer.domain.model

@JvmInline
value class ObjectKey(val value: String) {
    init {
        require(value.isNotEmpty()) { "Object key must not be empty" }
    }
}
