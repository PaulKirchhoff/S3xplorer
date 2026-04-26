package de.paulkirchhoff.s3xplorer.domain.model

import java.util.UUID

@JvmInline
value class ConnectionId(val value: String) {
    init {
        require(value.isNotBlank()) { "ConnectionId must not be blank" }
    }

    companion object {
        fun random(): ConnectionId = ConnectionId(UUID.randomUUID().toString())
    }
}
