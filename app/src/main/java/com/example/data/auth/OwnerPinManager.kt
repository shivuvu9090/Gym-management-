package com.example.data.auth

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.pinDataStore: DataStore<Preferences> by preferencesDataStore(name = "owner_pin_store")

class OwnerPinManager(private val context: Context) {

    private val keySalt = stringPreferencesKey("pin_salt")
    private val keyHash = stringPreferencesKey("pin_hash")

    val hasPinConfigured: Flow<Boolean> = context.pinDataStore.data.map { prefs ->
        !prefs[keyHash].isNullOrBlank() && !prefs[keySalt].isNullOrBlank()
    }

    suspend fun setPin(rawPin: String): Result<Unit> {
        val clean = rawPin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN must be exactly 4 digits."))
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2Hash(clean, salt)
        context.pinDataStore.edit { prefs ->
            prefs[keySalt] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[keyHash] = Base64.encodeToString(hash, Base64.NO_WRAP)
        }
        return Result.success(Unit)
    }

    suspend fun verifyPin(rawPin: String): Boolean {
        val clean = rawPin.trim()
        if (clean.length != 4 || !clean.all { it.isDigit() }) return false
        val prefs = context.pinDataStore.data.first()
        val saltB64 = prefs[keySalt] ?: return false
        val hashB64 = prefs[keyHash] ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(hashB64, Base64.NO_WRAP)
        val actualHash = pbkdf2Hash(clean, salt)
        return MessageDigest.isEqual(expectedHash, actualHash)
    }

    private fun pbkdf2Hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 10_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }
}
