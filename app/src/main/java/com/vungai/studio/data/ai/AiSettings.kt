package com.vungai.studio.data.ai

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Mã hóa chuỗi bí mật (API Key) bằng khóa AES nằm trong Android Keystore của thiết bị. */
class SecretStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("vung_secrets", Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    fun put(name: String, value: String) {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ct = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)
        prefs.edit().putString(name, packed).apply()
    }

    fun get(name: String): String? {
        val packed = prefs.getString(name, null) ?: return null
        return runCatching {
            val (iv, ct) = packed.split(":")
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(ct, Base64.NO_WRAP)), Charsets.UTF_8)
        }.getOrNull()
    }

    fun remove(name: String) {
        prefs.edit().remove(name).apply()
    }

    private companion object {
        const val ALIAS = "vung_ai_studio_secrets"
        const val TRANSFORM = "AES/GCM/NoPadding"
    }
}

/** Cấu hình AI của người dùng: khóa (mã hóa), tên mô hình, nhà cung cấp đang dùng, giọng đọc. */
class AiSettings private constructor(context: Context) {
    private val secrets = SecretStore(context)
    private val prefs = context.getSharedPreferences("vung_ai_settings_plain", Context.MODE_PRIVATE)

    private val _version = MutableStateFlow(0)

    /** Tăng mỗi khi cấu hình đổi, để các màn hình cập nhật theo. */
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun changed() {
        _version.value += 1
    }

    fun apiKey(p: ProviderId): String? = secrets.get("key_${p.name}")?.takeIf { it.isNotBlank() }

    fun setApiKey(p: ProviderId, key: String) {
        secrets.put("key_${p.name}", key.trim())
        changed()
    }

    fun removeApiKey(p: ProviderId) {
        secrets.remove("key_${p.name}")
        changed()
    }

    fun maskedKey(p: ProviderId): String? = apiKey(p)?.let { "••••••••" + it.takeLast(4) }

    fun model(slot: ModelSlot): String =
        prefs.getString("model_${slot.name}", null)?.takeIf { it.isNotBlank() } ?: slot.default

    fun setModel(slot: ModelSlot, value: String) {
        prefs.edit().putString("model_${slot.name}", value.trim()).apply()
        changed()
    }

    var scriptProvider: ProviderId
        get() = prefs.getString("script_provider", null)?.let { n -> ProviderId.entries.firstOrNull { it.name == n } }
            ?: ProviderId.GEMINI
        set(v) {
            prefs.edit().putString("script_provider", v.name).apply()
            changed()
        }

    var ttsProvider: ProviderId
        get() = prefs.getString("tts_provider", null)?.let { n -> ProviderId.entries.firstOrNull { it.name == n } }
            ?: ProviderId.ELEVENLABS
        set(v) {
            prefs.edit().putString("tts_provider", v.name).apply()
            changed()
        }

    fun voiceId(p: ProviderId): String? = prefs.getString("voice_id_${p.name}", null)
    fun voiceName(p: ProviderId): String? = prefs.getString("voice_name_${p.name}", null)

    fun setVoice(p: ProviderId, voice: Voice) {
        prefs.edit().putString("voice_id_${p.name}", voice.id).putString("voice_name_${p.name}", voice.name).apply()
        changed()
    }

    fun textModelFor(p: ProviderId): String = model(if (p == ProviderId.OPENAI) ModelSlot.OPENAI_TEXT else ModelSlot.GEMINI_TEXT)
    fun ttsModelFor(p: ProviderId): String = model(if (p == ProviderId.OPENAI) ModelSlot.OPENAI_TTS else ModelSlot.ELEVEN_TTS)

    companion object {
        @Volatile private var instance: AiSettings? = null
        fun get(context: Context): AiSettings = instance ?: synchronized(this) {
            instance ?: AiSettings(context.applicationContext).also { instance = it }
        }
    }
}
