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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.data.repository.BlackBoxRepository
import com.trace.blackbox.domain.model.EventCategory
import com.trace.blackbox.domain.model.SensorObservation
import com.trace.blackbox.presentation.components.ConfidenceMeter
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IncidentTimelineScreen(
    repository: BlackBoxRepository,
    incidentEventsOverride: List<SensorObservation>? = null,
    incidentTitle: String? = null
) {
    val scope = rememberCoroutineScope()
    var events by remember { mutableStateOf<List<SensorObservation>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf<String>("ALL") }
    val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    val loadEvents = {
        scope.launch {
            try {
                val list = if (incidentEventsOverride != null) {
                    incidentEventsOverride
                } else {
                    repository.getRecentEvents(150)
                }
                events = list
            } catch (e: Exception) {}
        }
    }

    LaunchedEffect(incidentEventsOverride) {
        if (incidentEventsOverride != null) {
            events = incidentEventsOverride
        } else {
            while (isActive) {
                loadEvents()
                delay(3000L)
            }
        }
    }

    val categories = listOf("ALL", "IMPACT", "INACTIVITY", "MOVEMENT", "LOCATION", "EMERGENCY")

    val filteredEvents = remember(events, selectedCategory) {
        if (selectedCategory == "ALL") events
        else events.filter { it.category.name.equals(selectedCategory, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(16.dp)
    ) {
        // Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = incidentTitle ?: "INCIDENT TIMELINE",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "${filteredEvents.size} verified events in buffer",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = { loadEvents() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = CyberCyan
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Category Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(categories) { cat ->
                val isSelected = selectedCategory == cat
                val chipColor = if (isSelected) CyberCyan else CyberBorder
                val chipText = if (isSelected) CyberBlack else TextSecondary

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) CyberCyan else CyberNavySurface)
                        .border(1.dp, chipColor, RoundedCornerShape(16.dp))
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = cat,
                        color = chipText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (filteredEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No events in current buffer window",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Sensors will populate events as motion occurs, or run Simulator Lab.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredEvents, key = { it.id.toString() + "_" + it.timestamp }) { item ->
                    TimelineItemCard(item, timeFormat)
                }
            }
        }
    }
}

@Composable
private fun TimelineItemCard(
    event: SensorObservation,
    timeFormat: SimpleDateFormat
) {
    val categoryColor = when (event.category) {
        EventCategory.IMPACT -> CyberCrimson
        EventCategory.INACTIVITY -> CyberAmber
        EventCategory.EMERGENCY -> CyberCrimson
        EventCategory.LOCATION -> CyberEmerald
        EventCategory.MOVEMENT -> ElectricBlue
        EventCategory.CONNECTIVITY -> CyberCyan
    }

    TraceCard(
        borderColor = if (event.category == EventCategory.IMPACT || event.category == EventCategory.EMERGENCY) CyberCrimson.copy(alpha = 0.5f) else CyberBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(categoryColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = event.type.name,
                    color = categoryColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                if (event.isSimulated) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(CyberAmber.copy(alpha = 0.2f))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "SIMULATED",
                            color = CyberAmber,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Text(
                text = timeFormat.format(Date(event.timestamp)),
                color = TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Underlying observation vs inferred event
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (event.isObservation) "OBSERVATION • ${event.source}" else "INFERRED EVENT • ${event.source}",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Mag: ${String.format("%.2f", event.magnitude)} m/s²",
                color = TextPrimary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        if (event.detail.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = event.detail,
                color = TextPrimary,
                fontSize = 12.sp
            )
        }

        // Location coordinates if present
        if (event.latitude != null && event.longitude != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = CyberEmerald,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${String.format("%.5f", event.latitude)}, ${String.format("%.5f", event.longitude)}",
                    color = CyberEmerald,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Confidence meter if inferred or impact
        if (!event.isObservation || event.confidence < 1.0f) {
            Spacer(modifier = Modifier.height(8.dp))
            ConfidenceMeter(score = event.confidence)
        }

        // SHA-256 fingerprint fragment
        if (event.sha256Hash.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SHA-256: ${event.sha256Hash.take(16)}...",
                color = TextMuted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

