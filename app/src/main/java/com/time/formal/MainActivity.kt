/**
 * 绅士钟表 (Gentleman Clock)
 * 一个演示如何使用 Jetpack Compose 构建精美 UI 的开源项目
 * * 功能：世界时钟、Canvas 绘制表盘、全局状态管理、多主题切换
 */
package com.time.formal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Home // 【已修复】使用核心库自带的 Home 图标代替 Schedule
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

// ==========================================
// 主题颜色配置
// ==========================================
val LightBg = Color(0xFFF5F5F5)
val LightSurface = Color(0xFFFFFFFF)
val LightPrimary = Color(0xFFEF5350)
val LightText = Color(0xFF000000)

val DarkBg = Color(0xFF121212)
val DarkSurface = Color(0xFF1E1E1E)
val DarkPrimary = Color(0xFFD4AF37) // 经典香槟金
val DarkText = Color(0xFFE0E0E0)

class AppSettings {
    var isDarkMode by mutableStateOf(false)
    var is24HourFormat by mutableStateOf(false)
    var showSeconds by mutableStateOf(false)
}

val LocalAppSettings = compositionLocalOf<AppSettings> { error("No settings provided") }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val appSettings = remember { AppSettings() }
            val colors = if (appSettings.isDarkMode) {
                darkColors(background = DarkBg, surface = DarkSurface, primary = DarkPrimary, onBackground = DarkText)
            } else {
                lightColors(background = LightBg, surface = LightSurface, primary = LightPrimary, onBackground = LightText)
            }

            CompositionLocalProvider(LocalAppSettings provides appSettings) {
                MaterialTheme(colors = colors) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colors.background) {
                        MainScreen()
                    }
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    var currentScreen by remember { mutableStateOf(Screen.WorldClock) }
    
    Scaffold(
        backgroundColor = MaterialTheme.colors.background,
        topBar = {
            TopAppBar(
                title = { Text(if (currentScreen == Screen.WorldClock) "世界时钟" else "设置", fontWeight = FontWeight.Bold) },
                backgroundColor = MaterialTheme.colors.background,
                elevation = 0.dp,
                contentColor = MaterialTheme.colors.onBackground
            )
        },
        bottomBar = {
            BottomNavigation(
                backgroundColor = MaterialTheme.colors.surface,
                elevation = 8.dp
            ) {
                BottomNavigationItem(
                    icon = { Icon(Icons.Filled.Home, contentDescription = "主页") }, // 【已修复】这里同步修改为 Home
                    label = { Text("世界时钟") },
                    selected = currentScreen == Screen.WorldClock,
                    onClick = { currentScreen = Screen.WorldClock },
                    selectedContentColor = MaterialTheme.colors.primary,
                    unselectedContentColor = MaterialTheme.colors.onBackground.copy(alpha = 0.4f)
                )
                BottomNavigationItem(
                    icon = { Icon(Icons.Filled.Settings, contentDescription = "设置") },
                    label = { Text("设置") },
                    selected = currentScreen == Screen.Settings,
                    onClick = { currentScreen = Screen.Settings },
                    selectedContentColor = MaterialTheme.colors.primary,
                    unselectedContentColor = MaterialTheme.colors.onBackground.copy(alpha = 0.4f)
                )
            }
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues)) {
            when (currentScreen) {
                Screen.WorldClock -> WorldClockScreen()
                Screen.Settings -> SettingsScreen()
            }
        }
    }
}

enum class Screen { WorldClock, Settings }

@Composable
fun WorldClockScreen() {
    var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L) 
            currentTimeMillis = System.currentTimeMillis()
        }
    }

    val timeZones = listOf(
        "Asia/Shanghai" to "北京",
        "Europe/London" to "伦敦",
        "America/New_York" to "纽约",
        "Asia/Tokyo" to "东京"
    )

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            AnalogDigitalClockHeader(currentTimeMillis)
            Spacer(modifier = Modifier.height(24.dp))
        }
        items(timeZones) { (zoneId, cityName) ->
            TimeCard(cityName = cityName, zoneId = zoneId, currentTimeMillis = currentTimeMillis)
        }
    }
}

