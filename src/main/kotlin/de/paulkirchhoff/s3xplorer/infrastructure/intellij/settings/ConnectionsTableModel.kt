package de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings

import de.paulkirchhoff.s3xplorer.domain.model.StorageConnection
import javax.swing.table.AbstractTableModel

/**
 * Table model for the settings page connection list. Holds the in-UI working
 * set of [StorageConnection]s; credentials are never exposed here, only
 * metadata shown in the table (name / endpoint / region).
 */
internal class ConnectionsTableModel(initial: List<StorageConnection> = emptyList()) : AbstractTableModel() {

    private val rows: MutableList<StorageConnection> = initial.toMutableList()

    fun snapshot(): List<StorageConnection> = rows.toList()

    fun getRowAt(rowIndex: Int): StorageConnection = rows[rowIndex]

    fun replaceAll(connections: List<StorageConnection>) {
        rows.clear()
        rows.addAll(connections)
        fireTableDataChanged()
    }

    /** Replace an entry with the same id, or append. Returns the row index of the resulting entry. */
    fun addOrReplace(connection: StorageConnection): Int {
        val existingIndex = rows.indexOfFirst { it.id == connection.id }
        return if (existingIndex >= 0) {
            rows[existingIndex] = connection
            fireTableRowsUpdated(existingIndex, existingIndex)
            existingIndex
        } else {
            rows.add(connection)
            val newIndex = rows.lastIndex
            fireTableRowsInserted(newIndex, newIndex)
            newIndex
        }
    }

    fun removeAt(rowIndex: Int): StorageConnection {
        val removed = rows.removeAt(rowIndex)
        fireTableRowsDeleted(rowIndex, rowIndex)
        return removed
    }

    override fun getRowCount(): Int = rows.size
    override fun getColumnCount(): Int = COLUMN_NAMES.size
    override fun getColumnName(column: Int): String = COLUMN_NAMES[column]
    override fun isCellEditable(rowIndex: Int, columnIndex: Int): Boolean = false

    override fun getValueAt(rowIndex: Int, columnIndex: Int): Any? {
        val row = rows[rowIndex]
        return when (columnIndex) {
            0 -> row.displayName
            1 -> row.endpoint.url
            2 -> row.region ?: ""
            else -> null
        }
    }

    private companion object {
        val COLUMN_NAMES = arrayOf("Name", "Endpoint", "Region")
    }
}
