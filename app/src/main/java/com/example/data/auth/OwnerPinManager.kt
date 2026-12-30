package com.example.data.auth

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.pinDataStore: DataStore<Preferences> by preferencesDataStore(name = "owner_pin_store")

class OwnerPinManager(private val context: Context) {

    private val keyOwnerSalt = stringPreferencesKey("pin_salt")
    private val keyOwnerHash = stringPreferencesKey("pin_hash")
    private val keyTrainerSalt = stringPreferencesKey("trainer_pin_salt")
    private val keyTrainerHash = stringPreferencesKey("trainer_pin_hash")

    val hasPinConfigured: Flow<Boolean> = context.pinDataStore.data.map { prefs ->
        !prefs[keyOwnerHash].isNullOrBlank() && !prefs[keyOwnerSalt].isNullOrBlank()
    }

    val hasTrainerPinConfigured: Flow<Boolean> = context.pinDataStore.data.map { prefs ->
        !prefs[keyTrainerHash].isNullOrBlank() && !prefs[keyTrainerSalt].isNullOrBlank()
    }

    suspend fun setPin(rawPin: String): Result<Unit> =
        saveRolePin(rawPin, keyOwnerSalt, keyOwnerHash)

    suspend fun verifyPin(rawPin: String): Boolean =
        verifyRolePin(rawPin, keyOwnerSalt, keyOwnerHash)

    suspend fun setTrainerPin(rawPin: String): Result<Unit> =
        saveRolePin(rawPin, keyTrainerSalt, keyTrainerHash)

    suspend fun verifyTrainerPin(rawPin: String): Boolean =
        verifyRolePin(rawPin, keyTrainerSalt, keyTrainerHash)

    suspend fun clearPin() {
        context.pinDataStore.edit { prefs ->
            prefs.remove(keyOwnerSalt)
            prefs.remove(keyOwnerHash)
        }
    }

    suspend fun clearTrainerPin() {
        context.pinDataStore.edit { prefs ->
            prefs.remove(keyTrainerSalt)
            prefs.remove(keyTrainerHash)
        }
    }

    private suspend fun saveRolePin(
        rawPin: String,
        saltKey: Preferences.Key<String>,
        hashKey: Preferences.Key<String>
    ): Result<Unit> {
        val clean = rawPin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits."))
        }
        val (saltB64, hashB64) = withContext(Dispatchers.Default) {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val hash = pbkdf2Hash(clean, salt)
            Base64.encodeToString(salt, Base64.NO_WRAP) to Base64.encodeToString(hash, Base64.NO_WRAP)
        }
        context.pinDataStore.edit { prefs ->
            prefs[saltKey] = saltB64
            prefs[hashKey] = hashB64
        }
        return Result.success(Unit)
    }

    private suspend fun verifyRolePin(
        rawPin: String,
        saltKey: Preferences.Key<String>,
        hashKey: Preferences.Key<String>
    ): Boolean {
        val clean = rawPin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) return false
        val prefs = context.pinDataStore.data.first()
        val saltB64 = prefs[saltKey] ?: return false
        val hashB64 = prefs[hashKey] ?: return false
        return withContext(Dispatchers.Default) {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
            val actualHash = pbkdf2Hash(clean, salt)
            MessageDigest.isEqual(expectedHash, actualHash)
        }
    }

    private fun pbkdf2Hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 10_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }
}
