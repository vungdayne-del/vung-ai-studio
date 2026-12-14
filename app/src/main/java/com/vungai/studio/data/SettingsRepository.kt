package com.vungai.studio.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vungai.studio.model.AspectOption
import com.vungai.studio.model.DurationOption
import com.vungai.studio.model.FontOption
import com.vungai.studio.model.LanguageOption
import com.vungai.studio.model.MusicOption
import com.vungai.studio.model.QualityOption
import com.vungai.studio.model.SfxOption
import com.vungai.studio.model.SubtitleMode
import com.vungai.studio.model.TemplateOption
import com.vungai.studio.model.VideoConfig
import com.vungai.studio.model.VoiceStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "vung_ai_settings")

private inline fun <reified T : Enum<T>> Preferences.readEnum(key: Preferences.Key<String>, default: T): T =
    this[key]?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

/** Lưu cấu hình video bằng DataStore để còn nguyên sau khi mở lại ứng dụng. */
class SettingsRepository(private val context: Context) {

    private object K {
        val duration = stringPreferencesKey("duration")
        val customSeconds = intPreferencesKey("custom_seconds")
        val template = stringPreferencesKey("template")
        val voice = stringPreferencesKey("voice")
        val voiceSpeed = floatPreferencesKey("voice_speed")
        val music = stringPreferencesKey("music")
        val font = stringPreferencesKey("font")
        val subtitle = stringPreferencesKey("subtitle")
        val sfx = stringPreferencesKey("sfx")
        val quality = stringPreferencesKey("quality")
        val watermark = booleanPreferencesKey("watermark")
        val language = stringPreferencesKey("language")
        val aspect = stringPreferencesKey("aspect")
    }

    val config: Flow<VideoConfig> = context.settingsStore.data.map { p ->
        val d = VideoConfig()
        VideoConfig(
            duration = p.readEnum(K.duration, d.duration),
            customSeconds = p[K.customSeconds] ?: d.customSeconds,
            template = p.readEnum(K.template, d.template),
            voice = p.readEnum(K.voice, d.voice),
            voiceSpeed = p[K.voiceSpeed] ?: d.voiceSpeed,
            music = p.readEnum(K.music, d.music),
            font = p.readEnum(K.font, d.font),
            subtitle = p.readEnum(K.subtitle, d.subtitle),
            sfx = p.readEnum(K.sfx, d.sfx),
            quality = p.readEnum(K.quality, d.quality),
            watermark = p[K.watermark] ?: d.watermark,
            language = p.readEnum(K.language, d.language),
            aspect = p.readEnum(K.aspect, d.aspect),
        )
    }

    suspend fun save(c: VideoConfig) {
        context.settingsStore.edit { p ->
            p[K.duration] = c.duration.name
            p[K.customSeconds] = c.customSeconds
            p[K.template] = c.template.name
            p[K.voice] = c.voice.name
            p[K.voiceSpeed] = c.voiceSpeed
            p[K.music] = c.music.name
            p[K.font] = c.font.name
            p[K.subtitle] = c.subtitle.name
            p[K.sfx] = c.sfx.name
            p[K.quality] = c.quality.name
            p[K.watermark] = c.watermark
            p[K.language] = c.language.name
            p[K.aspect] = c.aspect.name
        }
    }
}
