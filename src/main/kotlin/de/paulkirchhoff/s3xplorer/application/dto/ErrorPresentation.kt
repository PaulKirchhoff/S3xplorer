package de.paulkirchhoff.s3xplorer.application.dto

import de.paulkirchhoff.s3xplorer.domain.model.StorageError

/**
 * UI-neutral presentation text for a [StorageError]. Kept in the application
 * layer so that UI adapters depend only on stable strings rather than on the
 * domain's error hierarchy. A later IntelliJ adapter may still wrap/localize
 * these strings; this is the default source of truth.
 */
fun StorageError.toDisplayMessage(): String = when (this) {
    is StorageError.Validation       -> "Invalid configuration: $message"
    StorageError.Authentication      -> "Authentication failed. Check access key and secret key."
    StorageError.Authorization       -> "Access denied for this operation."
    StorageError.EndpointUnreachable -> "Endpoint is not reachable. Check URL and network."
    StorageError.Timeout             -> "Request timed out."
    is StorageError.Unexpected       -> "Unexpected error: $message"
}
