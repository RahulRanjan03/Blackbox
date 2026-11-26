package com.trace.blackbox.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.data.repository.BlackBoxRepository
import com.trace.blackbox.emergency.EmergencyManager
import com.trace.blackbox.location.LocationTracker
import com.trace.blackbox.presentation.components.MetricTile
import com.trace.blackbox.presentation.components.RollingWaveform
import com.trace.blackbox.presentation.components.StatusPill
import com.trace.blackbox.presentation.components.TraceCard
import com.trace.blackbox.presentation.theme.CyberAmber
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.CyberBorder
import com.trace.blackbox.presentation.theme.CyberCrimson
import com.trace.blackbox.presentation.theme.CyberCrimsonGlow
import com.trace.blackbox.presentation.theme.CyberCyan
import com.trace.blackbox.presentation.theme.CyberEmerald
import com.trace.blackbox.presentation.theme.CyberNavyCard
import com.trace.blackbox.presentation.theme.CyberNavySurface
import com.trace.blackbox.presentation.theme.ElectricBlue
import com.trace.blackbox.presentation.theme.TextMuted
import com.trace.blackbox.presentation.theme.TextPrimary
import com.trace.blackbox.presentation.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    repository: BlackBoxRepository,
    emergencyManager: EmergencyManager,
    locationTracker: LocationTracker,
    onNavigate: (String) -> Unit,
    onToggleMonitoring: () -> Unit
) {
    val status by repository.currentStatus.collectAsState(initial = com.trace.blackbox.domain.model.BlackBoxStatus())
    val location by locationTracker.currentLocation.collectAsState()

    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberNavySurface)
                        .border(1.dp, CyberCyan, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "TRACE",
                        color = CyberCyan,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "BLACK BOX SENTINEL",
                        color = TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            StatusPill(
                label = if (status.isMonitoring) "PROTECTION ARMED" else "MONITORING PAUSED",
                isActive = status.isMonitoring
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Large Cyber Emergency SOS Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(CyberCrimson.copy(alpha = 0.08f))
                .border(1.5.dp, CyberCrimson.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "EMERGENCY OVERRIDE",
                    color = CyberCrimson,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(CyberCrimson)
                        .border(4.dp, CyberCrimsonGlow, CircleShape)
                        .clickable {
                            emergencyManager.triggerEmergencyCountdown("Manual SOS Button Press")
                            onNavigate("EMERGENCY")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "SOS",
                            tint = CyberBlack,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "SOS",
                            color = CyberBlack,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Tap to initiate 10s safety countdown & freeze 60-min evidence",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Rolling 60-Minute Waveform Visualizer Card
        TraceCard(
            modifier = Modifier.clickable { onNavigate("BLACK_BOX") }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ROLLING 60-MIN BUFFER",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(
                    text = "${status.eventCountIn60Min} EVENTS",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Animated Waveform
            RollingWaveform(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                isMonitoring = status.isMonitoring
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "WINDOW: 60 MIN ROLLING",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "LAST: ${status.lastEventSummary}",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Metric Grid (2x2)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                label = "GPS Fix",
                value = if (location != null) "LOCKED" else "NO FIX",
                subValue = if (location != null) {
                    "${String.format("%.4f", location!!.latitude)}, ${String.format("%.4f", location!!.longitude)}"
                } else "Awaiting location",
                icon = Icons.Default.LocationOn,
                accentColor = if (location != null) CyberEmerald else CyberCrimson,
                modifier = Modifier.weight(1f)
            )

            MetricTile(
                label = "Battery",
                value = "${status.batteryPercent}%",
                subValue = if (status.isCharging) "Charging" else "Discharging",
                icon = Icons.Default.BatteryChargingFull,
                accentColor = if (status.batteryPercent > 20) CyberCyan else CyberCrimson,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricTile(
                label = "Local Vault",
                value = "${(status.storageSizeBytes / 1024)} KB",
                subValue = "Encrypted SQLite",
                icon = Icons.Default.Storage,
                accentColor = ElectricBlue,
                modifier = Modifier.weight(1f)
            )

            MetricTile(
                label = "Detection",
                value = "RULE-FUSION",
                subValue = "Multi-signal (Fall/Crash)",
                icon = Icons.Default.Security,
                accentColor = CyberCyan,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Quick Action Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberNavySurface)
                    .border(1.dp, CyberBorder, RoundedCornerShape(12.dp))
                    .clickable { onToggleMonitoring() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (status.isMonitoring) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (status.isMonitoring) CyberAmber else CyberEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (status.isMonitoring) "PAUSE SENSORS" else "RESUME SENSORS",
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CyberNavySurface)
                    .border(1.dp, CyberBorder, RoundedCornerShape(12.dp))
                    .clickable { onNavigate("DEMO_SIMULATION") }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = null,
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SIMULATOR LAB",
                        color = CyberCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

