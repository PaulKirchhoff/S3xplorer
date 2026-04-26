package de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings

import com.intellij.openapi.components.service
import com.intellij.openapi.options.Configurable
import com.intellij.ui.ToolbarDecorator
import com.intellij.ui.table.JBTable
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.port.ConnectionTestPort
import de.paulkirchhoff.s3xplorer.infrastructure.intellij.credentialstore.PasswordSafeCredentialStore
import de.paulkirchhoff.s3xplorer.infrastructure.storage.s3.S3StorageAdapter
import kotlinx.coroutines.runBlocking
import java.awt.BorderLayout
import java.awt.Dimension
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.ListSelectionModel

/**
 * Settings page for S3xplorer. Master list of [StorageConnection]s with
 * add / edit / remove actions. Credentials are staged in memory while the
 * dialog is open and only committed to the secret store on [apply].
 */
class S3xplorerConfigurable : Configurable {

    private val tableModel = ConnectionsTableModel()
    private val table = JBTable(tableModel).apply {
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION)
        setShowGrid(false)
        emptyText.text = "No connections configured."
    }

    // Initial snapshot taken at reset; used by isModified().
    private var initialConnections: List<StorageConnection> = emptyList()

    // Credentials the user entered or changed in this editing session. Committed on apply().
    private val pendingCredentials: MutableMap<CredentialsRef, Credentials> = mutableMapOf()

    // Refs of connections the user removed; their secrets are purged on apply().
    private val pendingDeletions: MutableSet<CredentialsRef> = mutableSetOf()

    private var panel: JComponent? = null

    override fun getDisplayName(): String = "S3xplorer"

    override fun createComponent(): JComponent {
        if (panel == null) {
            val decorated = ToolbarDecorator.createDecorator(table)
                .setAddAction { addConnection() }
                .setEditAction { editSelected() }
                .setRemoveAction { removeSelected() }
                .setEditActionUpdater { table.selectedRow >= 0 }
                .setRemoveActionUpdater { table.selectedRow >= 0 }
                .createPanel()
                .apply { preferredSize = Dimension(640, 320) }
            panel = JPanel(BorderLayout()).apply {
                add(decorated, BorderLayout.CENTER)
            }
        }
        return panel!!
    }

    override fun isModified(): Boolean =
        tableModel.snapshot() != initialConnections ||
            pendingCredentials.isNotEmpty() ||
            pendingDeletions.isNotEmpty()

    override fun reset() {
        val loaded = runBlocking { settingsAdapter().loadConnections() }
        tableModel.replaceAll(loaded)
        initialConnections = loaded
        pendingCredentials.clear()
        pendingDeletions.clear()
    }

    override fun apply() {
        val working = tableModel.snapshot()
        val adapter = settingsAdapter()
        val credentials = credentialStore()
        runBlocking {
            adapter.saveConnections(working)
            for (ref in pendingDeletions) {
                credentials.deleteCredentials(ref)
            }
            for ((ref, secrets) in pendingCredentials) {
                credentials.storeCredentials(ref, secrets)
            }
        }
        initialConnections = working
        pendingCredentials.clear()
        pendingDeletions.clear()
    }

    override fun disposeUIResources() {
        // Drop pending secrets from memory when the settings dialog closes.
        pendingCredentials.clear()
        pendingDeletions.clear()
        panel = null
    }

    private fun addConnection() {
        val dialog = ConnectionFormDialog(
            project = null,
            existing = null,
            existingCredentials = null,
            connectionTest = connectionTestPort(),
        )
        if (!dialog.showAndGet()) return
        val connection = dialog.toConnection()
        val secrets = dialog.toCredentials()
        val row = tableModel.addOrReplace(connection)
        pendingCredentials[connection.credentialsRef] = secrets
        pendingDeletions.remove(connection.credentialsRef)
        table.setRowSelectionInterval(row, row)
    }

    private fun editSelected() {
        val row = table.selectedRow
        if (row < 0) return
        val existing = tableModel.getRowAt(row)
        val currentCredentials = pendingCredentials[existing.credentialsRef]
            ?: runBlocking { credentialStore().loadCredentials(existing.credentialsRef) }
        val dialog = ConnectionFormDialog(
            project = null,
            existing = existing,
            existingCredentials = currentCredentials,
            connectionTest = connectionTestPort(),
        )
        if (!dialog.showAndGet()) return
        val updated = dialog.toConnection()
        pendingCredentials[updated.credentialsRef] = dialog.toCredentials()
        tableModel.addOrReplace(updated)
    }

    private fun removeSelected() {
        val row = table.selectedRow
        if (row < 0) return
        val removed = tableModel.removeAt(row)
        pendingCredentials.remove(removed.credentialsRef)
        pendingDeletions += removed.credentialsRef
    }

    private fun settingsAdapter(): PersistentStateSettingsAdapter =
        PersistentStateSettingsAdapter(service<S3xplorerSettings>())

    private fun credentialStore(): PasswordSafeCredentialStore =
        service()

    // S3StorageAdapter is stateless and creates a short-lived S3 client per call,
    // so instantiating a fresh one per dialog open is cheap and keeps secrets
    // from leaking across settings sessions.
    private fun connectionTestPort(): ConnectionTestPort = S3StorageAdapter()
}
