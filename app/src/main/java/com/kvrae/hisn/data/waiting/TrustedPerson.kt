package com.kvrae.hisn.data.waiting

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import com.kvrae.hisn.domain.waiting.PinRules
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

enum class PinResult { RIGHT, WRONG, TOO_MANY_TRIES }

/**
 * The PIN of someone who may end a wait early. Only a slow, salted hash is kept, and the file is
 * left out of Android's backup, because people like to use the same PIN twice.
 */
class TrustedPerson private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("trusted_person", Context.MODE_PRIVATE)
    private val _exists = MutableStateFlow(prefs.contains("hash"))
    val exists: StateFlow<Boolean> = _exists.asStateFlow()

    suspend fun setPin(pin: String) {
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = hash(pin, salt)
        prefs.edit {
            clear()
            putString("salt", salt.encoded())
            putString("hash", hash.encoded())
        }
        _exists.value = true
    }

    suspend fun check(pin: String): PinResult {
        val salt = prefs.getString("salt", null) ?: return PinResult.WRONG
        val hash = prefs.getString("hash", null) ?: return PinResult.WRONG
        val wrong = prefs.getInt("wrongTries", 0)
        val now = System.currentTimeMillis()
        if (!PinRules.canTry(wrong, prefs.getLong("lastWrongAt", 0), now)) return PinResult.TOO_MANY_TRIES
        // Counted before the check, so that closing the app in between gives no free try.
        prefs.edit(commit = true) {
            putInt("wrongTries", wrong + 1)
            putLong("lastWrongAt", now)
        }
        if (!MessageDigest.isEqual(hash.decoded(), hash(pin, salt.decoded()))) return PinResult.WRONG
        prefs.edit { remove("wrongTries").remove("lastWrongAt") }
        return PinResult.RIGHT
    }

    fun forget() {
        prefs.edit { clear() }
        _exists.value = false
    }

    private suspend fun hash(pin: String, salt: ByteArray): ByteArray = withContext(Dispatchers.Default) {
        // The SHA-256 variant only exists from Android 8 on.
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ROUNDS, 160)).encoded
    }

    private fun ByteArray.encoded() = Base64.encodeToString(this, Base64.NO_WRAP)
    private fun String.decoded() = Base64.decode(this, Base64.NO_WRAP)

    companion object {
        private const val ROUNDS = 120_000
        @Volatile private var instance: TrustedPerson? = null

        fun get(context: Context): TrustedPerson = instance ?: synchronized(this) {
            instance ?: TrustedPerson(context.applicationContext).also { instance = it }
        }
    }
}
