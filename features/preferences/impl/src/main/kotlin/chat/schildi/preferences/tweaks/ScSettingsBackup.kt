package chat.schildi.preferences.tweaks

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import chat.schildi.lib.preferences.LocalScPreferencesStore
import chat.schildi.lib.preferences.ScPref
import chat.schildi.lib.preferences.ScPreferencesStore
import chat.schildi.lib.preferences.ScPrefs
import chat.schildi.lib.preferences.forEachPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.io.File

private const val FORMAT_VERSION = 1
private const val FONT_FILE = "my_font"

// App settings to back up, with their types. Sounds are left out, since their file
// permissions don't carry over, and so is the homeserver history.
private val APP_SETTINGS = mapOf(
    "developerMode" to "b",
    "elementCallBaseUrl" to "s",
    "theme" to "s",
    "messageTextSize" to "i",
    "hideInviteAvatars" to "b",
    "otherAccountsExpanded" to "b",
    "timelineMediaPreviewValue" to "s",
    "liveLocationMinimumDistanceUpdate" to "i",
    "logLevel" to "s",
    "traceLogPacks" to "s",
)

internal class SettingsBackupActions(val export: () -> Unit, val import: () -> Unit)

@Composable
internal fun rememberSettingsBackupActions(appStore: DataStore<Preferences>?): SettingsBackupActions {
    val context = LocalContext.current.applicationContext
    val scStore = LocalScPreferencesStore.current
    val scope = rememberCoroutineScope()

    fun run(success: String, failure: String, block: suspend () -> Unit) = scope.launch {
        val result = withContext(Dispatchers.IO) {
            runCatching { block() }.onFailure { Timber.e(it, failure) }
        }
        Toast.makeText(context, if (result.isSuccess) success else failure, Toast.LENGTH_LONG).show()
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && appStore != null) {
            run("Settings exported", "Couldn't export settings") { exportSettings(context, uri, scStore, appStore) }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && appStore != null) {
            run("Settings imported", "Couldn't import that file") { importSettings(context, uri, scStore, appStore) }
        }
    }
    return SettingsBackupActions(
        export = { exportLauncher.launch("elemoon-settings.json") },
        // Some file managers don't report .json files as JSON, so allow any file
        import = { importLauncher.launch(arrayOf("*/*")) },
    )
}

private suspend fun exportSettings(context: Context, uri: Uri, scStore: ScPreferencesStore, appStore: DataStore<Preferences>) {
    val root = JSONObject()
        .put("version", FORMAT_VERSION)
        .put("sc", requireNotNull(scStore.dataStore).data.first().toJson())
        .put("app", appStore.data.first().toJson { it in APP_SETTINGS })
    val font = File(context.filesDir, FONT_FILE)
    if (font.exists()) {
        root.put("font", Base64.encodeToString(font.readBytes(), Base64.NO_WRAP))
    }
    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
        it.write(root.toString(2).toByteArray())
    }
}

private suspend fun importSettings(context: Context, uri: Uri, scStore: ScPreferencesStore, appStore: DataStore<Preferences>) {
    val text = requireNotNull(context.contentResolver.openInputStream(uri)).use { it.readBytes().decodeToString() }
    val root = JSONObject(text)
    require(root.getInt("version") == FORMAT_VERSION) { "Unsupported settings file version" }

    // Read and check everything before changing any setting
    val knownPrefs = mutableMapOf<String, ScPref<*>>()
    ScPrefs.scTweaks.forEachPreference { knownPrefs[it.sKey] = it }
    val sc = root.getJSONObject("sc").toEntries().filter { (name, _, value) ->
        knownPrefs[name]?.let { it.ensureType(value) != null } ?: true
    }
    val app = root.getJSONObject("app").toEntries().filter { APP_SETTINGS[it.name] == it.type }
    val font = if (root.has("font")) Base64.decode(root.getString("font"), Base64.NO_WRAP) else null

    val scDataStore = requireNotNull(scStore.dataStore)
    val oldFontVersion = scStore.getSetting(ScPrefs.MY_FONT_FILE_VERSION)
    if (font != null) {
        File(context.filesDir, FONT_FILE).writeBytes(font)
    }
    scDataStore.edit { prefs ->
        prefs.clear()
        sc.forEach { prefs.put(it) }
        // Makes the app reload the font file
        prefs[intPreferencesKey(ScPrefs.MY_FONT_FILE_VERSION.sKey)] = oldFontVersion + 1
    }
    appStore.edit { prefs -> app.forEach { prefs.put(it) } }
    scStore.prefetch()
}

private data class Entry(val name: String, val type: String, val value: Any)

private fun Preferences.toJson(include: (String) -> Boolean = { true }): JSONObject {
    val json = JSONObject()
    asMap().forEach { (key, value) ->
        if (!include(key.name)) return@forEach
        val type = when (value) {
            is Boolean -> "b"
            is Int -> "i"
            is Long -> "l"
            is Float -> "f"
            is String -> "s"
            is Set<*> -> "ss"
            else -> return@forEach
        }
        val jsonValue = if (value is Set<*>) JSONArray(value.toList()) else value
        json.put(key.name, JSONObject().put("t", type).put("v", jsonValue))
    }
    return json
}

private fun JSONObject.toEntries(): List<Entry> = keys().asSequence().toList().map { name ->
    val item = getJSONObject(name)
    val type = item.getString("t")
    val value: Any = when (type) {
        "b" -> item.getBoolean("v")
        "i" -> item.getInt("v")
        "l" -> item.getLong("v")
        "f" -> item.getDouble("v").toFloat()
        "s" -> item.getString("v")
        "ss" -> item.getJSONArray("v").let { array -> (0 until array.length()).map { array.getString(it) }.toSet() }
        else -> error("Unknown setting type $type")
    }
    Entry(name, type, value)
}

private fun MutablePreferences.put(entry: Entry) {
    val (name, _, value) = entry
    when (value) {
        is Boolean -> this[booleanPreferencesKey(name)] = value
        is Int -> this[intPreferencesKey(name)] = value
        is Long -> this[longPreferencesKey(name)] = value
        is Float -> this[floatPreferencesKey(name)] = value
        is String -> this[stringPreferencesKey(name)] = value
        is Set<*> -> this[stringSetPreferencesKey(name)] = value.map { it as String }.toSet()
    }
}
