package de.paulkirchhoff.s3xplorer.domain.model

sealed interface ConnectionStatus {
    data object Ok : ConnectionStatus
    data class Failed(val error: StorageError) : ConnectionStatus
}
