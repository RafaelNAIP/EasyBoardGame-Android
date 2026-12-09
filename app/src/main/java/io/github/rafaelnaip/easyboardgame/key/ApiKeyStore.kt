package io.github.rafaelnaip.easyboardgame.key

import android.content.SharedPreferences
import android.util.Base64
import java.security.GeneralSecurityException

/** Encrypts and decrypts small secrets. The real one keeps its key in the Android Keystore. */
interface SecretCipher {
    fun encrypt(plain: ByteArray): ByteArray
    /** Throws when the data was not made by this cipher (or its key is gone). */
    fun decrypt(sealed: ByteArray): ByteArray
}

// "!" (0x21) to "~" (0x7E): visible ASCII, no space.
private val KEY_FORMAT = Regex("^[!-~]{1,256}$")

/**
 * The user's LLM key (BYOK), only on this phone and only encrypted. Same rule as the server:
 * visible ASCII without spaces, 1 to 256 characters, so pasted junk never goes out.
 */
fun normalizeApiKey(input: String): String? = input.trim().takeIf { KEY_FORMAT.matches(it) }

class ApiKeyStore(private val prefs: SharedPreferences, private val cipher: SecretCipher) {
    fun load(): String? {
        val stored = prefs.getString(PREF, null) ?: return null
        return try {
            cipher.decrypt(Base64.decode(stored, Base64.NO_WRAP)).toString(Charsets.UTF_8)
        } catch (e: GeneralSecurityException) {
            clear()
            null
        } catch (e: IllegalArgumentException) {
            clear()
            null
        }
    }

    fun save(key: String) {
        val sealed = cipher.encrypt(key.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(PREF, Base64.encodeToString(sealed, Base64.NO_WRAP)).apply()
    }

    /** "Esquecer chave". */
    fun clear() {
        prefs.edit().remove(PREF).apply()
    }

    private companion object {
        const val PREF = "llm_key"
    }
}
