package com.othmane.watch

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OthmaneWatchApp()
        }
    }
}

@Composable
fun OthmaneWatchApp() {
    val context = LocalContext.current
    val state by WatchRepository.state.collectAsState()
    val isCyber = state.uiStyle == AppUiStyle.CYBER_2027

    val bgColor = Color(0xFF000000)
    val cardColor = if (isCyber) Color(0xFF0B0F17) else Color(0xFF111111)
    val accentColor = if (isCyber) Color(0xFF00F0FF) else Color(0xFF10B981)
    val secondaryAccent = if (isCyber) Color(0xFF8B5CF6) else Color(0xFF34D399)
    val borderColor = if (isCyber) Color(0xFF1E293B) else Color(0xFF222222)
    val torchActiveColor = Color(0xFFF59E0B)

    val permissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val intent = Intent(context, WatchConnectionService::class.java).apply {
            action = WatchConnectionService.ACTION_CONNECT
        }
        context.startForegroundService(intent)
    }

    val watchfacePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast("/") ?: "custom_watchface.bin"
            WatchRepository.update { it.copy(selectedWatchfaceFile = name) }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = bgColor,
            surface = cardColor,
            primary = accentColor,
            secondary = secondaryAccent
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with Othmane Branding + Corner Torch Button + Style Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "مرحباً عثمان",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "OTHMANE OS • 2027",
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Corner Torch / Flashlight Button
                        FilledIconButton(
                            onClick = { TorchController.toggle(context) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (state.torchOn) torchActiveColor else cardColor,
                                contentColor = if (state.torchOn) Color.Black else torchActiveColor
                            ),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = if (state.torchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                contentDescription = "طورج",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Switch between 2 UI Styles
                        FilledTonalButton(
                            onClick = {
                                val next = if (isCyber) AppUiStyle.MINIMAL_BLACK else AppUiStyle.CYBER_2027
                                WatchRepository.update { it.copy(uiStyle = next) }
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = cardColor,
                                contentColor = accentColor
                            ),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (isCyber) "واجهة 2" else "واجهة 1", fontSize = 12.sp)
                        }
                    }
                }

                // Active Anti-Theft Alarm Banner
                if (state.antiTheftAlarmRinging) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تنبيه أونتي فول!", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text("الساعة تقطعات من التيليفون!", color = Color(0xFFFECACA), fontSize = 13.sp)
                            }
                            Button(
                                onClick = {
                                    val i = Intent(context, WatchConnectionService::class.java).apply {
                                        action = WatchConnectionService.ACTION_STOP_ALARM
                                    }
                                    context.startService(i)
                                    AntiTheftAlarm.stop(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                            ) {
                                Text("حبس الصوت", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Watch Connection Hero Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = BorderStroke(1.dp, if (state.isConnected) accentColor else borderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(cardColor, accentColor.copy(alpha = if (isCyber) 0.14f else 0.06f))
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(if (state.isConnected) Color(0xFF22C55E) else Color(0xFFEF4444))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(state.watchName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text("MAC: ${state.watchMac}", color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                            Text(
                                text = if (state.batteryLevel >= 0) "${state.batteryLevel}%" else "--%",
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }

                        Text(state.connectionStatus, color = Color(0xFFCBD5E1), fontSize = 13.sp)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    val perms = buildList {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            add(Manifest.permission.BLUETOOTH_SCAN)
                                            add(Manifest.permission.BLUETOOTH_CONNECT)
                                        } else {
                                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                                        }
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }.toTypedArray()
                                    permissionsLauncher.launch(perms)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.Black),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("كونيكطي الساعة", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    val i = Intent(context, WatchConnectionService::class.java).apply {
                                        action = WatchConnectionService.ACTION_DISCONNECT
                                    }
                                    context.startService(i)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Text("قطع", color = Color.White)
                            }
                        }
                    }
                }

                // Health Metrics Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        modifier = Modifier.weight(1f),
                        title = "دقات القلب",
                        value = if (state.heartRateBpm > 0) "${state.heartRateBpm}" else "--",
                        unit = "BPM",
                        icon = Icons.Default.Favorite,
                        iconTint = Color(0xFFF43F5E),
                        cardColor = cardColor,
                        borderColor = borderColor
                    )
                    MetricCard(
                        modifier = Modifier.weight(1f),
                        title = "الخطوات",
                        value = "${state.steps}",
                        unit = "خطوة",
                        icon = Icons.Default.DirectionsWalk,
                        iconTint = accentColor,
                        cardColor = cardColor,
                        borderColor = borderColor
                    )
                    MetricCard(
                        modifier = Modifier.weight(1f),
                        title = "المسافة",
                        value = String.format("%.2f", state.distanceKm),
                        unit = "km",
                        icon = Icons.Default.Route,
                        iconTint = secondaryAccent,
                        cardColor = cardColor,
                        borderColor = borderColor
                    )
                }

                // Anti-Theft Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = BorderStroke(1.dp, if (state.antiTheftEnabled) torchActiveColor else borderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = torchActiveColor)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("وضع أونتي فول (Anti-Theft)", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("كيغوت التيليفون وكيشعل الطورج إلا تقطعات الساعة", color = Color.Gray, fontSize = 12.sp)
                                }
                            }
                            Switch(
                                checked = state.antiTheftEnabled,
                                onCheckedChange = { enabled ->
                                    WatchRepository.update { it.copy(antiTheftEnabled = enabled) }
                                    if (!enabled) AntiTheftAlarm.stop(context)
                                }
                            )
                        }
                        TextButton(
                            onClick = { AntiTheftAlarm.start(context) },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("جرّب الإنذار والطورج دابا", color = torchActiveColor, fontSize = 12.sp)
                        }
                    }
                }

                // Now Playing (MediaSession) Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = accentColor)
                            Spacer(Modifier.width(8.dp))
                            Text("الديسك اللي مطلوق (MediaSession)", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Text(state.mediaTitle, color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(state.mediaArtist, color = Color.Gray, fontSize = 13.sp)
                    }
                }

                // WhatsApp Notifications Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFF22C55E))
                                Spacer(Modifier.width(8.dp))
                                Text("إشعارات WhatsApp", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = state.whatsappEnabled,
                                onCheckedChange = { enabled ->
                                    WatchRepository.update { it.copy(whatsappEnabled = enabled) }
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تفعيل صلاحية قراءة الإشعارات والموزيكا", color = accentColor, fontSize = 13.sp)
                        }

                        if (state.recentAlerts.isEmpty()) {
                            Text("مازال ما وصل حتى ميساج WhatsApp من بعد التفعيل.", color = Color.Gray, fontSize = 12.sp)
                        } else {
                            state.recentAlerts.forEach { alert ->
                                Text(
                                    text = "[${alert.time}] ${alert.sender}: ${alert.message}",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Watchface .bin Picker Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor),
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Watch, contentDescription = null, tint = secondaryAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("تبدال الواجهة (Watchface .bin)", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Text("الملف المختار: ${state.selectedWatchfaceFile}", color = Color.Gray, fontSize = 12.sp)
                        OutlinedButton(
                            onClick = { watchfacePicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, secondaryAccent.copy(alpha = 0.5f))
                        ) {
                            Text("اختار ملف .bin من التيليفون", color = secondaryAccent)
                        }
                    }
                }

                // BLE GATT Diagnostics
                if (state.discoveredServices.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("BLE GATT Services (لـ v1.2):", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(state.discoveredServices.joinToString(" • "), color = Color.Gray, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    unit: String,
    icon: ImageVector,
    iconTint: Color,
    cardColor: Color,
    borderColor: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text("$title ($unit)", color = Color.Gray, fontSize = 11.sp)
        }
    }
}
