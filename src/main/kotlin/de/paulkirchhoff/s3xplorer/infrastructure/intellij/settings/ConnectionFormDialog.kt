package de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings

import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBPasswordField
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import de.paulkirchhoff.s3xplorer.application.dto.toDisplayMessage
import de.paulkirchhoff.s3xplorer.domain.model.ConnectionId
import de.paulkirchhoff.s3xplorer.domain.model.ConnectionStatus
import de.paulkirchhoff.s3xplorer.domain.model.Credentials
import de.paulkirchhoff.s3xplorer.domain.model.CredentialsRef
import de.paulkirchhoff.s3xplorer.domain.model.Endpoint
import de.paulkirchhoff.s3xplorer.domain.model.SecretValue
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.domain.port.ConnectionTestPort
import kotlinx.coroutines.runBlocking
import java.awt.event.ActionEvent
import javax.swing.AbstractAction
import javax.swing.Action
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Dialog for adding or editing a connection together with its credentials.
 *
 * Existing credentials are pre-filled if supplied; the caller (the Configurable)
 * is responsible for loading them from the credential store and for committing
 * the result back to the credential store on apply.
 *
 * The left-side `Test Connection` action runs the entered values against
 * [connectionTest] in a modal, cancelable progress dialog so the EDT is not
 * blocked while the network round-trip happens.
 */
internal class ConnectionFormDialog(
    project: Project?,
    private val existing: StorageConnection?,
    existingCredentials: Credentials?,
    private val connectionTest: ConnectionTestPort,
) : DialogWrapper(project, true) {

    private val nameField = JBTextField(existing?.displayName.orEmpty())
    private val endpointField = JBTextField(existing?.endpoint?.url.orEmpty())
    private val regionField = JBTextField(existing?.region.orEmpty())
    private val pathStyleBox = JBCheckBox("Path-style access", existing?.pathStyle ?: true)
    private val accessKeyField = JBPasswordField().apply {
        text = existingCredentials?.accessKey?.reveal().orEmpty()
    }
    private val secretKeyField = JBPasswordField().apply {
        text = existingCredentials?.secretKey?.reveal().orEmpty()
    }

    init {
        title = if (existing == null) "Add S3xplorer Connection" else "Edit S3xplorer Connection"
        init()
    }

    override fun createCenterPanel(): JComponent =
        FormBuilder.createFormBuilder()
            .addLabeledComponent("Display name:", nameField)
            .addLabeledComponent("Endpoint URL:", endpointField)
            .addLabeledComponent("Region:", regionField)
            .addComponent(pathStyleBox)
            .addLabeledComponent("Access key:", accessKeyField)
            .addLabeledComponent("Secret key:", secretKeyField)
            .addComponentFillVertically(JPanel(), 0)
            .panel

    override fun getPreferredFocusedComponent(): JComponent =
        if (existing == null) nameField else endpointField

    override fun createLeftSideActions(): Array<Action> = arrayOf(TestConnectionAction())

    override fun doValidate(): ValidationInfo? {
        if (nameField.text.isNullOrBlank()) {
            return ValidationInfo("Display name must not be blank", nameField)
        }
        val url = endpointField.text?.trim().orEmpty()
        if (url.isEmpty()) return ValidationInfo("Endpoint URL must not be blank", endpointField)
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return ValidationInfo("Endpoint URL must start with http:// or https://", endpointField)
        }
        if (accessKeyField.password.isEmpty()) {
            return ValidationInfo("Access key must not be empty", accessKeyField)
        }
        if (secretKeyField.password.isEmpty()) {
            return ValidationInfo("Secret key must not be empty", secretKeyField)
        }
        return null
    }

    /** The connection as entered. Only call after [doValidate] returned null. */
    fun toConnection(): StorageConnection {
        val id = existing?.id ?: ConnectionId.random()
        val ref = existing?.credentialsRef ?: CredentialsRef.forConnection(id)
        return StorageConnection(
            id = id,
            displayName = nameField.text.trim(),
            endpoint = Endpoint(endpointField.text.trim()),
            region = regionField.text.trim().ifEmpty { null },
            pathStyle = pathStyleBox.isSelected,
            credentialsRef = ref,
        )
    }

    /** Credentials as entered. Only call after [doValidate] returned null. */
    fun toCredentials(): Credentials = Credentials(
        accessKey = SecretValue(String(accessKeyField.password)),
        secretKey = SecretValue(String(secretKeyField.password)),
    )

    private inner class TestConnectionAction : AbstractAction("Test Connection") {
        override fun actionPerformed(e: ActionEvent) {
            val validationError = doValidate()
            if (validationError != null) {
                Messages.showErrorDialog(contentPane, validationError.message, "Test Connection")
                return
            }
            val connection = toConnection()
            val credentials = toCredentials()

            var status: ConnectionStatus? = null
            val completed = ProgressManager.getInstance().runProcessWithProgressSynchronously(
                Runnable {
                    // Dedicated runBlocking on the progress thread; the storage adapter hops to IO internally.
                    status = runBlocking { connectionTest.test(connection, credentials) }
                },
                "Testing connection to ${connection.displayName}",
                /* canBeCanceled = */ true,
                /* project = */ null,
            )

            if (!completed) return
            when (val result = status) {
                ConnectionStatus.Ok -> Messages.showInfoMessage(contentPane, "Connection succeeded.", "Test Connection")
                is ConnectionStatus.Failed -> Messages.showErrorDialog(contentPane, result.error.toDisplayMessage(), "Test Connection")
                null -> Messages.showWarningDialog(contentPane, "Test did not complete.", "Test Connection")
            }
        }
    }
}
