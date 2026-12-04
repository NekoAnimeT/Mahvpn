package ir.mahvpn.app.model

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "mahvpn")

data class SavedConfig(
    val name: String,
    val json: String,
    val host: String = "",
    val port: Int = 443,
    val protocol: String = ""
)

/**
 * Stores the active tunnel config plus a short "recently used" list
 * (most recent first, max [MAX_RECENTS]) in DataStore. Everything stays
 * on-device.
 */
class ConfigStore(private val context: Context) {

    private val keyName = stringPreferencesKey("config_name")
    private val keyText = stringPreferencesKey("config_text")
    private val keyRecents = stringPreferencesKey("recents_json")
    private val keyServers = stringPreferencesKey("servers_json")
    private val keySubUrl = stringPreferencesKey("sub_url")
    private val keyLastUpdate = stringPreferencesKey("sub_last_update")

    /** Servers fetched from the subscription. */
    val servers: Flow<List<SavedConfig>> = context.dataStore.data.map { prefs ->
        parseRecents(prefs[keyServers] ?: "[]")
    }

    val subUrl: Flow<String> = context.dataStore.data.map { it[keySubUrl] ?: DEFAULT_SUB_URL }
    val lastUpdate: Flow<String> = context.dataStore.data.map { it[keyLastUpdate] ?: "" }

    suspend fun saveServers(list: List<SavedConfig>, updatedAtLabel: String) {
        context.dataStore.edit { prefs ->
            prefs[keyServers] = encodeRecents(list)
            prefs[keyLastUpdate] = updatedAtLabel
        }
    }

    suspend fun setSubUrl(url: String) {
        context.dataStore.edit { it[keySubUrl] = url }
    }

    val savedName: Flow<String> = context.dataStore.data.map { it[keyName] ?: "" }
    val savedText: Flow<String> = context.dataStore.data.map { it[keyText] ?: "" }

    val recents: Flow<List<SavedConfig>> = context.dataStore.data.map { prefs ->
        parseRecents(prefs[keyRecents] ?: "[]")
    }

    suspend fun save(name: String, json: String) {
        context.dataStore.edit { prefs ->
            prefs[keyName] = name
            prefs[keyText] = json
            val updated = (listOf(SavedConfig(name, json)) +
                parseRecents(prefs[keyRecents] ?: "[]").filter { it.json != json })
                .take(MAX_RECENTS)
            prefs[keyRecents] = encodeRecents(updated)
        }
    }

    private fun parseRecents(raw: String): List<SavedConfig> = runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            SavedConfig(
                name = obj.getString("name"),
                json = obj.getString("json"),
                host = obj.optString("host"),
                port = obj.optInt("port", 443),
                protocol = obj.optString("protocol")
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeRecents(list: List<SavedConfig>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("name", it.name).put("json", it.json)
                    .put("host", it.host).put("port", it.port).put("protocol", it.protocol)
            )
        }
        return arr.toString()
    }

    companion object {
        const val MAX_RECENTS = 6
        const val DEFAULT_SUB_URL = "https://sub.plenix.cyou"
    }
}
