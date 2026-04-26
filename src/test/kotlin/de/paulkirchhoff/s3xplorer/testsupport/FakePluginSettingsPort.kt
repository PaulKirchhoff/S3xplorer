package de.paulkirchhoff.s3xplorer.testsupport

import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.port.PluginSettingsPort

class FakePluginSettingsPort(initial: List<StorageConnection> = emptyList()) : PluginSettingsPort {
    private var stored: List<StorageConnection> = initial
    var saveCallCount: Int = 0
        private set

    override suspend fun loadConnections(): List<StorageConnection> = stored

    override suspend fun saveConnections(connections: List<StorageConnection>) {
        stored = connections.toList()
        saveCallCount++
    }

    fun current(): List<StorageConnection> = stored
}
