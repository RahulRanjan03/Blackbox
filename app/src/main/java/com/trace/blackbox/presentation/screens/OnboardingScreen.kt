package com.trace.blackbox.presentation.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.presentation.components.CyberButton
import com.trace.blackbox.presentation.components.TraceCard
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.CyberBorder
import com.trace.blackbox.presentation.theme.CyberCyan
import com.trace.blackbox.presentation.theme.CyberEmerald
import com.trace.blackbox.presentation.theme.CyberNavySurface
import com.trace.blackbox.presentation.theme.ElectricBlue
import com.trace.blackbox.presentation.theme.TextMuted
import com.trace.blackbox.presentation.theme.TextPrimary
import com.trace.blackbox.presentation.theme.TextSecondary

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    var step by remember { mutableStateOf(0) }
    var locationGranted by remember { mutableStateOf(false) }
    var notificationGranted by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationGranted = fine || coarse
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberNavySurface)
                        .border(1.dp, CyberCyan, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "TRACE",
                        color = CyberCyan,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "HUMAN DIGITAL BLACK BOX",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            when (step) {
                0 -> {
                    // Mission & Core Principles
                    Text(
                        text = "Zero-Knowledge Personal Safety Sentinel",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "TRACE functions as an aircraft flight recorder for your personal physical safety. It maintains a continuously updated 60-minute rolling buffer of phone sensor events locally on your device.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    PrincipleCard(
                        icon = Icons.Default.Shield,
                        title = "Rolling 60-Minute Retention",
                        desc = "Sensor events older than 60 minutes are automatically deleted during normal operation. No historical tracking."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PrincipleCard(
                        icon = Icons.Default.CheckCircle,
                        title = "Zero Audio or Mic Access",
                        desc = "TRACE never records raw audio or accesses your microphone. Privacy is architecturally guaranteed."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PrincipleCard(
                        icon = Icons.Default.Shield,
                        title = "Military-Grade Cryptography",
                        desc = "Frozen incident bundles are encrypted with AES-256-GCM and verified with SHA-256 hash chains."
                    )
                }

                1 -> {
                    // Contextual Permissions Step
                    Text(
                        text = "Contextual Safety Permissions",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "TRACE requests permissions transparently and contextually. You remain in complete control of what data is collected.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    PermissionRow(
                        icon = Icons.Default.Sensors,
                        title = "Motion & Inertial Sensors",
                        desc = "Hardware accelerometer & gyroscope to detect sudden falls, vehicle impacts and tumbling.",
                        status = "Always Permitted Locally",
                        actionText = "Configured",
                        isGranted = true,
                        onAction = {}
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    PermissionRow(
                        icon = Icons.Default.LocationOn,
                        title = "Location (GPS) Updates",
                        desc = "Records coordinates only when permitted so emergency services and trusted contacts can locate you.",
                        status = if (locationGranted) "Granted" else "Optional (Recommended)",
                        actionText = if (locationGranted) "Enabled" else "Allow GPS",
                        isGranted = locationGranted,
                        onAction = {
                            locationLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    PermissionRow(
                        icon = Icons.Default.Notifications,
                        title = "System Notifications",
                        desc = "Required to keep the continuous safety buffer active in background and trigger critical SOS alerts.",
                        status = if (notificationGranted) "Granted" else "Required for Protection",
                        actionText = if (notificationGranted) "Enabled" else "Enable Alerts",
                        isGranted = notificationGranted,
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                notificationGranted = true
                            }
                        }
                    )
                }
            }
        }

        // Bottom Actions
        Column {
            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Page Indicator Dots
                Row {
                    Box(
                        modifier = Modifier
                            .size(if (step == 0) 20.dp else 8.dp, 8.dp)
                            .clip(CircleShape)
                            .background(if (step == 0) CyberCyan else CyberBorder)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(if (step == 1) 20.dp else 8.dp, 8.dp)
                            .clip(CircleShape)
                            .background(if (step == 1) CyberCyan else CyberBorder)
                    )
                }

                if (step == 0) {
                    CyberButton(
                        text = "Next: Permissions",
                        onClick = { step = 1 },
                        modifier = Modifier.width(180.dp)
                    )
                } else {
                    CyberButton(
                        text = "Arm Protection",
                        onClick = onComplete,
                        modifier = Modifier.width(180.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrincipleCard(
    icon: ImageVector,
    title: String,
    desc: String
) {
    TraceCard {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CyberCyan,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = desc,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    desc: String,
    status: String,
    actionText: String,
    isGranted: Boolean,
    onAction: () -> Unit
) {
    TraceCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isGranted) CyberEmerald else CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = status,
                    color = if (isGranted) CyberEmerald else TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = desc,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
            if (!isGranted) {
                Spacer(modifier = Modifier.height(10.dp))
                CyberButton(
                    text = actionText,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                )
            }
        }
    }
}

