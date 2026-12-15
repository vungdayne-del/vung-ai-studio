package com.vungai.studio.ui.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.vungai.studio.model.AspectOption
import com.vungai.studio.model.DurationOption
import com.vungai.studio.model.FontOption
import com.vungai.studio.model.LanguageOption
import com.vungai.studio.model.Labeled
import com.vungai.studio.model.MediaItem
import com.vungai.studio.model.MusicOption
import com.vungai.studio.model.QualityOption
import com.vungai.studio.model.SfxOption
import com.vungai.studio.model.SubtitleMode
import com.vungai.studio.model.TemplateOption
import com.vungai.studio.model.VoiceStyle
import com.vungai.studio.ui.theme.VungColors
import kotlin.math.roundToInt

private enum class SheetType {
    SEARCH, PREVIEW, TOOLS, DURATION, TEMPLATE, VOICE, MUSIC, FONT, SUBTITLE, SFX, QUALITY, LANGUAGE, ASPECT
}

private const val APPLY_NOTE = "Lựa chọn được lưu trên máy và sẽ được áp dụng khi xuất video (Giai đoạn 4)."

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(vm: CreateViewModel, snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val config by vm.config.collectAsStateWithLifecycle()
    val media by vm.media.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val importing by vm.importing.collectAsStateWithLifecycle()
    val usedBytes by vm.usedBytes.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<SheetType?>(null) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) {
        vm.addMedia(it)
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) {
        vm.addMedia(it)
    }

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip(Icons.Outlined.AddPhotoAlternate, "Thêm ảnh", chevron = false) {
                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                Chip(Icons.Outlined.PlayArrow, "Thêm video", chevron = false) {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip(Icons.Outlined.Search, "Tìm kiếm hình ảnh", chevron = false, filled = true) {
                    sheet = SheetType.SEARCH
                }
                Chip(Icons.Outlined.Build, "Bộ công cụ", chevron = false) { sheet = SheetType.TOOLS }
            }

            val photos = media.count { !it.isVideo }
            val videos = media.count { it.isVideo }
            Text(
                when {
                    importing -> "Đang sao chép tài liệu vào bộ nhớ ứng dụng…"
                    media.isEmpty() -> "Chưa có tài liệu nào. Hãy thêm ảnh hoặc video."
                    else -> "Đã lưu $photos ảnh · $videos video · ${formatBytes(usedBytes)}"
                },
                color = VungColors.Muted,
                fontSize = 13.sp,
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(VungColors.Border))
            TopicInput(vm)

            Chip(Icons.Outlined.Visibility, "Duyệt trước khi dựng") { sheet = SheetType.PREVIEW }
            Chip(Icons.Outlined.Schedule, "Thời lượng · ${durationLabel(config.duration, config.customSeconds)}") {
                sheet = SheetType.DURATION
            }
            Chip(Icons.Outlined.AutoAwesome, "Mẫu · ${config.template.label}") { sheet = SheetType.TEMPLATE }
            Chip(Icons.Outlined.Mic, "Giọng · ${config.voice.label}") { sheet = SheetType.VOICE }
            Chip(Icons.Outlined.MusicNote, "Nhạc · ${config.music.label}") { sheet = SheetType.MUSIC }
            Chip(Icons.Outlined.TextFields, "Phông · ${config.font.label}") { sheet = SheetType.FONT }
            Chip(Icons.Outlined.Subtitles, "Phụ đề · ${config.subtitle.label}") { sheet = SheetType.SUBTITLE }
            Chip(Icons.Outlined.VolumeUp, "Hiệu ứng · ${config.sfx.label}") { sheet = SheetType.SFX }
            Chip(
                Icons.Outlined.HighQuality,
                "Chất lượng · ${config.quality.label}${if (config.watermark) " · Watermark" else ""}",
            ) { sheet = SheetType.QUALITY }
            Chip(Icons.Outlined.Replay, "Dùng lại video trước", chevron = false) {
                vm.showMessage("Chưa có video nào trong Lịch sử để dùng lại (Lịch sử hoàn thiện ở Giai đoạn 6).")
            }
            Chip(Icons.Outlined.Language, config.language.label) { sheet = SheetType.LANGUAGE }
            Chip(Icons.Outlined.AspectRatio, config.aspect.label) { sheet = SheetType.ASPECT }

            Spacer(Modifier.height(96.dp))
        }

        Surface(
            onClick = vm::onCreateVideoClicked,
            shape = RoundedCornerShape(50),
            color = VungColors.Accent,
            contentColor = VungColors.OnAccent,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Row(
                Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Tạo video", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }

    ConfirmDialog(vm)

    val current = sheet
    if (current != null) {
        ModalBottomSheet(
            onDismissRequest = { sheet = null },
            containerColor = VungColors.Surface,
            contentColor = VungColors.OnSurface,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when (current) {
                    SheetType.SEARCH -> SearchSheetContent(vm)
                    SheetType.PREVIEW -> PreviewSheet(media, config.effectiveSeconds, vm)
                    SheetType.TOOLS -> ToolsSheet(media.size, vm) { sheet = null }
                    SheetType.DURATION -> {
                        OptionList("Thời lượng", DurationOption.entries, config.duration, null) { choice ->
                            vm.updateConfig { it.copy(duration = choice) }
                        }
                        if (config.duration == DurationOption.CUSTOM) {
                            var secs by remember { mutableFloatStateOf(config.customSeconds.toFloat()) }
                            Text("Tùy chỉnh: ${secs.roundToInt()} giây", color = VungColors.Muted)
                            Slider(
                                value = secs,
                                onValueChange = { secs = it },
                                onValueChangeFinished = {
                                    vm.updateConfig { it.copy(customSeconds = secs.roundToInt()) }
                                },
                                valueRange = 5f..600f,
                            )
                        }
                        Note("Thời lượng thực tế phụ thuộc giới hạn của nhà cung cấp AI.")
                    }
                    SheetType.TEMPLATE -> OptionList("Mẫu video", TemplateOption.entries, config.template, APPLY_NOTE) { c ->
                        vm.updateConfig { it.copy(template = c) }
                    }
                    SheetType.VOICE -> {
                        OptionList("Giọng đọc", VoiceStyle.entries, config.voice, null) { c ->
                            vm.updateConfig { it.copy(voice = c) }
                        }
                        var speed by remember { mutableFloatStateOf(config.voiceSpeed) }
                        Text("Tốc độ đọc: ${"%.1f".format(speed)}×", color = VungColors.Muted)
                        Slider(
                            value = speed,
                            onValueChange = { speed = it },
                            onValueChangeFinished = { vm.updateConfig { it.copy(voiceSpeed = speed) } },
                            valueRange = 0.5f..2f,
                        )
                        Note(
                            "Kiểu giọng ở đây chỉ định giọng điệu của kịch bản AI viết. Giọng đọc thật " +
                                "(danh sách từ API, nghe thử) được chọn ở tab Cấu hình → Giọng đọc.",
                        )
                    }
                    SheetType.MUSIC -> OptionList("Nhạc nền", MusicOption.entries, config.music, APPLY_NOTE) { c ->
                        vm.updateConfig { it.copy(music = c) }
                    }
                    SheetType.FONT -> OptionList("Phông chữ", FontOption.entries, config.font, APPLY_NOTE) { c ->
                        vm.updateConfig { it.copy(font = c) }
                    }
                    SheetType.SUBTITLE -> OptionList("Phụ đề", SubtitleMode.entries, config.subtitle, APPLY_NOTE) { c ->
                        vm.updateConfig { it.copy(subtitle = c) }
                    }
                    SheetType.SFX -> OptionList("Hiệu ứng âm thanh", SfxOption.entries, config.sfx, APPLY_NOTE) { c ->
                        vm.updateConfig { it.copy(sfx = c) }
                    }
                    SheetType.QUALITY -> {
                        OptionList("Chất lượng video", QualityOption.entries, config.quality, null) { c ->
                            vm.updateConfig { it.copy(quality = c) }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Watermark của VÙNG AI STUDIO")
                            Switch(
                                checked = config.watermark,
                                onCheckedChange = { on -> vm.updateConfig { it.copy(watermark = on) } },
                            )
                        }
                        Note("2K chỉ dùng được nếu thiết bị và quy trình xuất hỗ trợ. $APPLY_NOTE")
                    }
                    SheetType.LANGUAGE -> OptionList("Ngôn ngữ video", LanguageOption.entries, config.language, null) { c ->
                        vm.updateConfig { it.copy(language = c) }
                    }
                    SheetType.ASPECT -> OptionList("Tỷ lệ khung hình", AspectOption.entries, config.aspect, null) { c ->
                        vm.updateConfig { it.copy(aspect = c) }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> "%.1f GB".format(bytes / (1024.0 * 1024 * 1024))
    bytes >= 1024L * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
    else -> "${bytes / 1024} KB"
}

private fun durationLabel(option: DurationOption, custom: Int): String =
    if (option == DurationOption.CUSTOM) "$custom giây" else option.label

@Composable
private fun Chip(
    icon: ImageVector,
    text: String,
    chevron: Boolean = true,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = if (filled) VungColors.Accent else VungColors.Surface
    val fg = if (filled) VungColors.OnAccent else VungColors.OnSurface
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg,
        border = if (filled) null else BorderStroke(1.dp, VungColors.Border),
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text, fontSize = 15.sp, maxLines = 1)
            if (chevron) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = VungColors.Muted,
                )
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = VungColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
}

@Composable
private fun <T : Labeled> OptionList(
    title: String,
    options: List<T>,
    selected: T,
    note: String?,
    onSelect: (T) -> Unit,
) {
    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
    options.forEach { option ->
        Surface(
            onClick = { onSelect(option) },
            shape = RoundedCornerShape(14.dp),
            color = if (option == selected) VungColors.SurfaceHigh else VungColors.Surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(option.label, modifier = Modifier.weight(1f))
                if (option == selected) {
                    Icon(Icons.Filled.Check, contentDescription = "Đang chọn", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
    if (note != null) Note(note)
}

@Composable
private fun ToolsSheet(count: Int, vm: CreateViewModel, onDone: () -> Unit) {
    Text("Bộ công cụ tài liệu", style = MaterialTheme.typography.titleMedium)
    Text("Hiện có $count mục.", color = VungColors.Muted, fontSize = 13.sp)
    ToolRow("Đảo thứ tự cảnh", enabled = count > 1) { vm.reverse(); onDone() }
    ToolRow("Xóa tất cả tài liệu", enabled = count > 0) { vm.clearMedia(); onDone() }
}

@Composable
private fun ToolRow(text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = VungColors.SurfaceHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text,
            Modifier.padding(14.dp),
            color = if (enabled) VungColors.OnSurface else VungColors.Muted,
        )
    }
}

@Composable
private fun PreviewSheet(media: List<MediaItem>, totalSeconds: Int, vm: CreateViewModel) {
    Text("Duyệt trước", style = MaterialTheme.typography.titleMedium)
    if (media.isEmpty()) {
        Text("Chưa có cảnh nào. Hãy thêm ảnh hoặc video.", color = VungColors.Muted)
        return
    }
    val per = totalSeconds.toFloat() / media.size
    Text(
        "${media.size} cảnh · dự kiến $totalSeconds giây (≈ ${"%.1f".format(per)} giây/cảnh)",
        color = VungColors.Muted,
        fontSize = 13.sp,
    )
    val context = LocalContext.current
    LazyColumn(
        Modifier.fillMaxWidth().height((media.size.coerceAtMost(5) * 68).dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(media, key = { it.id }) { item ->
            val index = media.indexOf(item)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(item.uri)
                        .apply { if (item.isVideo) decoderFactory(VideoFrameDecoder.Factory()) }
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VungColors.SurfaceHigh),
                )
                Column(Modifier.weight(1f)) {
                    Text("Cảnh ${index + 1}")
                    Text(if (item.isVideo) "Video" else "Ảnh", color = VungColors.Muted, fontSize = 12.sp)
                }
                IconButton(onClick = { vm.move(item.id, -1) }, enabled = index > 0) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Lên")
                }
                IconButton(onClick = { vm.move(item.id, 1) }, enabled = index < media.lastIndex) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Xuống")
                }
                IconButton(onClick = { vm.removeMedia(item.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Xóa")
                }
            }
        }
    }
    Note("Dùng bộ chọn ảnh/video của hệ thống để thay thế: xóa cảnh rồi thêm mục mới.")
}
