package de.paulkirchhoff.s3xplorer.domain.model

/**
 * Wraps a sensitive string. Its [toString] deliberately redacts the content so that
 * accidental logging or inclusion in exception messages does not leak the secret.
 * Use [reveal] only at the boundary where the value is actually consumed.
 */
@JvmInline
value class SecretValue(private val raw: String) {
    init {
        require(raw.isNotEmpty()) { "Secret must not be empty" }
    }

    fun reveal(): String = raw

    override fun toString(): String = "***"
}
