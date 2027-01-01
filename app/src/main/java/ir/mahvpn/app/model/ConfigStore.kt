package ir.mahvpn.app.model

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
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

    val subUrl: Flow<String> = context.dataStore.data.map { it[keySubUrl] ?: "" }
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

    // ---- per-mode feeds (v2.1) ----

    private val keyLanternServers = stringPreferencesKey("lantern_servers_json")
    private val keyServerlessServers = stringPreferencesKey("serverless_servers_json")
    private val keyMitmServers = stringPreferencesKey("mitm_servers_json")

    val lanternServers: Flow<List<SavedConfig>> = context.dataStore.data.map { prefs ->
        parseRecents(prefs[keyLanternServers] ?: "[]")
    }

    val serverlessServers: Flow<List<SavedConfig>> = context.dataStore.data.map { prefs ->
        parseRecents(prefs[keyServerlessServers] ?: "[]")
    }

    val mitmServers: Flow<List<SavedConfig>> = context.dataStore.data.map { prefs ->
        parseRecents(prefs[keyMitmServers] ?: "[]")
    }

    suspend fun saveLanternServers(list: List<SavedConfig>) {
        context.dataStore.edit { it[keyLanternServers] = encodeRecents(list) }
    }

    suspend fun saveServerlessServers(list: List<SavedConfig>) {
        context.dataStore.edit { it[keyServerlessServers] = encodeRecents(list) }
    }

    suspend fun saveMitmServers(list: List<SavedConfig>) {
        context.dataStore.edit { it[keyMitmServers] = encodeRecents(list) }
    }

    // ---- one-time defaults migration (v2.1) ----

    private val keyDefaultsV21 = booleanPreferencesKey("defaults_v21_done")

    /**
     * Fragment must be OFF unless the user turns it on. Older builds
     * could switch it on automatically (the removed MASK mode forced
     * it), so reset it once for existing installs.
     */
    suspend fun ensureDefaultsV21() {
        context.dataStore.edit { prefs ->
            if (prefs[keyDefaultsV21] != true) {
                prefs[keyFragment] = false
                prefs[keyDefaultsV21] = true
            }
        }
    }

    // ---- advanced settings (v1.2) ----

    private val keyFragment = booleanPreferencesKey("fragment_enabled")
    private val keyKillSwitch = booleanPreferencesKey("kill_switch")
    private val keyAutoReconnect = booleanPreferencesKey("auto_reconnect")
    private val keyExcludedApps = stringPreferencesKey("excluded_apps")
    private val keyWarpReg = stringPreferencesKey("warp_registration")
    private val keyWasConnected = booleanPreferencesKey("was_connected")
    private val keyThemeMode = stringPreferencesKey("theme_mode")
    private val keySplashSeen = booleanPreferencesKey("splash_seen_v1")
    private val keyProtocolMode = stringPreferencesKey("protocol_mode")
    private val keyMimetDomain = stringPreferencesKey("mimet_domain")

    /** FinalMask TCP fragmentation for TLS/Reality (anti-DPI). */
    val fragmentEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[keyFragment] ?: false }

    /** Keep a block-all TUN up if the tunnel drops unexpectedly. */
    val killSwitch: Flow<Boolean> =
        context.dataStore.data.map { it[keyKillSwitch] ?: false }

    /** Reconnect automatically after process death / reboot. */
    val autoReconnect: Flow<Boolean> =
        context.dataStore.data.map { it[keyAutoReconnect] ?: false }

    /** Packages the user chose to bypass the VPN (split tunneling). */
    val excludedApps: Flow<Set<String>> = context.dataStore.data.map {
        it[keyExcludedApps]?.split("\n")?.filter { p -> p.isNotBlank() }?.toSet()
            ?: emptySet()
    }

    /** This device's own WARP registration JSON (see WarpRegistrar). */
    val warpRegistration: Flow<String> =
        context.dataStore.data.map { it[keyWarpReg] ?: "" }

    /** True while a session the user started has not been ended by them. */
    val wasConnected: Flow<Boolean> =
        context.dataStore.data.map { it[keyWasConnected] ?: false }

    suspend fun setFragment(enabled: Boolean) {
        context.dataStore.edit { it[keyFragment] = enabled }
    }

    suspend fun setKillSwitch(enabled: Boolean) {
        context.dataStore.edit { it[keyKillSwitch] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.dataStore.edit { it[keyAutoReconnect] = enabled }
    }

    suspend fun setExcludedApps(packages: Set<String>) {
        context.dataStore.edit { it[keyExcludedApps] = packages.joinToString("\n") }
    }

    suspend fun setWarpRegistration(json: String) {
        context.dataStore.edit { it[keyWarpReg] = json }
    }

    suspend fun setWasConnected(value: Boolean) {
        context.dataStore.edit { it[keyWasConnected] = value }
    }

    // ---- per-server health (v1.3) ----

    private val keyServerHealth = stringPreferencesKey("server_health")

    /** Server name -> epoch ms of its last proven-good connection
     *  (connected AND a real exit IP was seen through it). */
    val serverHealth: Flow<Map<String, Long>> = context.dataStore.data.map {
        runCatching {
            val obj = JSONObject(it[keyServerHealth] ?: "{}")
            val map = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optLong(k)
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun markServerOk(name: String) {
        if (name.isBlank()) return
        context.dataStore.edit { prefs ->
            val obj = runCatching {
                JSONObject(prefs[keyServerHealth] ?: "{}")
            }.getOrDefault(JSONObject())
            obj.put(name, System.currentTimeMillis())
            prefs[keyServerHealth] = obj.toString()
        }
    }


    // ---- appearance (v1.1 design) ----

    val themeMode: Flow<String> =
        context.dataStore.data.map { it[keyThemeMode] ?: "SYSTEM" }

    val splashSeen: Flow<Boolean> =
        context.dataStore.data.map { it[keySplashSeen] ?: false }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[keyThemeMode] = mode }
    }

    suspend fun setSplashSeen(seen: Boolean) {
        context.dataStore.edit { it[keySplashSeen] = seen }
    }

    val protocolMode: Flow<String> =
        context.dataStore.data.map { it[keyProtocolMode] ?: "GENERAL" }

    suspend fun setProtocolMode(mode: String) {
        context.dataStore.edit { it[keyProtocolMode] = mode }
    }

    /** User's clean domain for MIMET (fake-SNI) mode. */
    val mimetDomain: Flow<String> =
        context.dataStore.data.map { it[keyMimetDomain] ?: "" }

    suspend fun setMimetDomain(domain: String) {
        context.dataStore.edit { it[keyMimetDomain] = domain.trim() }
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

    // ---- user-built Aether configs (v2.3) ----

    private val keyAetherConfigs = stringPreferencesKey("aether_configs_json")
    private val keyAetherSelected = stringPreferencesKey("aether_selected_id")
    private val keyAetherActive = stringPreferencesKey("aether_active_json")

    /** Aether profiles the user built or imported; stored on-device only. */
    val aetherConfigs: Flow<List<AetherConfig>> = context.dataStore.data.map { prefs ->
        runCatching {
            val arr = JSONArray(prefs[keyAetherConfigs] ?: "[]")
            List(arr.length()) { i -> AetherConfig.fromJson(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    val aetherSelectedId: Flow<String> =
        context.dataStore.data.map { it[keyAetherSelected] ?: "" }

    /** The Aether profile of the last session, for auto-reconnect. */
    val aetherActiveJson: Flow<String> =
        context.dataStore.data.map { it[keyAetherActive] ?: "" }

    suspend fun saveAetherConfigs(list: List<AetherConfig>) {
        context.dataStore.edit { prefs ->
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            prefs[keyAetherConfigs] = arr.toString()
        }
    }

    suspend fun setAetherSelected(id: String) {
        context.dataStore.edit { it[keyAetherSelected] = id }
    }

    suspend fun setAetherActive(json: String) {
        context.dataStore.edit { it[keyAetherActive] = json }
    }

    companion object {
        const val MAX_RECENTS = 6
        const val LANTERN_SUB_URL = "https://lantern.darkpx.workers.dev/config?format=links"
        const val SERVERLESS_SUB_URL =
            "https://raw.githubusercontent.com/patterniha/Serverless-for-Iran/refs/heads/main/Subscription/Serverless-for-Iran.json"
        const val MITM_SUB_URL =
            "https://raw.githubusercontent.com/patterniha/MITM-DomainFronting/refs/heads/main/Subscription/MITM-DomainFronting.json"
    }
}
