package com.vungai.studio.ui.create

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.vungai.studio.ui.theme.VungColors

/** Ô nhập chủ đề/mô tả hoặc lời thuyết minh có sẵn. */
@Composable
internal fun TopicInput(vm: CreateViewModel) {
    val topic by vm.topic.collectAsStateWithLifecycle()
    val own by vm.useOwnScript.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = topic,
            onValueChange = vm::setTopic,
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 8,
            shape = RoundedCornerShape(18.dp),
            label = { Text(if (own) "Lời thuyết minh của bạn" else "Chủ đề / mô tả video") },
            placeholder = { Text(if (own) "Dán lời thuyết minh để đọc nguyên văn" else "Ví dụ: Vì sao sao Hỏa có màu đỏ?") },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()) {
            Text("Tôi đã có lời thuyết minh (không dùng AI viết)", fontSize = 13.sp, color = VungColors.Muted,
                modifier = Modifier.weight(1f))
            Switch(checked = own, onCheckedChange = vm::setUseOwnScript)
        }
    }
}

@Composable
internal fun SearchSheetContent(vm: CreateViewModel) {
    val state by vm.search.collectAsStateWithLifecycle()
    val topic by vm.topic.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }

    Text("Tìm hình ảnh", style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text("Từ khóa hoặc mô tả") },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = { vm.searchImages(query) }) { Text("Tìm") }
        TextButton(onClick = { vm.aiSearchImages(query.ifBlank { topic }) }) { Text("AI gợi ý từ khóa") }
        if (state.loading) CircularProgressIndicator(Modifier.height(24.dp), strokeWidth = 2.dp)
    }
    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
    state.note?.let { Text(it, color = VungColors.Muted, fontSize = 13.sp) }
    if (state.results.isNotEmpty()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().height(320.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(state.results, key = { it.id }) { r ->
                AsyncImage(
                    model = r.thumbUrl,
                    contentDescription = "Ảnh của ${r.author}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .height(110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { vm.addRemoteImage(r) },
                )
            }
        }
    }
    Text("Ảnh từ Pexels. Chạm vào ảnh để thêm vào dự án.", color = VungColors.Muted, fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp))
}

@Composable
internal fun ConfirmDialog(vm: CreateViewModel) {
    val pending by vm.pending.collectAsStateWithLifecycle()
    val p = pending ?: return
    AlertDialog(
        onDismissRequest = vm::dismissPending,
        title = { Text("Xác nhận tạo video") },
        text = { Text(p.summary) },
        confirmButton = { TextButton(onClick = vm::confirmPending) { Text("Tiếp tục") } },
        dismissButton = { TextButton(onClick = vm::dismissPending) { Text("Hủy") } },
    )
}
