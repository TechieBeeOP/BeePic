package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlbumSortField
import com.example.model.DesignStyle
import com.example.model.MediaSortField
import com.example.model.SortDirection
import com.example.model.ThemeAccent
import com.example.model.ThemeMode
import com.example.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.beePicDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "beepic_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val DESIGN_STYLE = stringPreferencesKey("design_style")
        val THEME_ACCENT = intPreferencesKey("theme_accent")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ALBUM_SORT_FIELD = stringPreferencesKey("album_sort_field")
        val ALBUM_SORT_DIR = stringPreferencesKey("album_sort_dir")
        val MEDIA_SORT_FIELD = stringPreferencesKey("media_sort_field")
        val MEDIA_SORT_DIR = stringPreferencesKey("media_sort_dir")
        val ALBUM_COLUMNS = intPreferencesKey("album_columns")
        val MEDIA_COLUMNS = intPreferencesKey("media_columns")
        val SLIDESHOW_INTERVAL = intPreferencesKey("slideshow_interval")
        val VAULT_ENABLED = booleanPreferencesKey("vault_enabled")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val EXTERNAL_FILE_EXPLORER = booleanPreferencesKey("external_file_explorer")
        val INCLUDED_PATHS = stringSetPreferencesKey("included_paths")
        val EXCLUDED_PATHS = stringSetPreferencesKey("excluded_paths")
        val INCLUDE_VIDEOS = booleanPreferencesKey("include_videos")
        val HIDDEN_VIDEO_FOLDERS = stringSetPreferencesKey("hidden_video_folders")
        val NUMERICAL_SORTING = booleanPreferencesKey("numerical_sorting")
        val HORIZONTAL_NAV = booleanPreferencesKey("horizontal_navigation")
        val KNOWN_HIDDEN_PATHS = stringSetPreferencesKey("known_hidden_paths")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DARK_EMERALD_NAV = booleanPreferencesKey("dark_emerald_nav")
    }

    val settingsFlow: Flow<UserSettings> = context.beePicDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences())
            else throw e
        }
        .map { prefs ->
            UserSettings(
                designStyle = DesignStyle.fromId(prefs[Keys.DESIGN_STYLE]),
                accent = ThemeAccent.fromId(prefs[Keys.THEME_ACCENT] ?: 0),
                themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
                albumSortField = AlbumSortField.fromId(prefs[Keys.ALBUM_SORT_FIELD]),
                albumSortDirection = SortDirection.fromId(prefs[Keys.ALBUM_SORT_DIR]),
                mediaSortField = MediaSortField.fromId(prefs[Keys.MEDIA_SORT_FIELD]),
                mediaSortDirection = SortDirection.fromId(
                    prefs[Keys.MEDIA_SORT_DIR] ?: SortDirection.DESC.id
                ),
                albumColumns = (prefs[Keys.ALBUM_COLUMNS] ?: 2).coerceIn(2, 4),
                mediaColumns = (prefs[Keys.MEDIA_COLUMNS] ?: 3).coerceIn(2, 6),
                slideshowIntervalSeconds = (prefs[Keys.SLIDESHOW_INTERVAL] ?: 4).coerceIn(2, 15),
                vaultEnabled = prefs[Keys.VAULT_ENABLED] ?: false,
                vaultPinHash = prefs[Keys.VAULT_PIN_HASH],
                vaultPinSalt = prefs[Keys.VAULT_PIN_SALT],
                biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
                externalFileExplorer = prefs[Keys.EXTERNAL_FILE_EXPLORER] ?: false,
                includedPaths = prefs[Keys.INCLUDED_PATHS] ?: emptySet(),
                excludedPaths = prefs[Keys.EXCLUDED_PATHS] ?: emptySet(),
                includeVideos = prefs[Keys.INCLUDE_VIDEOS] ?: true,
                hiddenVideoFolders = prefs[Keys.HIDDEN_VIDEO_FOLDERS] ?: emptySet(),
                numericalSorting = prefs[Keys.NUMERICAL_SORTING] ?: true,
                horizontalNavigation = prefs[Keys.HORIZONTAL_NAV] ?: false,
                knownHiddenPaths = prefs[Keys.KNOWN_HIDDEN_PATHS] ?: emptySet(),
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                darkEmeraldNav = prefs[Keys.DARK_EMERALD_NAV] ?: false
            )
        }

    suspend fun setDesignStyle(style: DesignStyle) {
        context.beePicDataStore.edit { it[Keys.DESIGN_STYLE] = style.id }
    }

    suspend fun setThemeAccent(accent: ThemeAccent) {
        context.beePicDataStore.edit { it[Keys.THEME_ACCENT] = accent.id }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.beePicDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setAlbumSort(field: AlbumSortField, direction: SortDirection) {
        context.beePicDataStore.edit {
            it[Keys.ALBUM_SORT_FIELD] = field.id
            it[Keys.ALBUM_SORT_DIR] = direction.id
        }
    }

    suspend fun setMediaSort(field: MediaSortField, direction: SortDirection) {
        context.beePicDataStore.edit {
            it[Keys.MEDIA_SORT_FIELD] = field.id
            it[Keys.MEDIA_SORT_DIR] = direction.id
        }
    }

    suspend fun setAlbumColumns(columns: Int) {
        context.beePicDataStore.edit { it[Keys.ALBUM_COLUMNS] = columns.coerceIn(2, 4) }
    }

    suspend fun setMediaColumns(columns: Int) {
        context.beePicDataStore.edit { it[Keys.MEDIA_COLUMNS] = columns.coerceIn(2, 6) }
    }

    suspend fun setSlideshowInterval(seconds: Int) {
        context.beePicDataStore.edit { it[Keys.SLIDESHOW_INTERVAL] = seconds.coerceIn(2, 15) }
    }

    suspend fun setExternalFileExplorer(enabled: Boolean) {
        context.beePicDataStore.edit { it[Keys.EXTERNAL_FILE_EXPLORER] = enabled }
    }

    suspend fun setIncludeVideos(include: Boolean) {
        context.beePicDataStore.edit { it[Keys.INCLUDE_VIDEOS] = include }
    }

    suspend fun toggleHiddenVideoFolder(path: String) {
        context.beePicDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_VIDEO_FOLDERS] ?: emptySet()
            prefs[Keys.HIDDEN_VIDEO_FOLDERS] = if (current.contains(path)) current - path else current + path
        }
    }

    suspend fun setNumericalSorting(enabled: Boolean) {
        context.beePicDataStore.edit { it[Keys.NUMERICAL_SORTING] = enabled }
    }

    suspend fun setHorizontalNavigation(enabled: Boolean) {
        context.beePicDataStore.edit { it[Keys.HORIZONTAL_NAV] = enabled }
    }

    suspend fun addIncludedPath(path: String) {
        context.beePicDataStore.edit { prefs ->
            val current = prefs[Keys.INCLUDED_PATHS] ?: emptySet()
            prefs[Keys.INCLUDED_PATHS] = current + path
            val excluded = prefs[Keys.EXCLUDED_PATHS] ?: emptySet()
            if (excluded.contains(path)) prefs[Keys.EXCLUDED_PATHS] = excluded - path
        }
    }

    suspend fun removeIncludedPath(path: String) {
        context.beePicDataStore.edit { prefs ->
            val current = prefs[Keys.INCLUDED_PATHS] ?: emptySet()
            prefs[Keys.INCLUDED_PATHS] = current - path
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.beePicDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDarkEmeraldNav(enabled: Boolean) {
        context.beePicDataStore.edit { it[Keys.DARK_EMERALD_NAV] = enabled }
    }

    suspend fun addExcludedPath(path: String) {
        context.beePicDataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_PATHS] ?: emptySet()
            prefs[Keys.EXCLUDED_PATHS] = current + path
        }
    }

    suspend fun removeExcludedPath(path: String) {
        context.beePicDataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_PATHS] ?: emptySet()
            prefs[Keys.EXCLUDED_PATHS] = current - path
        }
    }

    suspend fun addKnownHiddenPath(path: String) {
        context.beePicDataStore.edit { prefs ->
            val current = prefs[Keys.KNOWN_HIDDEN_PATHS] ?: emptySet()
            prefs[Keys.KNOWN_HIDDEN_PATHS] = current + path
        }
    }

    suspend fun removeKnownHiddenPath(path: String) {
        context.beePicDataStore.edit { prefs ->
            val current = prefs[Keys.KNOWN_HIDDEN_PATHS] ?: emptySet()
            prefs[Keys.KNOWN_HIDDEN_PATHS] = current - path
        }
    }

    suspend fun enableVaultWithPin(pin: String, enableBiometric: Boolean) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltStr = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashStr = hashPin(pin, saltStr)
        context.beePicDataStore.edit { prefs ->
            prefs[Keys.VAULT_ENABLED] = true
            prefs[Keys.VAULT_PIN_SALT] = saltStr
            prefs[Keys.VAULT_PIN_HASH] = hashStr
            prefs[Keys.BIOMETRIC_ENABLED] = enableBiometric
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.beePicDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun disableVault() {
        context.beePicDataStore.edit { prefs ->
            prefs[Keys.VAULT_ENABLED] = false
            prefs[Keys.BIOMETRIC_ENABLED] = false
            prefs.remove(Keys.VAULT_PIN_HASH)
            prefs.remove(Keys.VAULT_PIN_SALT)
        }
    }

    fun verifyPin(pin: String, settings: UserSettings): Boolean {
        val storedHash = settings.vaultPinHash ?: return false
        val storedSalt = settings.vaultPinSalt ?: return false
        return MessageDigest.isEqual(
            hashPin(pin, storedSalt).toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun hashPin(pin: String, saltBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(Base64.decode(saltBase64, Base64.NO_WRAP))
        val hashed = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }
}
