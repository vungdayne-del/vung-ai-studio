package vn.vung.localbrain

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val Colors = darkColorScheme(
    primary = Color(0xFF4C8DFF), onPrimary = Color.White,
    background = Color.Black, surface = Color(0xFF17191D),
    onBackground = Color.White, onSurface = Color.White,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { MaterialTheme(colorScheme = Colors) { ChatScreen() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(vm: ChatViewModel = viewModel()) {
    val messages by vm.messages.collectAsStateWithLifecycle()
    val partial by vm.partial.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("VÙNG LOCAL BRAIN") },
                actions = { TextButton(onClick = vm::newChat) { Text("Chat mới") } },
            )
        },
        bottomBar = {
            Row(
                Modifier.navigationBarsPadding().imePadding().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(input, { input = it }, Modifier.weight(1f),
                    placeholder = { Text("Nhập tin nhắn") }, maxLines = 5)
                Spacer(Modifier.width(8.dp))
                if (partial != null) Button(onClick = vm::stop) { Text("Dừng") }
                else Button(onClick = { if (vm.send(input)) input = "" },
                    enabled = input.isNotBlank()) { Text("Gửi") }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (!vm.modelReady) Text(
                "Chưa có mô hình AI. Tin nhắn được lưu trên máy nhưng chưa được trả lời.",
                Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary,
            )
            LazyColumn(Modifier.weight(1f), reverseLayout = true) {
                partial?.let { item { Bubble(it, false) } }
                items(messages.asReversed(), key = { it.id }) { Bubble(it.text, it.fromUser) }
            }
        }
    }
}

@Composable
private fun Bubble(text: String, fromUser: Boolean) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = if (fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            color = if (fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.medium,
        ) { SelectionContainer { Text(text, Modifier.padding(12.dp)) } }
    }
}