@Composable
fun AnalogDigitalClockHeader(timeMillis: Long) {
    val settings = LocalAppSettings.current
    val calendar = Calendar.getInstance().apply { timeInMillis = timeMillis }
    val hour = calendar.get(Calendar.HOUR)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)
    val amPm = if (calendar.get(Calendar.AM_PM) == Calendar.AM) "上午" else "下午"
    val onBgColor = MaterialTheme.colors.onBackground

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2
                val center = Offset(size.width / 2, size.height / 2)
                for (i in 0..59) {
                    val angle = (i * 6) * (PI / 180)
                    val isHourMark = i % 5 == 0
                    val lineLength = if (isHourMark) 15.dp.toPx() else 8.dp.toPx()
                    val strokeWidth = if (isHourMark) 2.dp.toPx() else 1.dp.toPx()
                    val color = onBgColor.copy(alpha = if (isHourMark) 0.5f else 0.2f)
                    val startX = center.x + (radius - lineLength) * cos(angle).toFloat()
                    val startY = center.y + (radius - lineLength) * sin(angle).toFloat()
                    val endX = center.x + radius * cos(angle).toFloat()
                    val endY = center.y + radius * sin(angle).toFloat()
                    drawLine(color = color, start = Offset(startX, startY), end = Offset(endX, endY), strokeWidth = strokeWidth)
                }
                val hourAngle = ((hour + minute / 60f) * 30 - 90) * (PI / 180)
                val minuteAngle = ((minute + second / 60f) * 6 - 90) * (PI / 180)
                drawLine(color = onBgColor.copy(alpha = 0.8f), start = center, end = Offset(center.x + radius * 0.5f * cos(hourAngle).toFloat(), center.y + radius * 0.5f * sin(hourAngle).toFloat()), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color = onBgColor, start = center, end = Offset(center.x + radius * 0.75f * cos(minuteAngle).toFloat(), center.y + radius * 0.75f * sin(minuteAngle).toFloat()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
            }
            Box(modifier = Modifier.size(160.dp).background(MaterialTheme.colors.background, CircleShape), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val formatStr = buildString {
                        append(if (settings.is24HourFormat) "HH:mm" else "hh:mm")
                        if (settings.showSeconds) append(":ss")
                    }
                    Text(text = SimpleDateFormat(formatStr, Locale.getDefault()).format(Date(timeMillis)), fontSize = 42.sp, fontWeight = FontWeight.Medium)
                    if (!settings.is24HourFormat) Text(text = amPm, fontSize = 14.sp, color = onBgColor.copy(alpha = 0.5f))
                }
            }
        }
        val dateStr = SimpleDateFormat("M月d日 EEEE", Locale.CHINESE).format(Date(timeMillis))
        Text(dateStr, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * 时间卡片组件
 * 点击卡片可展开查看详细时区标识
 */
@Composable
fun TimeCard(cityName: String, zoneId: String, currentTimeMillis: Long) {
    val settings = LocalAppSettings.current
    var expanded by remember { mutableStateOf(false) }
    
    // 计算目标时区与本地时区的时差（小时）
    val targetZone = TimeZone.getTimeZone(zoneId)
    val localZone = TimeZone.getDefault()
    val offsetDiffHour = (targetZone.getOffset(currentTimeMillis) - localZone.getOffset(currentTimeMillis)) / (1000 * 60 * 60)
    val diffText = if (offsetDiffHour >= 0) "+$offsetDiffHour 小时" else "$offsetDiffHour 小时"
    
    val formatStr = buildString {
        append(if (settings.is24HourFormat) "HH:mm" else "a hh:mm")
        if (settings.showSeconds) append(":ss")
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp).clickable { expanded = !expanded },
        backgroundColor = MaterialTheme.colors.surface,
        shape = RoundedCornerShape(16.dp),
        elevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(text = cityName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(text = "今天, $diffText", fontSize = 12.sp, color = MaterialTheme.colors.onBackground.copy(alpha = 0.5f))
                }
                Text(text = SimpleDateFormat(formatStr, Locale.CHINESE).apply { timeZone = targetZone }.format(Date(currentTimeMillis)), fontSize = 28.sp, fontWeight = FontWeight.Medium)
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(16.dp))
                Divider(color = MaterialTheme.colors.onBackground.copy(alpha = 0.1f))
                Text("时区标识: $zoneId", fontSize = 12.sp, color = MaterialTheme.colors.primary, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    val settings = LocalAppSettings.current
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        SettingSwitch(title = "深色绅士模式", checked = settings.isDarkMode, onCheckedChange = { settings.isDarkMode = it })
        Spacer(modifier = Modifier.height(20.dp))
        SettingSwitch(title = "使用 24 小时制", checked = settings.is24HourFormat, onCheckedChange = { settings.is24HourFormat = it })
        Spacer(modifier = Modifier.height(20.dp))
        SettingSwitch(title = "显示秒数", checked = settings.showSeconds, onCheckedChange = { settings.showSeconds = it })
    }
}

@Composable
fun SettingSwitch(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colors.primary))
    }
}