package com.catatin.app.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore by preferencesDataStore(name = "settings")

data class Settings(
    val onboarded: Boolean = false,
    val businessName: String = "",
    val currencySymbol: String = "Rp",
    /** Kode negara untuk nomor WhatsApp, tanpa tanda +. */
    val countryCode: String = "62",
    val pinHash: String? = null,
    val remindersEnabled: Boolean = true,
    val biometricEnabled: Boolean = false,
)

class Prefs(private val context: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val business = stringPreferencesKey("business")
        val currency = stringPreferencesKey("currency")
        val country = stringPreferencesKey("country")
        val pin = stringPreferencesKey("pin")
        val reminders = booleanPreferencesKey("reminders")
        val biometric = booleanPreferencesKey("biometric")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p: Preferences ->
        Settings(
            onboarded = p[K.onboarded] ?: false,
            businessName = p[K.business] ?: "",
            currencySymbol = p[K.currency] ?: "Rp",
            countryCode = p[K.country] ?: "62",
            pinHash = p[K.pin],
            remindersEnabled = p[K.reminders] ?: true,
            biometricEnabled = p[K.biometric] ?: false,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun completeOnboarding(business: String, currency: String, country: String) {
        context.dataStore.edit {
            it[K.business] = business.trim()
            it[K.currency] = currency
            it[K.country] = country
            it[K.onboarded] = true
        }
    }

    suspend fun setBusiness(name: String) = context.dataStore.edit { it[K.business] = name.trim() }
    suspend fun setCurrency(symbol: String, country: String) = context.dataStore.edit {
        it[K.currency] = symbol
        it[K.country] = country
    }
    suspend fun setReminders(on: Boolean) = context.dataStore.edit { it[K.reminders] = on }
    suspend fun setBiometric(on: Boolean) = context.dataStore.edit { it[K.biometric] = on }

    suspend fun setPin(pin: String?) = context.dataStore.edit {
        if (pin == null) {
            it.remove(K.pin)
        } else {
            it[K.pin] = hashPin(pin)
        }
    }

    companion object {
        /** Format "salt:hash" dengan SHA-256, berulang agar tidak mudah ditebak. */
        fun hashPin(pin: String, salt: String = newSalt()): String {
            var bytes = (salt + pin).toByteArray()
            val md = MessageDigest.getInstance("SHA-256")
            repeat(10_000) { bytes = md.digest(bytes) }
            return salt + ":" + bytes.joinToString("") { "%02x".format(it) }
        }

        fun verifyPin(pin: String, stored: String): Boolean {
            val salt = stored.substringBefore(':')
            return MessageDigest.isEqual(hashPin(pin, salt).toByteArray(), stored.toByteArray())
        }

        private fun newSalt(): String {
            val b = ByteArray(16).also { SecureRandom().nextBytes(it) }
            return b.joinToString("") { "%02x".format(it) }
        }
    }
}
