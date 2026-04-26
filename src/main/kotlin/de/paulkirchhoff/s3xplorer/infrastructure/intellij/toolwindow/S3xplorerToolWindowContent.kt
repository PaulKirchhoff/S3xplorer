package de.paulkirchhoff.s3xplorer.infrastructure.intellij.toolwindow

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import de.paulkirchhoff.s3xplorer.application.state.ViewState
import de.paulkirchhoff.s3xplorer.domain.model.Bucket
import de.paulkirchhoff.s3xplorer.domain.model.ObjectEntry
import de.paulkirchhoff.s3xplorer.domain.model.ObjectKey
import de.paulkirchhoff.s3xplorer.domain.model.ObjectListing
import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import de.paulkirchhoff.s3xplorer.infrastructure.intellij.notification.S3xplorerNotifications
import de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings.S3xplorerConfigurable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.awt.BorderLayout
import java.awt.Component
import java.awt.FlowLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.DefaultComboBoxModel
import javax.swing.DefaultListCellRenderer
import javax.swing.DefaultListModel
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.JSplitPane
import javax.swing.ListSelectionModel
import javax.swing.SwingConstants

/**
 * The tool window's Swing component tree. Observes [S3xplorerToolWindowViewModel]
 * [kotlinx.coroutines.flow.StateFlow]s on the provided [scope] (pinned to the EDT)
 * and re-renders the four states explicitly.
 */
