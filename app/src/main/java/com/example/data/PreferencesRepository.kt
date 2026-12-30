package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.viewfinderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "viewfinder_prefs"
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val IS_PRO = booleanPreferencesKey("is_pro")
        val SUBSCRIPTION_TIER = stringPreferencesKey("subscription_tier")
        val DEFAULT_ASPECT = stringPreferencesKey("default_aspect")
        val DEFAULT_GRID = stringPreferencesKey("default_grid")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SAVE_ORIGINAL = booleanPreferencesKey("save_original")
        val PROMO_FAILED_ATTEMPTS = intPreferencesKey("promo_failed_attempts")
        val PROMO_COOLDOWN_UNTIL_MS = longPreferencesKey("promo_cooldown_until_ms")
    }

    val preferences: Flow<AppPreferences> = context.viewfinderDataStore.data.map { prefs ->
        AppPreferences(
            isPro = prefs[Keys.IS_PRO] ?: false,
            subscriptionTier = SubscriptionTier.fromName(prefs[Keys.SUBSCRIPTION_TIER] ?: "NONE"),
            defaultAspect = AspectPreset.fromLabel(prefs[Keys.DEFAULT_ASPECT] ?: "4:5"),
            defaultGrid = GridStyle.fromName(prefs[Keys.DEFAULT_GRID] ?: "THIRDS"),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            saveOriginalCopy = prefs[Keys.SAVE_ORIGINAL] ?: true,
            promoFailedAttempts = prefs[Keys.PROMO_FAILED_ATTEMPTS] ?: 0,
            promoCooldownUntilMs = prefs[Keys.PROMO_COOLDOWN_UNTIL_MS] ?: 0L
        )
    }

    suspend fun activatePro(tier: SubscriptionTier) {
        context.viewfinderDataStore.edit { prefs ->
            prefs[Keys.IS_PRO] = tier != SubscriptionTier.NONE
            prefs[Keys.SUBSCRIPTION_TIER] = tier.name
            if (tier != SubscriptionTier.NONE) {
                prefs[Keys.PROMO_FAILED_ATTEMPTS] = 0
                prefs[Keys.PROMO_COOLDOWN_UNTIL_MS] = 0L
            }
        }
    }

    suspend fun recordPromoAttemptState(failedAttempts: Int, cooldownUntilMs: Long) {
        context.viewfinderDataStore.edit { prefs ->
            prefs[Keys.PROMO_FAILED_ATTEMPTS] = failedAttempts
            prefs[Keys.PROMO_COOLDOWN_UNTIL_MS] = cooldownUntilMs
        }
    }

    suspend fun updateDefaultAspect(aspect: AspectPreset) {
        context.viewfinderDataStore.edit { it[Keys.DEFAULT_ASPECT] = aspect.label }
    }

    suspend fun updateDefaultGrid(grid: GridStyle) {
        context.viewfinderDataStore.edit { it[Keys.DEFAULT_GRID] = grid.name }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.viewfinderDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateSaveOriginal(enabled: Boolean) {
        context.viewfinderDataStore.edit { it[Keys.SAVE_ORIGINAL] = enabled }
    }
}
