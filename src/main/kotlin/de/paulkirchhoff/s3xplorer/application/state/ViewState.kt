package de.paulkirchhoff.s3xplorer.application.state

/**
 * Explicit presentation state for any data-producing operation. Mirrors the
 * four states required by ai-context/tasks.md T5.3 so that UI components
 * never have to infer "no data" from nulls or "loading" from spinners.
 */
sealed interface ViewState<out T> {
    data object Loading : ViewState<Nothing>
    data class Loaded<T>(val data: T) : ViewState<T>
    data object Empty : ViewState<Nothing>
    data class Error(val message: String) : ViewState<Nothing>
}
