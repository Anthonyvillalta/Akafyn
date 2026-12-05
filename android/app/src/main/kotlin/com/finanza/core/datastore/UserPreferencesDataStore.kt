package com.finanza.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "finanza_user_prefs")

enum class AppThemeMode {
    DARK,
    LIGHT
}

data class UserAppPreferences(
    val onboardingCompleted: Boolean = false,
    val dashboardTourCompleted: Boolean = false,
    val setupChecklistDismissed: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val defaultCurrency: String = "PEN",
    val lastPushedNotificationId: Long = 0L,
    val pushPermissionPrompted: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val privacyScreenEnabled: Boolean = false
)

/**
 * Almacena preferencias no sensibles de UI y experiencia (onboarding, tour guiado, moneda base, biometría y privacidad).
 */
@Singleton
class UserPreferencesDataStore @Inject constructor(
    private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DASHBOARD_TOUR_COMPLETED = booleanPreferencesKey("dashboard_tour_completed_v1")
        val SETUP_CHECKLIST_DISMISSED = booleanPreferencesKey("setup_checklist_dismissed_v1")
        val THEME_MODE = stringPreferencesKey("theme_mode_v2")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val LAST_PUSHED_NOTIFICATION_ID = longPreferencesKey("last_pushed_notification_id_v1")
        val PUSH_PERMISSION_PROMPTED = booleanPreferencesKey("push_permission_prompted_v1")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled_v1")
        val PRIVACY_SCREEN_ENABLED = booleanPreferencesKey("privacy_screen_enabled_v1")
    }

    val preferences: Flow<UserAppPreferences> = context.userPrefsDataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: AppThemeMode.LIGHT.name
        val theme = runCatching { AppThemeMode.valueOf(themeStr) }.getOrDefault(AppThemeMode.LIGHT)
        UserAppPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            dashboardTourCompleted = prefs[Keys.DASHBOARD_TOUR_COMPLETED] ?: false,
            setupChecklistDismissed = prefs[Keys.SETUP_CHECKLIST_DISMISSED] ?: false,
            themeMode = theme,
            defaultCurrency = prefs[Keys.DEFAULT_CURRENCY] ?: "PEN",
            lastPushedNotificationId = prefs[Keys.LAST_PUSHED_NOTIFICATION_ID] ?: 0L,
            pushPermissionPrompted = prefs[Keys.PUSH_PERMISSION_PROMPTED] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            privacyScreenEnabled = prefs[Keys.PRIVACY_SCREEN_ENABLED] ?: false
        )
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    suspend fun setPrivacyScreenEnabled(enabled: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.PRIVACY_SCREEN_ENABLED] = enabled }
    }

    suspend fun getLastPushedNotificationId(): Long =
        context.userPrefsDataStore.data.first()[Keys.LAST_PUSHED_NOTIFICATION_ID] ?: 0L

    suspend fun setLastPushedNotificationId(id: Long) {
        context.userPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.LAST_PUSHED_NOTIFICATION_ID] ?: 0L
            if (id > current) {
                prefs[Keys.LAST_PUSHED_NOTIFICATION_ID] = id
            }
        }
    }

    suspend fun setPushPermissionPrompted(prompted: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.PUSH_PERMISSION_PROMPTED] = prompted }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDashboardTourCompleted(completed: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.DASHBOARD_TOUR_COMPLETED] = completed }
    }

    suspend fun setSetupChecklistDismissed(dismissed: Boolean) {
        context.userPrefsDataStore.edit { it[Keys.SETUP_CHECKLIST_DISMISSED] = dismissed }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.userPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultCurrency(currency: String) {
        context.userPrefsDataStore.edit { it[Keys.DEFAULT_CURRENCY] = currency.uppercase() }
    }
}
