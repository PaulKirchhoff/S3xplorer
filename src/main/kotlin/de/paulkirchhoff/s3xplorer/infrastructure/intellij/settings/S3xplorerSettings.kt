package de.paulkirchhoff.s3xplorer.infrastructure.intellij.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

/**
 * Persisted, **non-sensitive** configuration of the plugin.
 *
 * Stores the list of known connections: display name, endpoint, region,
 * path-style flag, and a credentials-ref pointer. The access/secret keys
 * themselves live in [com.intellij.ide.passwordSafe.PasswordSafe] (see
 * [de.paulkirchhoff.s3xplorer.infrastructure.intellij.credentialstore.PasswordSafeCredentialStore]
 * and ADR-0007).
 *
 * The storage file `s3xplorer.xml` sits next to IntelliJ's other
 * application-level configuration files (IDE config dir).
 */
@Service(Service.Level.APP)
@State(
    name = "de.paulkirchhoff.s3xplorer.settings",
    storages = [Storage("s3xplorer.xml")],
)
class S3xplorerSettings : PersistentStateComponent<S3xplorerSettings.State> {

    class State {
        @JvmField
        var connections: MutableList<ConnectionEntry> = mutableListOf()
    }

    class ConnectionEntry {
        @JvmField var id: String = ""
        @JvmField var displayName: String = ""
        @JvmField var endpoint: String = ""
        @JvmField var region: String? = null
        @JvmField var pathStyle: Boolean = true
        @JvmField var credentialsRef: String = ""
    }

    private var state: State = State()

    override fun getState(): State = state

    override fun loadState(state: State) {
        XmlSerializerUtil.copyBean(state, this.state)
    }

    fun replaceConnections(entries: List<ConnectionEntry>) {
        state.connections = entries.toMutableList()
    }
}
