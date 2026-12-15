package tv.own.owntv.glcn.receiver

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * glcn: where recordings can go besides this device — the disk of an Enigma2 receiver (VU+, Dreambox, …) reached
 * through its OpenWebif. Off until an address is saved. The address, user and password are sealed together with an
 * Android Keystore AES-256-GCM key, as the OpenSubtitles session is, and are never logged.
 */
object ReceiverStore {
    /** Where new recordings go. */
    enum class Target { DEVICE, RECEIVER }

    data class Config(
        /** OpenWebif, as the app reaches it: `host:port` or a full `http://host:port`. */
        val address: String = "",
        /** Where a recording is played from; blank = the same address as above. */
        val playAddress: String = "",
        val user: String = "",
        val password: String = "",
    ) {
        val configured: Boolean get() = address.isNotBlank()
    }

    var config by mutableStateOf(Config())
        private set
    var target by mutableStateOf(Target.DEVICE)
        private set
    private var app: Context? = null

    /** The application context, once [init] has run. */
    fun context(): Context? = app

    fun init(context: Context) {
        app = context.applicationContext
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        config = prefs.getString(KEY_CONFIG, null)
            ?.let { runCatching { decode(decrypt(it)) }.getOrNull() } ?: Config()
        target = if (config.configured && prefs.getString(KEY_TARGET, null) == Target.RECEIVER.name) {
            Target.RECEIVER
        } else {
            Target.DEVICE
        }
    }

    fun save(value: Config) {
        config = value
        val ctx = app ?: return
        runCatching {
            ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
                if (value.configured) putString(KEY_CONFIG, encrypt(encode(value))) else remove(KEY_CONFIG)
            }
        }
        if (!value.configured) chooseTarget(Target.DEVICE)
    }

    fun chooseTarget(value: Target) {
        target = if (config.configured) value else Target.DEVICE
        app?.getSharedPreferences(FILE, Context.MODE_PRIVATE)?.edit { putString(KEY_TARGET, target.name) }
    }

    /** Recording goes to the receiver only when it is set up AND chosen. */
    val toReceiver: Boolean get() = config.configured && target == Target.RECEIVER

    private fun encode(c: Config) = JSONObject().apply {
        put("a", c.address); put("p", c.playAddress); put("u", c.user); put("w", c.password)
    }.toString()

    private fun decode(json: String): Config {
        val o = JSONObject(json)
        return Config(o.optString("a"), o.optString("p"), o.optString("u"), o.optString("w"))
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

    private const val FILE = "glcn_receiver"
    private const val KEY_CONFIG = "config"
    private const val KEY_TARGET = "target"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val ALIAS = "glcn_receiver_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
}
