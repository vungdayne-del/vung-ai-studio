package com.vungai.studio.ui.config

import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vungai.studio.data.ai.AiGateway
import com.vungai.studio.data.ai.AiSettings
import com.vungai.studio.data.ai.Http
import com.vungai.studio.data.ai.ModelSlot
import com.vungai.studio.data.ai.ProviderId
import com.vungai.studio.data.ai.Voice
import com.vungai.studio.ui.theme.VungColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val SAMPLE = "Xin chào, đây là giọng đọc thử của Vùng AI Studio."

@Composable
fun ConfigScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val settings = remember { AiSettings.get(ctx) }
    val version by settings.version.collectAsStateWithLifecycle()

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Cấu hình API", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Khóa API được mã hóa bằng Android Keystore và chỉ nằm trên điện thoại này. " +
                "Ứng dụng không chứa khóa nào và không gửi khóa đi đâu ngoài nhà cung cấp tương ứng.",
            color = VungColors.Muted, fontSize = 13.sp,
        )

        ProviderId.entries.forEach { KeyCard(it, settings, version) }

        Section("Dùng nhà cung cấp nào")
        ProviderChoice(
            "Viết kịch bản", listOf(ProviderId.GEMINI, ProviderId.OPENAI), settings.scriptProvider,
        ) { settings.scriptProvider = it }
        ProviderChoice(
            "Giọng đọc", listOf(ProviderId.ELEVENLABS, ProviderId.OPENAI), settings.ttsProvider,
        ) { settings.ttsProvider = it }

        Section("Mô hình")
        Text(
            "Nhà cung cấp đổi hoặc ngừng mô hình theo thời gian. Nếu gặp lỗi 404, hãy đổi tên mô hình theo tài liệu của họ.",
            color = VungColors.Muted, fontSize = 12.sp,
        )
        ModelFields(settings, version)

        Section("Giọng đọc")
        VoiceSection(settings, version)
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VungColors.Surface,
        border = BorderStroke(1.dp, VungColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun KeyCard(p: ProviderId, settings: AiSettings, version: Int) {
    val scope = rememberCoroutineScope()
    val saved = remember(version) { settings.maskedKey(p) }
    var input by remember(p) { mutableStateOf("") }
    var status by remember(p) { mutableStateOf<String?>(null) }
    var busy by remember(p) { mutableStateOf(false) }

    Card {
        Text(p.label, style = MaterialTheme.typography.titleSmall)
        Text(
            if (saved != null) "Đã lưu khóa $saved" else "Chưa có khóa. ${p.keyHint}.",
            color = VungColors.Muted, fontSize = 13.sp,
        )
        OutlinedTextField(
            value = input,
            onValueChange = { input = it; status = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(if (saved != null) "Nhập khóa mới để thay thế" else "Dán khóa API") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                enabled = input.isNotBlank(),
                onClick = { settings.setApiKey(p, input); input = ""; status = "Đã lưu khóa." },
            ) { Text("Lưu") }
            OutlinedButton(
                enabled = !busy && (input.isNotBlank() || saved != null),
                onClick = {
                    val key = input.trim().ifEmpty { settings.apiKey(p) } ?: return@OutlinedButton
                    scope.launch {
                        busy = true
                        status = "Đang kiểm tra…"
                        status = withContext(Dispatchers.IO) {
                            runCatching { AiGateway.test(p, key) }
                                .fold({ "Kết nối thành công." }, { "Thất bại: ${Http.friendly(it)}" })
                        }
                        busy = false
                    }
                },
            ) { Text("Kiểm tra kết nối") }
            if (saved != null) {
                TextButton(onClick = { settings.removeApiKey(p); status = "Đã xóa khóa." }) { Text("Xóa") }
            }
        }
        status?.let { Text(it, fontSize = 13.sp, color = if (it.startsWith("Thất bại")) MaterialTheme.colorScheme.error else VungColors.OnSurface) }
    }
}

@Composable
private fun ProviderChoice(title: String, options: List<ProviderId>, selected: ProviderId, onSelect: (ProviderId) -> Unit) {
    Card {
        Text(title, style = MaterialTheme.typography.titleSmall)
        options.forEach { p ->
            Surface(
                onClick = { onSelect(p) },
                shape = RoundedCornerShape(12.dp),
                color = if (p == selected) VungColors.SurfaceHigh else VungColors.Surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(p.label)
                    if (p == selected) Text("Đang dùng", color = VungColors.Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ModelFields(settings: AiSettings, version: Int) {
    val values = remember(version) { mutableStateOf(ModelSlot.entries.associateWith { settings.model(it) }) }
    Card {
        ModelSlot.entries.forEach { slot ->
            OutlinedTextField(
                value = values.value[slot].orEmpty(),
                onValueChange = { v -> values.value = values.value + (slot to v) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("${slot.provider.label} · ${slot.label}") },
            )
        }
        Button(onClick = { values.value.forEach { (slot, v) -> settings.setModel(slot, v) } }) { Text("Lưu tên mô hình") }
    }
}

@Composable
private fun VoiceSection(settings: AiSettings, version: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val provider = remember(version) { settings.ttsProvider }
    val selectedId = remember(version) { settings.voiceId(provider) }
    val selectedName = remember(version) { settings.voiceName(provider) }
    var voices by remember(provider) { mutableStateOf<List<Voice>>(emptyList()) }
    var status by remember(provider) { mutableStateOf<String?>(null) }
    var busy by remember(provider) { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) { onDispose { player?.release() } }

    Card {
        Text("Nhà cung cấp giọng đọc: ${provider.label}", style = MaterialTheme.typography.titleSmall)
        Text(
            if (selectedName != null) "Đang chọn: $selectedName" else "Chưa chọn giọng.",
            color = VungColors.Muted, fontSize = 13.sp,
        )
        Button(
            enabled = !busy,
            onClick = {
                val key = settings.apiKey(provider)
                if (key == null) {
                    status = "Chưa có khóa API ${provider.label}."
                    return@Button
                }
                scope.launch {
                    busy = true
                    status = "Đang tải danh sách giọng…"
                    try {
                        voices = withContext(Dispatchers.IO) { AiGateway.listVoices(provider, key) }
                        status = if (voices.isEmpty()) "Tài khoản chưa có giọng nào." else "${voices.size} giọng."
                    } catch (e: Exception) {
                        status = "Thất bại: ${Http.friendly(e)}"
                    }
                    busy = false
                }
            },
        ) { Text("Tải danh sách giọng từ API") }
        status?.let { Text(it, fontSize = 13.sp) }

        voices.forEach { v ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (v.id == selectedId) VungColors.SurfaceHigh else VungColors.Surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(v.name, modifier = Modifier.weight(1f))
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            val key = settings.apiKey(provider) ?: return@TextButton
                            scope.launch {
                                busy = true
                                status = "Đang tạo giọng nghe thử (có thể tính phí rất nhỏ)…"
                                try {
                                    val bytes = withContext(Dispatchers.IO) {
                                        AiGateway.synthesize(provider, key, settings.ttsModelFor(provider), v.id, SAMPLE, 1f)
                                    }
                                    val f = File(ctx.cacheDir, "voice_preview.mp3")
                                    withContext(Dispatchers.IO) { f.writeBytes(bytes) }
                                    player?.release()
                                    player = MediaPlayer().apply {
                                        setDataSource(f.absolutePath)
                                        prepare()
                                        start()
                                    }
                                    status = "Đang phát ${v.name}."
                                } catch (e: Exception) {
                                    status = "Thất bại: ${Http.friendly(e)}"
                                }
                                busy = false
                            }
                        },
                    ) { Text("Nghe thử") }
                    TextButton(onClick = { settings.setVoice(provider, v) }) {
                        Text(if (v.id == selectedId) "Đã chọn" else "Chọn")
                    }
                }
            }
        }
    }
}
