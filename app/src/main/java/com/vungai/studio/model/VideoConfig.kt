package com.vungai.studio.model

import android.net.Uri
import java.io.File
import java.util.UUID

interface Labeled {
    val label: String
}

enum class DurationOption(override val label: String, val seconds: Int) : Labeled {
    S15("15 giây", 15),
    S30("30 giây", 30),
    S60("60 giây", 60),
    S90("90 giây", 90),
    M2("2 phút", 120),
    M5("5 phút", 300),
    CUSTOM("Tùy chỉnh", -1),
}

enum class TemplateOption(override val label: String) : Labeled {
    DOCUMENTARY("Documentary"),
    CINEMATIC("Cinematic"),
    SCIENTIFIC("Scientific"),
    SPACE("Space Documentary"),
    MINIMALIST("Minimalist"),
    EDUCATIONAL("Educational"),
}

enum class VoiceStyle(override val label: String) : Labeled {
    DEEP_MALE("Nam trầm"),
    NEUTRAL_MALE("Nam trung tính"),
    NEUTRAL_FEMALE("Nữ trung tính"),
    DOCUMENTARY("Giọng thuyết minh tài liệu"),
    STORYTELLER("Giọng kể chuyện"),
}

enum class MusicOption(override val label: String) : Labeled {
    NONE("Không dùng nhạc nền"),
    SCIENCE("Nhạc khoa học"),
    SPACE("Nhạc khám phá vũ trụ"),
    MYSTERY("Nhạc bí ẩn"),
    DOCUMENTARY("Nhạc tài liệu"),
    AMBIENT("Nhạc ambient"),
}

enum class FontOption(override val label: String) : Labeled {
    SANS("Không chân (Sans)"),
    SERIF("Có chân (Serif)"),
    MONO("Đơn cách (Mono)"),
}

enum class SubtitleMode(override val label: String) : Labeled {
    OFF("Tắt phụ đề"),
    AUTO("Tự tạo từ lời thuyết minh"),
    SRT("Nhập file SRT"),
}

enum class SfxOption(override val label: String) : Labeled {
    OFF("Tắt"),
    STANDARD("Chuẩn"),
    SPACE("Hiệu ứng không gian"),
    SCIENCE("Hiệu ứng khoa học"),
}

enum class QualityOption(override val label: String) : Labeled {
    Q720("720p"),
    Q1080("1080p"),
    Q2K("2K"),
}

enum class LanguageOption(override val label: String) : Labeled {
    VI("Tiếng Việt"),
    EN("English"),
    RU("Русский"),
}

enum class AspectOption(override val label: String) : Labeled {
    V916("Dọc 9:16"),
    SQ11("Vuông 1:1"),
    H169("Ngang 16:9"),
    P45("4:5"),
}

data class VideoConfig(
    val duration: DurationOption = DurationOption.S30,
    val customSeconds: Int = 45,
    val template: TemplateOption = TemplateOption.DOCUMENTARY,
    val voice: VoiceStyle = VoiceStyle.NEUTRAL_MALE,
    val voiceSpeed: Float = 1.0f,
    val music: MusicOption = MusicOption.NONE,
    val font: FontOption = FontOption.SANS,
    val subtitle: SubtitleMode = SubtitleMode.AUTO,
    val sfx: SfxOption = SfxOption.STANDARD,
    val quality: QualityOption = QualityOption.Q1080,
    val watermark: Boolean = true,
    val language: LanguageOption = LanguageOption.VI,
    val aspect: AspectOption = AspectOption.V916,
) {
    val effectiveSeconds: Int
        get() = if (duration == DurationOption.CUSTOM) customSeconds else duration.seconds
}

/** Tài liệu đã được sao chép vào bộ nhớ riêng của ứng dụng tại [path]. */
data class MediaItem(
    val path: String,
    val isVideo: Boolean,
    val id: String = UUID.randomUUID().toString(),
) {
    val uri: Uri get() = Uri.fromFile(File(path))
}
