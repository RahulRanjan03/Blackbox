package com.trace.blackbox.presentation.screens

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
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.di.AppContainer
import com.trace.blackbox.presentation.components.StatusPill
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

@Composable
fun SafetyHubScreen(
    container: AppContainer,
    onNavigateToJourney: () -> Unit,
    onNavigateToMedicalId: () -> Unit,
    onNavigateToContacts: () -> Unit,
    onNavigateToVault: () -> Unit
) {
    val safetyRepo = container.safetyRepository

    var activeJourney by remember { mutableStateOf<com.trace.blackbox.domain.model.Journey?>(null) }
    var medicalId by remember { mutableStateOf<com.trace.blackbox.domain.model.MedicalId?>(null) }
    var contacts by remember { mutableStateOf<List<com.trace.blackbox.domain.model.TrustedContact>>(emptyList()) }

    LaunchedEffect(Unit) {
        val journey = safetyRepo.getJourney()
        activeJourney = if (journey.isActive) journey else null
        medicalId = safetyRepo.getMedicalId().takeIf { it.fullName.isNotBlank() }
        contacts = safetyRepo.getTrustedContacts()
    }

    // Refresh on dbChanges
    val dbChanges by container.dbHelper.dbChanges.collectAsState(initial = "")
    LaunchedEffect(dbChanges) {
        if (dbChanges.isNotEmpty()) {
            val journey = safetyRepo.getJourney()
            activeJourney = if (journey.isActive) journey else null
            medicalId = safetyRepo.getMedicalId().takeIf { it.fullName.isNotBlank() }
            contacts = safetyRepo.getTrustedContacts()
        }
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
                Text(
                    text = "SAFETY HUB",
                    color = CyberCyan,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "Emergency resources & protection status",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Overall Safety Status
            item {
                val contactCount = contacts.size
                val hasEmergencyContact = contacts.any { it.notifyOnSos }
                val hasMedicalId = medicalId != null
                val hasActiveJourney = activeJourney != null

                val readinessScore = listOf(hasEmergencyContact, hasMedicalId).count { it }
                val readinessLabel = when (readinessScore) {
                    2 -> "FULLY CONFIGURED"
                    1 -> "PARTIALLY CONFIGURED"
                    else -> "SETUP NEEDED"
                }
                val readinessColor = when (readinessScore) {
                    2 -> CyberEmerald
                    1 -> CyberAmber
                    else -> CyberCrimson
                }

                TraceCard(borderColor = readinessColor.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "SAFETY READINESS",
                                color = TextMuted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = readinessLabel,
                                color = readinessColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        StatusPill(
                            label = if (hasActiveJourney) "JOURNEY ACTIVE" else "NO JOURNEY",
                            isActive = hasActiveJourney,
                            color = if (hasActiveJourney) CyberCyan else TextMuted
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReadinessChip("SOS Contact", hasEmergencyContact, Modifier.weight(1f))
                        ReadinessChip("Medical ID", hasMedicalId, Modifier.weight(1f))
                        ReadinessChip("${contactCount}x Contacts", contactCount > 0, Modifier.weight(1f))
                    }
                }
            }

            // Active Journey Quick Status
            item {
                val journey = activeJourney
                if (journey != null) {
                    TraceCard(borderColor = CyberCyan.copy(alpha = 0.4f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ACTIVE JOURNEY", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                Text(journey.destination.ifEmpty { "Active Journey" }, color = CyberCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                if (journey.etaTimestamp > 0L) {
                                    val etaStr = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(journey.etaTimestamp))
                                    Text("ETA: $etaStr", color = TextSecondary, fontSize = 11.sp)
                                }
                            }
                            Text(
                                text = "→ DETAILS",
                                color = CyberCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onNavigateToJourney() }
                            )
                        }
                    }
                }
            }

            // Safety Modules Grid
            item {
                Text(
                    text = "SAFETY MODULES",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SafetyModuleCard(
                        icon = Icons.Default.MyLocation,
                        title = "Journey Safety",
                        subtitle = if (activeJourney != null) "Journey active → ${activeJourney?.destination?.ifEmpty { "In Transit" } ?: "In Transit"}" else "Start a monitored journey",
                        statusLabel = if (activeJourney != null) "ACTIVE" else "IDLE",
                        statusColor = if (activeJourney != null) CyberCyan else TextMuted,
                        accentColor = CyberCyan,
                        onClick = onNavigateToJourney
                    )
                    SafetyModuleCard(
                        icon = Icons.Default.LocalHospital,
                        title = "Medical ID",
                        subtitle = if (medicalId != null) "Blood group, allergies & medications configured" else "Add emergency medical information",
                        statusLabel = if (medicalId != null) "SET" else "EMPTY",
                        statusColor = if (medicalId != null) CyberEmerald else CyberAmber,
                        accentColor = CyberCrimson,
                        onClick = onNavigateToMedicalId
                    )
                    SafetyModuleCard(
                        icon = Icons.Default.ContactPhone,
                        title = "Trusted Contacts",
                        subtitle = "${contacts.size} contact${if (contacts.size == 1) "" else "s"} — ${contacts.count { it.notifyOnSos }} configured for SOS",
                        statusLabel = if (contacts.isNotEmpty()) "${contacts.size} SET" else "NONE",
                        statusColor = if (contacts.isNotEmpty()) CyberEmerald else CyberCrimson,
                        accentColor = ElectricBlue,
                        onClick = onNavigateToContacts
                    )
                    SafetyModuleCard(
                        icon = Icons.Default.FolderOpen,
                        title = "Evidence Vault",
                        subtitle = "Frozen incident recordings with encrypted storage",
                        statusLabel = "VAULT",
                        statusColor = CyberCyan,
                        accentColor = CyberAmber,
                        onClick = onNavigateToVault
                    )
                }
            }

            // Emergency Reference
            item {
                TraceCard(borderColor = CyberCrimson.copy(alpha = 0.3f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = CyberCrimson, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("INDIA EMERGENCY SERVICES", color = TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Spacer(Modifier.height(2.dp))
                            Text("112 — National Emergency Number", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("100 Police  |  101 Fire  |  102 Ambulance", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun ReadinessChip(label: String, isOk: Boolean, modifier: Modifier = Modifier) {
    val color = if (isOk) CyberEmerald else CyberCrimson
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${if (isOk) "✓" else "✗"} $label",
            color = color,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SafetyModuleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    statusLabel: String,
    statusColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CyberNavyCard)
            .border(1.dp, CyberBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(1.dp, accentColor.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.1f))
                        .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(statusLabel, color = statusColor, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                Text("→", color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
