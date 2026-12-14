package com.vungai.studio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vungai.studio.ui.theme.VungColors

/**
 * Màn hình của các giai đoạn chưa triển khai. Chúng nói rõ tình trạng thật,
 * không hiển thị dữ liệu hay số dư giả.
 */
@Composable
fun NotImplementedScreen(title: String, phase: String, detail: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(
            "Chưa triển khai · $phase",
            color = VungColors.Muted,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            detail,
            color = VungColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}
