package tv.own.owntv.glcn.ratings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * glcn: the person's own MDBList API key (free at mdblist.com). Off while it is empty. Sealed with an Android Keystore
 * AES-256-GCM key and never logged; the ratings it unlocks (IMDb, Rotten Tomatoes, Metacritic, Letterboxd) are asked for
 * one title at a time, from the screen that shows them.
 */
object MdbListStore {
    var key by mutableStateOf("")
        private set
    private var app: Context? = null

    fun init(context: Context) {
        app = context.applicationContext
        key = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
            ?.let { runCatching { decrypt(it) }.getOrNull() }.orEmpty()
        icons = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(ICONS, false)
    }

    val on: Boolean get() = key.isNotBlank()

    /** Scores drawn with each service's mark (IMDb yellow tag, tomato, Metacritic square, Letterboxd dots) instead of its name. */
    var icons by mutableStateOf(false)
        private set

    fun saveIcons(value: Boolean) {
        icons = value
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit { putBoolean(ICONS, value) }
    }

    fun save(value: String) {
        key = value.trim()
        val ctx = app ?: return
        runCatching {
            ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
                if (key.isBlank()) remove(KEY) else putString(KEY, encrypt(key))
            }
        }
        MdbListClient.forget()
    }

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)
    }

    private fun decrypt(sealed: String): String {
        val sep = sealed.indexOf(':')
        require(sep > 0)
        val iv = Base64.decode(sealed.substring(0, sep), Base64.NO_WRAP)
        val ct = Base64.decode(sealed.substring(sep + 1), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ct), Charsets.UTF_8)
    }

    private const val FILE = "glcn_mdblist"
    private const val KEY = "key"
    private const val ICONS = "icons"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "glcn_mdblist_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
}
