package io.github.rafaelnaip.easyboardgame.key

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/** Real AES-GCM with an in-memory key: the Android Keystore itself does not exist on the JVM. */
private class MemoryCipher : SecretCipher {
    private val key = KeyGenerator.getInstance("AES").apply { init(128) }.generateKey()
    override fun encrypt(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
        return c.iv + c.doFinal(plain)
    }
    override fun decrypt(sealed: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, sealed, 0, 12))
        return c.doFinal(sealed, 12, sealed.size - 12)
    }
}

@RunWith(RobolectricTestRunner::class)
class ApiKeyStoreTest {
    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("teste", Context.MODE_PRIVATE)
    private val key = "sk-ant-api03-abcDEF123_-"

    @Test
    fun `sem chave salva devolve null`() {
        assertNull(ApiKeyStore(prefs, MemoryCipher()).load())
    }

    @Test
    fun `salva e lê a mesma chave`() {
        val store = ApiKeyStore(prefs, MemoryCipher())
        store.save(key)
        assertEquals(key, store.load())
    }

    @Test
    fun `a chave nunca fica em texto puro no armazenamento`() {
        ApiKeyStore(prefs, MemoryCipher()).save(key)
        val stored = prefs.all.values.joinToString()
        assertFalse("texto guardado: $stored", stored.contains("abcDEF123"))
        assertEquals(1, prefs.all.size)
    }

    @Test
    fun `esquecer apaga a chave`() {
        val store = ApiKeyStore(prefs, MemoryCipher())
        store.save(key)
        store.clear()
        assertNull(store.load())
        assertEquals(0, prefs.all.size)
    }

    @Test
    fun `dado que não decifra vira null e é apagado`() {
        ApiKeyStore(prefs, MemoryCipher()).save(key)
        // Another cipher = the Keystore key was lost (app data restored, phone reset…).
        val other = ApiKeyStore(prefs, MemoryCipher())
        assertNull(other.load())
        assertEquals(0, prefs.all.size)
    }

    @Test
    fun `formato da chave segue a regra do servidor`() {
        assertEquals(key, normalizeApiKey("  $key\n"))
        assertEquals("a", normalizeApiKey("a"))
        assertEquals("x".repeat(256), normalizeApiKey("x".repeat(256)))
        assertNull(normalizeApiKey(""))
        assertNull(normalizeApiKey("   "))
        assertNull(normalizeApiKey("sk ant"))
        assertNull(normalizeApiKey("sk-ant\nxyz"))
        assertNull(normalizeApiKey("chave-ç"))
        assertNull(normalizeApiKey("x".repeat(257)))
    }
}
