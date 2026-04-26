package de.paulkirchhoff.s3xplorer.infrastructure.intellij.toolwindow

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.EDT
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory
import de.paulkirchhoff.s3xplorer.application.usecase.BrowseObjectsUseCase
import de.paulkirchhoff.s3xplorer.application.usecase.ListBucketsUseCase
import de.paulkirchhoff.s3xplorer.application.usecase.ListConnectionsUseCase
import de.paulkirchhoff.s3xplorer.infrastructure.intellij.credentialstore.PasswordSafeCredentialStore
import de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings.PersistentStateSettingsAdapter
import de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings.S3xplorerSettings
import de.paulkirchhoff.s3xplorer.infrastructure.storage.s3.S3StorageAdapter
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Wires up the tool window. Acts as the composition root for the adapter graph
 * (single-module bootstrap per ADR-0003). The coroutine scope is tied to the
 * tool window's disposable so cancellation is automatic when the tool window
 * goes away.
 */
class S3xplorerToolWindowFactory : ToolWindowFactory {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val settings = service<S3xplorerSettings>()
        val credentialStore = service<PasswordSafeCredentialStore>()
        val settingsAdapter = PersistentStateSettingsAdapter(settings)
        val storageAdapter = S3StorageAdapter()

        val scope = CoroutineScope(
            SupervisorJob() + Dispatchers.EDT + CoroutineName("S3xplorerToolWindow"),
        )
        Disposer.register(toolWindow.disposable, Disposable { scope.cancel() })

        val viewModel = S3xplorerToolWindowViewModel(
            listConnections = ListConnectionsUseCase(settingsAdapter),
            listBuckets = ListBucketsUseCase(storageAdapter, credentialStore),
            browseObjects = BrowseObjectsUseCase(storageAdapter, credentialStore),
            scope = scope,
        )

        val content = S3xplorerToolWindowContent(project, viewModel, scope)
        toolWindow.contentManager.addContent(
            ContentFactory.getInstance().createContent(content.component, null, false),
        )

        viewModel.loadConnections()
    }

    override fun shouldBeAvailable(project: Project): Boolean = true
}
