package com.leinegod.kjstore.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StoreSettings(
    val catalogUrl: String = DEFAULT_CATALOG_URL,
    val mirrorEnabled: Boolean = true,
    val mirrorPrefix: String = DEFAULT_MIRROR_PREFIX,
    val dismissedStoreVersionCode: Long = 0L
) {
    companion object {
        const val DEFAULT_CATALOG_URL = "https://leinegod.github.io/store/apps.json"
        const val DEFAULT_MIRROR_PREFIX = "https://ghfast.top/"
        const val STORE_SHARE_URL = "https://leinegod.github.io/store/"
    }
}

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<StoreSettings> = _settings.asStateFlow()

    private fun loadSettings(): StoreSettings {
        return StoreSettings(
            catalogUrl = prefs.getString(KEY_CATALOG_URL, StoreSettings.DEFAULT_CATALOG_URL)
                ?.takeIf { it.isNotBlank() }
                ?: StoreSettings.DEFAULT_CATALOG_URL,
            mirrorEnabled = prefs.getBoolean(KEY_MIRROR_ENABLED, true),
            mirrorPrefix = prefs.getString(KEY_MIRROR_PREFIX, StoreSettings.DEFAULT_MIRROR_PREFIX)
                ?.takeIf { it.isNotBlank() }
                ?: StoreSettings.DEFAULT_MIRROR_PREFIX,
            dismissedStoreVersionCode = prefs.getLong(KEY_DISMISSED_STORE_VERSION, 0L)
        )
    }

    fun updateCatalogUrl(url: String) {
        val clean = url.trim().ifBlank { StoreSettings.DEFAULT_CATALOG_URL }
        prefs.edit().putString(KEY_CATALOG_URL, clean).apply()
        _settings.value = _settings.value.copy(catalogUrl = clean)
    }

    fun updateMirrorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MIRROR_ENABLED, enabled).apply()
        _settings.value = _settings.value.copy(mirrorEnabled = enabled)
    }

    fun updateMirrorPrefix(prefix: String) {
        val clean = MirrorUrlResolver.normalizePrefix(prefix)
            .ifBlank { StoreSettings.DEFAULT_MIRROR_PREFIX }
        prefs.edit().putString(KEY_MIRROR_PREFIX, clean).apply()
        _settings.value = _settings.value.copy(mirrorPrefix = clean)
    }

    fun dismissStoreUpdate(versionCode: Long) {
        prefs.edit().putLong(KEY_DISMISSED_STORE_VERSION, versionCode).apply()
        _settings.value = _settings.value.copy(dismissedStoreVersionCode = versionCode)
    }

    fun resetDefaults() {
        val currentDismissed = _settings.value.dismissedStoreVersionCode
        prefs.edit()
            .putString(KEY_CATALOG_URL, StoreSettings.DEFAULT_CATALOG_URL)
            .putBoolean(KEY_MIRROR_ENABLED, true)
            .putString(KEY_MIRROR_PREFIX, StoreSettings.DEFAULT_MIRROR_PREFIX)
            .apply()
        _settings.value = StoreSettings(dismissedStoreVersionCode = currentDismissed)
    }

    companion object {
        private const val PREFS_NAME = "kj_store_settings"
        private const val KEY_CATALOG_URL = "catalog_url"
        private const val KEY_MIRROR_ENABLED = "mirror_enabled"
        private const val KEY_MIRROR_PREFIX = "mirror_prefix"
        private const val KEY_DISMISSED_STORE_VERSION = "dismissed_store_version_code"
    }
}
