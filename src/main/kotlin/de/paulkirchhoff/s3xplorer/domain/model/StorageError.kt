package de.paulkirchhoff.s3xplorer.domain.model

/**
 * Categorized domain errors for storage operations. Adapters must translate
 * raw SDK exceptions into one of these variants; the application layer must
 * never see or forward raw SDK throwables.
 *
 * The categories match the outcomes required by R2 in ai-context/requirements.md.
 */
sealed interface StorageError {
    data class Validation(val message: String) : StorageError
    data object Authentication : StorageError
    data object Authorization : StorageError
    data object EndpointUnreachable : StorageError
    data object Timeout : StorageError
    data class Unexpected(val message: String) : StorageError
}
