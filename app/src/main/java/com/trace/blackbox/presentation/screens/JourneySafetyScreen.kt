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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.data.repository.SafetyRepository
import com.trace.blackbox.domain.model.Journey
import com.trace.blackbox.domain.model.TrustedContact
import com.trace.blackbox.presentation.components.CyberButton
import com.trace.blackbox.presentation.components.TraceCard
import com.trace.blackbox.presentation.theme.CyberAmber
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.CyberBorder
import com.trace.blackbox.presentation.theme.CyberCrimson
import com.trace.blackbox.presentation.theme.CyberCyan
import com.trace.blackbox.presentation.theme.CyberEmerald
import com.trace.blackbox.presentation.theme.CyberNavySurface
import com.trace.blackbox.presentation.theme.TextMuted
import com.trace.blackbox.presentation.theme.TextPrimary
import com.trace.blackbox.presentation.theme.TextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JourneySafetyScreen(
    safetyRepository: SafetyRepository
) {
    val scope = rememberCoroutineScope()
    var journey by remember { mutableStateOf(Journey()) }
    var contacts by remember { mutableStateOf<List<TrustedContact>>(emptyList()) }

    var destInput by remember { mutableStateOf("") }
    var durationMinutesInput by remember { mutableStateOf("30") }
    var intervalMinutesInput by remember { mutableStateOf("15") }

    val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    val refresh = {
        scope.launch {
            journey = safetyRepository.getJourney()
            contacts = safetyRepository.getTrustedContacts()
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "JOURNEY SENTINEL",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "Active Trip Tracking & Check-in Alarms",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (journey.isActive) CyberEmerald.copy(alpha = 0.15f) else CyberNavySurface)
                    .border(1.dp, if (journey.isActive) CyberEmerald else CyberBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (journey.isActive) "TRIP ACTIVE" else "STANDBY",
                    color = if (journey.isActive) CyberEmerald else TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (journey.isActive) {
            // Active Journey Card
            TraceCard(
                borderColor = if (journey.isOverdue) CyberCrimson else CyberCyan
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = null,
                            tint = if (journey.isOverdue) CyberCrimson else CyberCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = journey.destination.ifBlank { "Unspecified Destination" },
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (journey.isOverdue) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberCrimson.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "OVERDUE",
                                color = CyberCrimson,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(text = "EXPECTED ARRIVAL (ETA)", color = TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text(text = timeFormat.format(Date(journey.etaTimestamp)), color = CyberCyan, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(text = "CHECK-IN INTERVAL", color = TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text(text = "Every ${journey.checkInIntervalMinutes} mins", color = TextPrimary, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val lastCheckInText = if (journey.lastCheckInTimestamp > 0) {
                    "Last checked in at ${timeFormat.format(Date(journey.lastCheckInTimestamp))}"
                } else "No check-in yet"
                Text(text = lastCheckInText, color = TextSecondary, fontSize = 11.sp)

                Spacer(modifier = Modifier.height(18.dp))

                CyberButton(
                    text = "I Am Safe — Check In Now",
                    onClick = {
                        scope.launch {
                            safetyRepository.checkInJourney()
                            refresh()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.CheckCircle
                )

                Spacer(modifier = Modifier.height(10.dp))

                CyberButton(
                    text = "Complete & Stop Journey",
                    onClick = {
                        scope.launch {
                            safetyRepository.stopJourney()
                            refresh()
                        }
                    },
                    isDanger = true,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.Stop
                )
            }
        } else {
            // Configure & Start New Journey Card
            TraceCard {
                Text(
                    text = "START NEW SAFE JOURNEY",
                    color = CyberCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = destInput,
                    onValueChange = { destInput = it },
                    label = { Text("Destination Address / Place", color = TextMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = CyberBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = durationMinutesInput,
                        onValueChange = { durationMinutesInput = it },
                        label = { Text("Est. Trip Mins", color = TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = intervalMinutesInput,
                        onValueChange = { intervalMinutesInput = it },
                        label = { Text("Check-In Every Mins", color = TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = CyberBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                CyberButton(
                    text = "Start Monitored Journey",
                    onClick = {
                        val duration = durationMinutesInput.toIntOrNull() ?: 30
                        val interval = intervalMinutesInput.toIntOrNull() ?: 15
                        val eta = System.currentTimeMillis() + (duration * 60 * 1000L)
                        val contactPhones = contacts.filter { it.notifyOnJourney }.joinToString(",") { it.phone }

                        scope.launch {
                            safetyRepository.startJourney(
                                destination = destInput.ifBlank { "Transit Destination" },
                                etaTimestamp = eta,
                                checkInIntervalMinutes = interval,
                                contactPhones = contactPhones
                            )
                            refresh()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.Navigation
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Trusted Contacts Assigned to Journey
        TraceCard {
            Text(
                text = "JOURNEY CONTACTS ESCALATION",
                color = CyberCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                fontFamily = FontFamily.Monospace
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Configured contacts will receive missed check-in and overdue escalation alerts only according to your privacy rules.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            val journeyContacts = contacts.filter { it.notifyOnJourney }
            if (journeyContacts.isEmpty()) {
                Text(
                    text = "No journey contacts selected. Configure contacts in Profile.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            } else {
                journeyContacts.forEach { c ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "${c.name} (${c.relationship})", color = TextPrimary, fontSize = 12.sp)
                        Text(text = c.phone, color = CyberCyan, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

