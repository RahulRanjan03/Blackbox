package com.trace.blackbox.presentation.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SensorDoor
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.di.AppContainer
import com.trace.blackbox.presentation.components.CyberButton
import com.trace.blackbox.presentation.components.TraceCard
import com.trace.blackbox.presentation.theme.CyberAmber
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.CyberBorder
import com.trace.blackbox.presentation.theme.CyberCrimson
import com.trace.blackbox.presentation.theme.CyberCyan
import com.trace.blackbox.presentation.theme.CyberEmerald
import com.trace.blackbox.presentation.theme.CyberNavyCard
import com.trace.blackbox.presentation.theme.CyberNavySurface
import com.trace.blackbox.presentation.theme.ElectricBlue
import com.trace.blackbox.presentation.theme.TextMuted
import com.trace.blackbox.presentation.theme.TextPrimary
import com.trace.blackbox.presentation.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    container: AppContainer,
    onNavigateToDemoSim: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = container.settingsManager

    // Observe settings
    val isAccelEnabled by settings.isAccelEnabled.collectAsState()
    val isGyroEnabled by settings.isGyroEnabled.collectAsState()
    val isLocationEnabled by settings.isLocationEnabled.collectAsState()
    val isDemoMode by settings.isDemoMode.collectAsState()
    val countdownDuration by settings.countdownDuration.collectAsState()
    val detectionSensitivity by settings.detectionSensitivityFlow.collectAsState()
    val dataRetentionHours by settings.dataRetentionHours.collectAsState()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPermissionsInfo by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CyberNavyCard,
            title = {
                Text("Delete All Data", color = CyberCrimson, fontWeight = FontWeight.ExtraBold)
            },
            text = {
                Text(
                    "This permanently deletes all sensor events, frozen incidents, medical ID data and journey history. " +
                            "Encryption keys will be invalidated. This cannot be undone.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.dbHelper.deleteAllData()
                        Toast.makeText(context, "All data deleted", Toast.LENGTH_LONG).show()
                    }
                    showDeleteConfirm = false
                }) {
                    Text("DELETE ALL", color = CyberCrimson, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showPermissionsInfo) {
        AlertDialog(
            onDismissRequest = { showPermissionsInfo = false },
            containerColor = CyberNavyCard,
            title = { Text("Manage Permissions", color = CyberCyan, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "To change sensor permissions, go to Android Settings → Apps → TRACE → Permissions. " +
                            "TRACE only requests permissions you explicitly enable in this app.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    // Open app settings
                    val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                    showPermissionsInfo = false
                }) {
                    Text("OPEN SETTINGS", color = CyberCyan, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionsInfo = false }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberNavySurface)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CyberCyan.copy(alpha = 0.1f))
                            .border(1.dp, CyberCyan.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PROFILE & SETTINGS",
                            color = CyberCyan,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )
                        Text("Privacy controls and app configuration", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // === PRIVACY DASHBOARD ===
            item {
                SectionHeader(icon = Icons.Default.PrivacyTip, title = "PRIVACY DASHBOARD", color = CyberCyan)
            }

            // Active Permissions
            item {
                TraceCard {
                    Text("ACTIVE PERMISSIONS", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(10.dp))
                    PermissionRow("Accelerometer", isAccelEnabled, "Body motion detection")
                    Spacer(Modifier.height(6.dp))
                    PermissionRow("Gyroscope", isGyroEnabled, "Rotation and tumble detection")
                    Spacer(Modifier.height(6.dp))
                    PermissionRow("GPS Location", isLocationEnabled, "Location tracking in buffer")
                    Spacer(Modifier.height(10.dp))
                    CyberButton(
                        text = "MANAGE PERMISSIONS",
                        onClick = { showPermissionsInfo = true },
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Default.GppGood
                    )
                }
            }

            // Data Retention
            item {
                TraceCard {
                    Text("DATA RETENTION", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Rolling Buffer Duration", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Events older than this are auto-pruned", color = TextSecondary, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberCyan.copy(alpha = 0.1f))
                                .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("${dataRetentionHours}h", color = CyberCyan, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = dataRetentionHours.toFloat(),
                        onValueChange = { settings.setDataRetentionHours(it.toInt()) },
                        valueRange = 1f..72f,
                        steps = 70,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberCyan,
                            activeTrackColor = CyberCyan,
                            inactiveTrackColor = CyberBorder
                        )
                    )
                    Text("Range: 1 hour to 72 hours. Frozen incidents are never pruned.", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // Delete All Data
            item {
                TraceCard(borderColor = CyberCrimson.copy(alpha = 0.3f)) {
                    Text("DANGER ZONE", color = CyberCrimson, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Permanently delete all locally stored data: sensor events, frozen incidents, medical ID, contacts and journey history.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    CyberButton(
                        text = "DELETE ALL DATA",
                        onClick = { showDeleteConfirm = true },
                        isDanger = true,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Default.DeleteForever
                    )
                }
            }

            // === SENSOR CONFIGURATION ===
            item {
                SectionHeader(icon = Icons.Default.SensorDoor, title = "SENSOR CONFIGURATION", color = ElectricBlue)
            }

            item {
                TraceCard {
                    Text("ACTIVE SENSORS", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(10.dp))

                    SensorToggleRow(
                        label = "Accelerometer",
                        subLabel = "Required for motion and impact detection",
                        checked = isAccelEnabled,
                        onCheckedChange = { settings.setAccelEnabled(it) }
                    )
                    Spacer(Modifier.height(10.dp))
                    SensorToggleRow(
                        label = "Gyroscope",
                        subLabel = "Detects rotation and tumbling events",
                        checked = isGyroEnabled,
                        onCheckedChange = { settings.setGyroEnabled(it) }
                    )
                    Spacer(Modifier.height(10.dp))
                    SensorToggleRow(
                        label = "GPS Location",
                        subLabel = "Stores location in rolling buffer (requires permission)",
                        checked = isLocationEnabled,
                        onCheckedChange = { settings.setLocationEnabled(it) }
                    )
                }
            }

            // Detection Sensitivity
            item {
                TraceCard {
                    Text("DETECTION SENSITIVITY", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("LOW", "MEDIUM", "HIGH").forEach { level ->
                            val isSelected = detectionSensitivity == level
                            val color = when (level) {
                                "LOW" -> CyberEmerald
                                "HIGH" -> CyberCrimson
                                else -> CyberCyan
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) color.copy(alpha = 0.15f) else CyberNavySurface)
                                    .border(1.dp, if (isSelected) color.copy(alpha = 0.6f) else CyberBorder, RoundedCornerShape(8.dp))
                                    .clickable { settings.detectionSensitivity = level }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(level, color = if (isSelected) color else TextMuted, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (detectionSensitivity) {
                            "LOW" -> "Low: Fewer false positives, requires stronger signals"
                            "HIGH" -> "High: More sensitive — may trigger on minor impacts"
                            else -> "Medium: Balanced sensitivity (recommended)"
                        },
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // === EMERGENCY SETTINGS ===
            item {
                SectionHeader(icon = Icons.Default.Speed, title = "EMERGENCY SETTINGS", color = CyberCrimson)
            }

            item {
                TraceCard {
                    Text("SOS COUNTDOWN DURATION", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Countdown before alert is sent", color = TextPrimary, fontSize = 13.sp)
                        Text("${countdownDuration}s", color = CyberCrimson, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                    Slider(
                        value = countdownDuration.toFloat(),
                        onValueChange = { settings.setCountdownDuration(it.toInt()) },
                        valueRange = 5f..60f,
                        steps = 54,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberCrimson,
                            activeTrackColor = CyberCrimson,
                            inactiveTrackColor = CyberBorder
                        )
                    )
                    Text("Range: 5 seconds (immediate) to 60 seconds", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // === NOTIFICATIONS ===
            item {
                SectionHeader(icon = Icons.Default.Notifications, title = "NOTIFICATIONS", color = CyberAmber)
            }
            item {
                TraceCard {
                    val vibrationEnabled by settings.vibrationEnabled.collectAsState()
                    SensorToggleRow(
                        label = "Vibration on Emergency",
                        subLabel = "Vibrate when emergency countdown starts",
                        checked = vibrationEnabled,
                        onCheckedChange = { settings.setVibrationEnabled(it) }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Monitoring Notification", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("Required for foreground service (always on)", color = TextSecondary, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CyberAmber.copy(alpha = 0.1f))
                                .border(1.dp, CyberAmber.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("REQUIRED", color = CyberAmber, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // === DEMO MODE ===
            item {
                SectionHeader(icon = Icons.Default.Settings, title = "DEVELOPER & DEMO", color = CyberAmber)
            }
            item {
                TraceCard(borderColor = CyberAmber.copy(alpha = 0.3f)) {
                    SensorToggleRow(
                        label = "Demo / Simulation Mode",
                        subLabel = "Enables the simulator lab. Demo events are clearly tagged and never mixed with real data.",
                        checked = isDemoMode,
                        onCheckedChange = { settings.setDemoMode(it) },
                        activeColor = CyberAmber
                    )
                    if (isDemoMode) {
                        Spacer(Modifier.height(10.dp))
                        CyberButton(
                            text = "OPEN SIMULATOR LAB",
                            onClick = onNavigateToDemoSim,
                            modifier = Modifier.fillMaxWidth(),
                            icon = Icons.Default.DataObject
                        )
                    }
                }
            }

            // === APP INFO ===
            item {
                SectionHeader(icon = Icons.Default.Info, title = "ABOUT", color = TextMuted)
            }
            item {
                TraceCard {
                    InfoRow("App", "TRACE — Human Digital Black Box")
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Version", "1.0.0 (1)")
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Architecture", "MVVM + Clean Architecture")
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Encryption", "AES-256-GCM via Android Keystore")
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Integrity", "SHA-256 chained hashing")
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Storage", "Local-only — no cloud sync")
                    Spacer(Modifier.height(6.dp))
                    InfoRow("Emergency Number", "112 (India)")
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberCyan.copy(alpha = 0.05f))
                            .border(1.dp, CyberBorder, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "TRACE operates entirely on-device. No personal data, sensor recordings or location " +
                                    "information is transmitted to any server without your explicit action.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            color = color,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.5.sp
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(detail, color = TextMuted, fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (granted) CyberEmerald.copy(alpha = 0.1f) else CyberCrimson.copy(alpha = 0.1f))
                .border(
                    1.dp,
                    if (granted) CyberEmerald.copy(alpha = 0.4f) else CyberCrimson.copy(alpha = 0.4f),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                if (granted) "ENABLED" else "DISABLED",
                color = if (granted) CyberEmerald else CyberCrimson,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SensorToggleRow(
    label: String,
    subLabel: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeColor: androidx.compose.ui.graphics.Color = CyberCyan
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subLabel, color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CyberBlack,
                checkedTrackColor = activeColor,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = CyberNavySurface
            )
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextMuted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
        Text(value, color = TextSecondary, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}