class S3xplorerToolWindowContent(
    private val project: Project,
    private val viewModel: S3xplorerToolWindowViewModel,
    private val scope: CoroutineScope,
) {
    private val connectionCombo = ComboBox<StorageConnection>()
    private val connectionStatus = JBLabel()

    private val bucketsListModel = DefaultListModel<Bucket>()
    private val bucketsList = JBList(bucketsListModel)
    private val bucketsStatus = JBLabel()

    private val objectsListModel = DefaultListModel<ObjectEntry>()
    private val objectsList = JBList(objectsListModel)
    private val objectsStatus = JBLabel()
    private val breadcrumbLabel = JBLabel("/")
    private val upButton = JButton(AllIcons.Nodes.UpLevel).apply {
        toolTipText = "Go up one level"
        isEnabled = false
    }
    private val loadMoreButton = JButton("Load more").apply {
        toolTipText = "Fetch the next page of objects"
        isVisible = false
    }

    // Guards against echoing UI-driven change events while we're applying
    // programmatic updates from the view model.
    private var suppressSelectionEvents = false

    val component: JComponent = buildComponent()

    init {
        attachListeners()
        observeViewModel()
    }

    private fun buildComponent(): JComponent {
        val root = JPanel(BorderLayout()).apply {
            border = JBUI.Borders.empty(4)
        }

        val actionGroup = DefaultActionGroup().apply {
            add(RefreshAction())
            add(OpenSettingsAction())
        }
        val toolbar = ActionManager.getInstance().createActionToolbar(
            /* place = */ TOOLBAR_PLACE,
            /* actionGroup = */ actionGroup,
            /* horizontal = */ true,
        )
        toolbar.targetComponent = root

        val connectionPanel = JPanel(BorderLayout(JBUI.scale(4), 0)).apply {
            add(JBLabel("Connection:"), BorderLayout.WEST)
            add(connectionCombo, BorderLayout.CENTER)
        }

        val topPanel = JPanel(BorderLayout(JBUI.scale(8), 0)).apply {
            add(toolbar.component, BorderLayout.WEST)
            add(connectionPanel, BorderLayout.CENTER)
            add(connectionStatus, BorderLayout.SOUTH)
        }

        bucketsList.selectionMode = ListSelectionModel.SINGLE_SELECTION
        bucketsList.cellRenderer = BucketCellRenderer()

        val bucketsPanel = JPanel(BorderLayout()).apply {
            add(JBLabel("Buckets").apply { border = JBUI.Borders.empty(2, 4) }, BorderLayout.NORTH)
            add(JBScrollPane(bucketsList), BorderLayout.CENTER)
            add(bucketsStatus.apply { border = JBUI.Borders.empty(2, 4) }, BorderLayout.SOUTH)
        }

        objectsList.selectionMode = ListSelectionModel.SINGLE_SELECTION
        objectsList.cellRenderer = ObjectEntryCellRenderer()

        val breadcrumbBar = JPanel(FlowLayout(FlowLayout.LEFT, JBUI.scale(4), 0)).apply {
            add(upButton)
            add(breadcrumbLabel)
        }
        val objectsHeader = JPanel(BorderLayout()).apply {
            add(JBLabel("Objects").apply { border = JBUI.Borders.empty(2, 4) }, BorderLayout.WEST)
            add(breadcrumbBar, BorderLayout.CENTER)
        }

        val objectsFooter = JPanel(BorderLayout()).apply {
            add(objectsStatus.apply { border = JBUI.Borders.empty(2, 4) }, BorderLayout.CENTER)
            add(loadMoreButton, BorderLayout.EAST)
        }
        val objectsPanel = JPanel(BorderLayout()).apply {
            add(objectsHeader, BorderLayout.NORTH)
            add(JBScrollPane(objectsList), BorderLayout.CENTER)
            add(objectsFooter, BorderLayout.SOUTH)
        }

        val split = JSplitPane(JSplitPane.HORIZONTAL_SPLIT, bucketsPanel, objectsPanel).apply {
            resizeWeight = 0.33
            dividerLocation = JBUI.scale(240)
        }

        root.add(topPanel, BorderLayout.NORTH)
        root.add(split, BorderLayout.CENTER)
        return root
    }

    private fun attachListeners() {
        connectionCombo.renderer = ConnectionRenderer()
        connectionCombo.addActionListener {
            if (suppressSelectionEvents) return@addActionListener
            viewModel.selectConnection(connectionCombo.selectedItem as? StorageConnection)
        }

        bucketsList.addListSelectionListener { event ->
            if (event.valueIsAdjusting || suppressSelectionEvents) return@addListSelectionListener
            viewModel.selectBucket(bucketsList.selectedValue?.name)
        }

        objectsList.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount != 2) return
                val index = objectsList.locationToIndex(e.point)
                if (index < 0) return
                val entry = objectsListModel.getElementAt(index)
                if (entry is ObjectEntry.Prefix) {
                    viewModel.navigateTo(entry.key)
                }
            }
        })

        upButton.addActionListener {
            val current = viewModel.prefix.value ?: return@addActionListener
            viewModel.navigateTo(parentPrefix(current))
        }

        loadMoreButton.addActionListener { viewModel.loadMore() }
    }

    private fun observeViewModel() {
        scope.launch { viewModel.connections.collect(::renderConnections) }
        scope.launch { viewModel.buckets.collect(::renderBuckets) }
        scope.launch { viewModel.objects.collect(::renderObjects) }
        scope.launch { viewModel.prefix.collect(::renderBreadcrumb) }
        scope.launch { viewModel.loadingMore.collect(::renderLoadingMore) }
        scope.launch { viewModel.loadMoreError.collect(::renderLoadMoreError) }
    }

    private fun renderConnections(state: ViewState<List<StorageConnection>>) {
        suppressSelectionEvents = true
        try {
            when (state) {
                ViewState.Loading -> {
                    connectionStatus.text = "Loading connections…"
                    connectionCombo.isEnabled = false
                }
                is ViewState.Loaded -> {
                    val previouslySelected = connectionCombo.selectedItem as? StorageConnection
                    connectionCombo.model = DefaultComboBoxModel(state.data.toTypedArray())
                    val toSelect = state.data.firstOrNull { it.id == previouslySelected?.id }
                        ?: state.data.first()
                    connectionCombo.selectedItem = toSelect
                    connectionCombo.isEnabled = true
                    connectionStatus.text = ""
                }
                ViewState.Empty -> {
                    connectionCombo.model = DefaultComboBoxModel()
                    connectionCombo.isEnabled = false
                    connectionStatus.text = "No connections. Open Settings | Tools | S3xplorer to add one."
                }
                is ViewState.Error -> {
                    connectionCombo.isEnabled = false
                    connectionStatus.text = state.message
                }
            }
        } finally {
            suppressSelectionEvents = false
        }
    }

    private fun renderBuckets(state: ViewState<List<Bucket>>) {
        suppressSelectionEvents = true
        try {
            bucketsListModel.clear()
            when (state) {
                ViewState.Loading -> bucketsStatus.text = "Loading buckets…"
                is ViewState.Loaded -> {
                    state.data.forEach { bucketsListModel.addElement(it) }
                    bucketsStatus.text = ""
                }
                ViewState.Empty -> bucketsStatus.text = "No buckets."
                is ViewState.Error -> {
                    bucketsStatus.text = state.message
                    S3xplorerNotifications.error(project, "Failed to load buckets", state.message)
                }
            }
        } finally {
            suppressSelectionEvents = false
        }
    }

    private fun renderObjects(state: ViewState<ObjectListing>) {
        objectsListModel.clear()
        when (state) {
            ViewState.Loading -> {
                objectsStatus.text = "Loading objects…"
                loadMoreButton.isVisible = false
            }
            is ViewState.Loaded -> {
                state.data.entries.forEach { objectsListModel.addElement(it) }
                objectsStatus.text = if (state.data.hasMore) {
                    "${state.data.entries.size} entries (more available)"
                } else {
                    "${state.data.entries.size} entries"
                }
                loadMoreButton.isVisible = state.data.hasMore
            }
            ViewState.Empty -> {
                objectsStatus.text = "No objects at this level."
                loadMoreButton.isVisible = false
            }
            is ViewState.Error -> {
                objectsStatus.text = state.message
                loadMoreButton.isVisible = false
                S3xplorerNotifications.error(project, "Failed to load objects", state.message)
            }
        }
    }

    private fun renderLoadingMore(loading: Boolean) {
        loadMoreButton.isEnabled = !loading
        loadMoreButton.text = if (loading) "Loading…" else "Load more"
    }

    private fun renderLoadMoreError(message: String?) {
        if (message.isNullOrEmpty()) return
        S3xplorerNotifications.error(project, "Failed to load more objects", message)
        viewModel.consumeLoadMoreError()
    }

    private fun renderBreadcrumb(prefix: ObjectKey?) {
        breadcrumbLabel.text = "/" + (prefix?.value ?: "")
        upButton.isEnabled = prefix != null
    }

    private fun parentPrefix(prefix: ObjectKey): ObjectKey? {
        val trimmed = prefix.value.trimEnd('/')
        val lastSlash = trimmed.lastIndexOf('/')
        return if (lastSlash >= 0) ObjectKey(trimmed.substring(0, lastSlash + 1)) else null
    }

    private inner class ConnectionRenderer : DefaultListCellRenderer() {
        override fun getListCellRendererComponent(
            list: JList<*>?,
            value: Any?,
            index: Int,
            isSelected: Boolean,
            cellHasFocus: Boolean,
        ): Component {
            val text = (value as? StorageConnection)?.displayName ?: ""
            return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus)
        }
    }

    private inner class BucketCellRenderer : DefaultListCellRenderer() {
        override fun getListCellRendererComponent(
            list: JList<*>?,
            value: Any?,
            index: Int,
            isSelected: Boolean,
            cellHasFocus: Boolean,
        ): Component {
            val text = (value as? Bucket)?.name?.value ?: ""
            val component = super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus)
            icon = AllIcons.Nodes.Folder
            horizontalTextPosition = SwingConstants.RIGHT
            return component
        }
    }

    private inner class ObjectEntryCellRenderer : DefaultListCellRenderer() {
        override fun getListCellRendererComponent(
            list: JList<*>?,
            value: Any?,
            index: Int,
            isSelected: Boolean,
            cellHasFocus: Boolean,
        ): Component {
            val (text, entryIcon) = when (val entry = value as? ObjectEntry) {
                is ObjectEntry.File -> "${entry.key.value}  (${humanBytes(entry.sizeBytes)})" to AllIcons.FileTypes.Any_type
                is ObjectEntry.Prefix -> entry.key.value to AllIcons.Nodes.Folder
                null -> "" to null
            }
            val component = super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus)
            icon = entryIcon
            horizontalTextPosition = SwingConstants.RIGHT
            return component
        }
    }

    private inner class RefreshAction : AnAction(
        "Refresh",
        "Reload connections, buckets, and objects",
        AllIcons.Actions.Refresh,
    ) {
        override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT
        override fun actionPerformed(e: AnActionEvent) {
            viewModel.loadConnections()
            if (viewModel.selectedConnection.value != null) viewModel.refreshBuckets()
            if (viewModel.selectedBucket.value != null) viewModel.refreshObjects()
        }
    }

    private inner class OpenSettingsAction : AnAction(
        "Open Settings",
        "Open S3xplorer settings",
        AllIcons.General.Settings,
    ) {
        override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT
        override fun actionPerformed(e: AnActionEvent) {
            ShowSettingsUtil.getInstance().showSettingsDialog(project, S3xplorerConfigurable::class.java)
        }
    }

    private companion object {
        const val TOOLBAR_PLACE = "S3xplorerToolWindow"

        fun humanBytes(bytes: Long): String = when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024 -> "${bytes / 1024} KB"
            bytes < 1024L * 1024 * 1024 -> "${bytes / (1024L * 1024)} MB"
            else -> "${bytes / (1024L * 1024 * 1024)} GB"
        }
    }
}
