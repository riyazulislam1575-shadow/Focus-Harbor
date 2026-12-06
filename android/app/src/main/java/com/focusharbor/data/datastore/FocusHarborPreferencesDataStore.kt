package com.focusharbor.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.focusharbor.data.db.entity.AppPreferencesEntity
import com.focusharbor.data.repository.PrototypeDefaults
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.focusHarborDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_harbor_prefs",
)

data class StartupPreferences(
    val theme: String = PrototypeDefaults.THEME,
    val language: String = PrototypeDefaults.LANGUAGE,
    val splashAnimationEnabled: Boolean = PrototypeDefaults.SPLASH_ANIMATION_ENABLED,
    val firstBootDone: Boolean = PrototypeDefaults.FIRST_BOOT_DONE,
    val pinKeyAlias: String = PrototypeDefaults.PIN_KEYSTORE_ALIAS,
)

interface StartupPreferencesStore {
    val startupPreferencesFlow: Flow<StartupPreferences>
    suspend fun syncFromEntity(entity: AppPreferencesEntity)
    suspend fun setTheme(theme: String)
    suspend fun setLanguage(language: String)
    suspend fun setSplashAnimationEnabled(enabled: Boolean)
    suspend fun markFirstBootDone()
}

/**
 * Preferences DataStore backing fast startup settings (theme, language, splash animation,
 * and Android Keystore PIN key-alias reference) per 04_TRD.md §3.
 * Authoritative full preference persistence lives in Room `AppPreferencesEntity` (row id = 1).
 */
class FocusHarborPreferencesDataStore(
    private val context: Context,
) : StartupPreferencesStore {
    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")
        val SPLASH_ANIMATION_ENABLED = booleanPreferencesKey("splash_animation_enabled")
        val FIRST_BOOT_DONE = booleanPreferencesKey("first_boot_done")
        val PIN_KEY_ALIAS = stringPreferencesKey("pin_key_alias")
    }

    override val startupPreferencesFlow: Flow<StartupPreferences> =
        context.focusHarborDataStore.data.map { prefs ->
            StartupPreferences(
                theme = prefs[Keys.THEME] ?: PrototypeDefaults.THEME,
                language = prefs[Keys.LANGUAGE] ?: PrototypeDefaults.LANGUAGE,
                splashAnimationEnabled = prefs[Keys.SPLASH_ANIMATION_ENABLED]
                    ?: PrototypeDefaults.SPLASH_ANIMATION_ENABLED,
                firstBootDone = prefs[Keys.FIRST_BOOT_DONE] ?: PrototypeDefaults.FIRST_BOOT_DONE,
                pinKeyAlias = prefs[Keys.PIN_KEY_ALIAS] ?: PrototypeDefaults.PIN_KEYSTORE_ALIAS,
            )
        }

    override suspend fun syncFromEntity(entity: AppPreferencesEntity) {
        context.focusHarborDataStore.edit { prefs ->
            prefs[Keys.THEME] = entity.theme
            prefs[Keys.LANGUAGE] = entity.language
            prefs[Keys.SPLASH_ANIMATION_ENABLED] = entity.splashAnimationEnabled
            prefs[Keys.FIRST_BOOT_DONE] = entity.firstBootDone
            if (Keys.PIN_KEY_ALIAS !in prefs) {
                prefs[Keys.PIN_KEY_ALIAS] = PrototypeDefaults.PIN_KEYSTORE_ALIAS
            }
        }
    }

    override suspend fun setTheme(theme: String) {
        context.focusHarborDataStore.edit { it[Keys.THEME] = theme }
    }

    override suspend fun setLanguage(language: String) {
        context.focusHarborDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    override suspend fun setSplashAnimationEnabled(enabled: Boolean) {
        context.focusHarborDataStore.edit { it[Keys.SPLASH_ANIMATION_ENABLED] = enabled }
    }

    override suspend fun markFirstBootDone() {
        context.focusHarborDataStore.edit { it[Keys.FIRST_BOOT_DONE] = true }
    }
}
