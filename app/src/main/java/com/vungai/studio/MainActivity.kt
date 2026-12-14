package com.vungai.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vungai.studio.ui.NotImplementedScreen
import com.vungai.studio.ui.create.CreateScreen
import com.vungai.studio.ui.create.CreateViewModel
import com.vungai.studio.ui.theme.VungColors
import com.vungai.studio.ui.theme.VungTheme

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Tạo video", Icons.Outlined.AddBox),
    Tab("Cấu hình", Icons.Outlined.Tune),
    Tab("Lịch sử", Icons.Outlined.History),
    Tab("Tín dụng AI", Icons.Outlined.Bolt),
    Tab("Tài khoản", Icons.Outlined.Person),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VungTheme {
                var selected by rememberSaveable { mutableIntStateOf(0) }
                val snackbar = remember { SnackbarHostState() }
                val vm: CreateViewModel = viewModel()

                Scaffold(
                    containerColor = VungColors.Background,
                    snackbarHost = { SnackbarHost(snackbar) },
                    bottomBar = {
                        NavigationBar(containerColor = VungColors.Surface) {
                            tabs.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = selected == index,
                                    onClick = { selected = index },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = VungColors.OnAccent,
                                        indicatorColor = VungColors.Accent,
                                        unselectedIconColor = VungColors.Muted,
                                        selectedTextColor = VungColors.OnSurface,
                                        unselectedTextColor = VungColors.Muted,
                                    ),
                                )
                            }
                        }
                    },
                ) { padding ->
                    val m = Modifier.padding(padding)
                    when (selected) {
                        0 -> CreateScreen(vm, snackbar, m)
                        1 -> NotImplementedScreen(
                            "Cấu hình API", "Giai đoạn 3 và 6",
                            "Thêm/sửa/xóa API Key, chọn nhà cung cấp (Gemini, OpenAI, ElevenLabs) và kiểm tra kết nối.", m,
                        )
                        2 -> NotImplementedScreen(
                            "Lịch sử", "Giai đoạn 6",
                            "Danh sách video đã tạo sẽ xuất hiện ở đây khi chức năng tạo video hoạt động.", m,
                        )
                        3 -> NotImplementedScreen(
                            "Tín dụng AI", "Giai đoạn 6",
                            "Chưa có hệ thống tín dụng hay thanh toán. Màn hình này sẽ thống kê mức dùng API thực tế.", m,
                        )
                        else -> NotImplementedScreen(
                            "Tài khoản", "Chưa lên kế hoạch",
                            "Ứng dụng hiện lưu mọi dữ liệu trên máy, chưa có đăng nhập.", m,
                        )
                    }
                }
            }
        }
    }
}
