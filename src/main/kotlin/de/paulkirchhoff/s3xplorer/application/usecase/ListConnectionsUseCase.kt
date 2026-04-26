package de.paulkirchhoff.s3xplorer.application.usecase

import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.port.PluginSettingsPort

class ListConnectionsUseCase(
    private val settings: PluginSettingsPort,
) {
    suspend operator fun invoke(): List<StorageConnection> = settings.loadConnections()
}
