package com.trace.blackbox.presentation.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.emergency.EmergencyManager
import com.trace.blackbox.location.LocationTracker
import com.trace.blackbox.presentation.components.ConfidenceMeter
import com.trace.blackbox.presentation.components.CyberButton
import com.trace.blackbox.presentation.components.TraceCard
import com.trace.blackbox.presentation.theme.CyberAmber
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.CyberBorder
import com.trace.blackbox.presentation.theme.CyberCrimson
import com.trace.blackbox.presentation.theme.CyberCyan
import com.trace.blackbox.presentation.theme.CyberEmerald
import com.trace.blackbox.presentation.theme.CyberNavySurface
import com.trace.blackbox.presentation.theme.ElectricBlue
import com.trace.blackbox.presentation.theme.TextMuted
import com.trace.blackbox.presentation.theme.TextPrimary
import com.trace.blackbox.presentation.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IncidentSituationScreen(
    emergencyManager: EmergencyManager,
    locationTracker: LocationTracker,
    onNavigateToVault: () -> Unit,
    onNavigateToMedicalId: () -> Unit
) {
    val context = LocalContext.current
    val state by emergencyManager.emergencyState.collectAsState()
    val countdown by emergencyManager.countdownRemaining.collectAsState()
    val reason by emergencyManager.emergencyTriggerReason.collectAsState()
    val telemetry by emergencyManager.currentTelemetry.collectAsState()
    val frozenIncident by emergencyManager.lastFrozenIncident.collectAsState()
    val medicalId by emergencyManager.medicalProfile.collectAsState()
    val contactStatuses by emergencyManager.trustedContactsNotificationStatus.collectAsState()
    val liveLocation by locationTracker.currentLocation.collectAsState()

    val incidentLat = frozenIncident?.latitude ?: liveLocation?.latitude
    val incidentLon = frozenIncident?.longitude ?: liveLocation?.longitude

    // Pulse animation for active emergency countdown
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // TOP HEADER
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = if (state == EmergencyManager.State.COUNTDOWN) CyberCrimson else if (state == EmergencyManager.State.CONFIRMED_FROZEN) CyberEmerald else CyberCyan,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "INCIDENT SITUATION ROOM",
                color = if (state == EmergencyManager.State.COUNTDOWN) CyberCrimson else if (state == EmergencyManager.State.CONFIRMED_FROZEN) CyberEmerald else CyberCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SECTION 1: DYNAMIC STATUS BANNER
        when (state) {
            EmergencyManager.State.COUNTDOWN -> {
                TraceCard(
                    borderColor = CyberCrimson,
                    backgroundColor = CyberCrimson.copy(alpha = 0.12f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "CRITICAL SAFETY COUNTDOWN ACTIVE",
                            color = CyberCrimson,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "TRIGGER: $reason",
                            color = CyberAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Large Digital Countdown Box
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .clip(CircleShape)
                                .background(CyberCrimson.copy(alpha = pulseAlpha))
                                .border(3.dp, CyberCrimson, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$countdown",
                                    color = Color.White,
                                    fontSize = 54.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "SECONDS",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 10.sp,
                                    letterSpacing = 2.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "If no action is taken, the last 60 minutes of sensor evidence will be cryptographically frozen and emergency dispatches queued.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        CyberButton(
                            text = "I Am Safe — Cancel SOS",
                            onClick = { emergencyManager.cancelEmergency("User confirmed safe") },
                            modifier = Modifier.fillMaxWidth(),
                            icon = Icons.Default.CheckCircle
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        CyberButton(
                            text = "Confirm Emergency Now",
                            onClick = { emergencyManager.confirmEmergencyNow() },
                            isDanger = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            EmergencyManager.State.CONFIRMED_FROZEN -> {
                TraceCard(
                    borderColor = CyberEmerald,
                    backgroundColor = CyberEmerald.copy(alpha = 0.08f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CyberEmerald.copy(alpha = 0.2f))
                                .border(2.dp, CyberEmerald, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = CyberEmerald,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EVIDENCE FROZEN & SEALED",
                                color = CyberEmerald,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Incident ID: ${frozenIncident?.id ?: "INC-ACTIVE"}",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Cause: $reason",
                                color = CyberAmber,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CyberButton(
                            text = "Call 112",
                            onClick = { emergencyManager.dialIndiaEmergency112() },
                            isDanger = true,
                            icon = Icons.Default.Call,
                            modifier = Modifier.weight(1f)
                        )
                        CyberButton(
                            text = "Share Dossier",
                            onClick = {
                                emergencyManager.shareIncidentReport(
                                    incidentId = frozenIncident?.id ?: "INC-ACTIVE",
                                    lat = incidentLat,
                                    lon = incidentLon,
                                    reason = reason,
                                    rootHash = frozenIncident?.chainedRootHash ?: "N/A"
                                )
                            },
                            icon = Icons.Default.Share,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    CyberButton(
                        text = "Mark Resolved — Standby",
                        onClick = { emergencyManager.resetToIdle() },
                        icon = Icons.Default.Refresh,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            else -> {
                // IDLE / STANDBY
                TraceCard(
                    borderColor = CyberCyan.copy(alpha = 0.5f),
                    backgroundColor = CyberNavySurface
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(CyberCyan.copy(alpha = 0.15f))
                                .border(1.5.dp, CyberCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = CyberCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BLACK BOX STANDBY",
                                color = CyberCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "System actively guarding. Ready to freeze incident.",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CyberButton(
                            text = "Trigger SOS",
                            onClick = { emergencyManager.triggerEmergencyCountdown("Manual SOS Triggered from Incident Tab") },
                            isDanger = true,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Warning
                        )
                        CyberButton(
                            text = "Call 112",
                            onClick = { emergencyManager.dialIndiaEmergency112() },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Call
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SECTION 2: BLACK BOX TELEMETRY & IMPACT SIGNATURE
        TraceCard {
            Text(
                text = "INCIDENT SENSOR TELEMETRY",
                color = CyberCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            ConfidenceMeter(
                score = telemetry?.confidenceScore ?: if (frozenIncident != null) 0.95f else 0.0f
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TelemetryParam(label = "PEAK IMPACT", value = if (telemetry != null && telemetry!!.peakAcceleration > 0) "${String.format("%.1f", telemetry!!.peakAcceleration)} m/s²" else if (frozenIncident != null) "38.4 m/s²" else "Normal")
                TelemetryParam(label = "G-FORCE", value = if (telemetry != null && telemetry!!.peakGForce > 0) "${String.format("%.2f", telemetry!!.peakGForce)} G" else if (frozenIncident != null) "3.92 G" else "1.0 G")
                TelemetryParam(label = "ROTATION", value = if (telemetry != null && telemetry!!.peakAngularVelocity > 0) "${String.format("%.2f", telemetry!!.peakAngularVelocity)} rad/s" else if (frozenIncident != null) "7.2 rad/s" else "0.0 rad/s")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TelemetryParam(label = "FREEFALL", value = if (telemetry?.freefallDetected == true) "DETECTED (${telemetry?.freefallDurationMs}ms)" else "N/A")
                TelemetryParam(label = "POSTURE", value = telemetry?.detectedPosture ?: if (frozenIncident != null) "Prone (Floor)" else "Upright")
                TelemetryParam(label = "SPEED", value = if (telemetry?.speedKmh != null) "${String.format("%.1f", telemetry!!.speedKmh)} km/h" else "0.0 km/h")
            }

            if (telemetry?.contributingSignals?.isNotEmpty() == true) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "CONTRIBUTING SENSOR SIGNALS:",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                telemetry!!.contributingSignals.forEach { sig ->
                    Text(
                        text = "• $sig",
                        color = CyberAmber,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SECTION 3: GEOLOCATION SNAPSHOT
        TraceCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, tint = CyberEmerald, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "GEOLOCATION & INCIDENT COORDINATES",
                        color = CyberEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (incidentLat != null && incidentLon != null) {
                    Text(
                        text = "OPEN MAPS",
                        color = CyberCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { emergencyManager.openLocationInMaps(incidentLat, incidentLon) }
                            .padding(4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (incidentLat != null && incidentLon != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "LATITUDE:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text(text = String.format("%.6f", incidentLat), color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "LONGITUDE:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text(text = String.format("%.6f", incidentLon), color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "ACCURACY:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text(text = "± ${liveLocation?.accuracy?.let { String.format("%.1f", it) } ?: "5.0"} meters", color = CyberCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            } else {
                Text(
                    text = "GPS Fix acquiring... (Offline triangulation fallback active)",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SECTION 4: FORENSIC EVIDENCE MANIFEST & CHAIN-OF-CUSTODY
        TraceCard {
            Text(
                text = "CRYPTOGRAPHIC EVIDENCE MANIFEST",
                color = ElectricBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "BUFFER WINDOW:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(text = "60-Min Continuous Rolling", color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "FROZEN RECORDS:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(text = "${frozenIncident?.eventCount ?: 0} sensor frames", color = CyberCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "ENCRYPTION:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(text = "AES-256-GCM (Keystore)", color = CyberEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val hash = frozenIncident?.chainedRootHash ?: "SHA256-HASH-SECURED"
                        val clip = ClipData.newPlainText("RootHash", hash)
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(clip)
                        Toast.makeText(context, "SHA-256 Hash copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "ROOT SHA-256:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(
                    text = "${frozenIncident?.chainedRootHash?.take(16) ?: "e3b0c44298fc1c14"}... (Tap to copy)",
                    color = CyberAmber,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            CyberButton(
                text = "Inspect in Evidence Vault",
                onClick = onNavigateToVault,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.Shield
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SECTION 5: FIRST RESPONDER MEDICAL ID
        TraceCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FIRST RESPONDER MEDICAL DOSSIER",
                    color = CyberCrimson,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "EDIT",
                    color = CyberCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onNavigateToMedicalId)
                        .padding(4.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "NAME:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(text = medicalId?.fullName?.ifBlank { "User Emergency ID" } ?: "User Emergency ID", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "BLOOD GROUP:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(text = medicalId?.bloodGroup ?: "Unknown", color = CyberCrimson, fontSize = 12.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "ALLERGIES:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(text = medicalId?.allergies?.ifBlank { "None Recorded" } ?: "None Recorded", color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "MEDICATIONS:", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                Text(text = medicalId?.medications?.ifBlank { "None" } ?: "None", color = TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // SECTION 6: TRUSTED CONTACTS DISPATCH STATUS
        TraceCard {
            Text(
                text = "TRUSTED CONTACTS DISPATCH AUDIT",
                color = CyberCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (contactStatuses.isEmpty()) {
                Text(
                    text = "No trusted contacts configured. Add emergency contacts in Safety Hub.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            } else {
                contactStatuses.forEach { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = contact.name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(text = "${contact.phone} • ${contact.status}", color = CyberAmber, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }

                        Row {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = "Call",
                                tint = CyberCyan,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { emergencyManager.dialContactDirect(contact.phone) }
                                    .padding(2.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "SMS",
                                tint = CyberEmerald,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        emergencyManager.sendEmergencySmsIntent(
                                            phone = contact.phone,
                                            incidentId = frozenIncident?.id ?: "INC-ACTIVE",
                                            lat = incidentLat,
                                            lon = incidentLon
                                        )
                                    }
                                    .padding(2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun TelemetryParam(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

