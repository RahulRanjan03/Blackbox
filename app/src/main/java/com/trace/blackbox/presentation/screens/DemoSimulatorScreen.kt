package com.trace.blackbox.presentation.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CarCrash
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.SportsHandball
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trace.blackbox.di.AppContainer
import com.trace.blackbox.emergency.DemoSimulator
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SimLogEntry(
    val timestamp: String,
    val message: String,
    val level: LogLevel
)

enum class LogLevel { INFO, WARN, ERROR, SUCCESS }

@Composable
fun DemoSimulatorScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val simulator = container.demoSimulator

    val isRunning by simulator.isRunning.collectAsState()
    val currentScenario by simulator.currentScenario.collectAsState()

    val logEntries = remember { mutableStateListOf<SimLogEntry>() }
    val listState = rememberLazyListState()

    var selectedScenario by remember { mutableStateOf<DemoSimulator.Scenario?>(null) }

    val sdf = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }

    fun addLog(message: String, level: LogLevel = LogLevel.INFO) {
        logEntries.add(SimLogEntry(sdf.format(Date()), message, level))
        scope.launch { listState.animateScrollToItem(logEntries.size - 1) }
    }

    // Pulse animation for running indicator
    val infiniteTransition = rememberInfiniteTransition(label = "runPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CyberNavySurface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = CyberCyan)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SIMULATOR LAB",
                    color = CyberCyan,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp
                )
                Text(
                    text = "⚠ DEMO MODE — NO REAL DATA",
                    color = CyberAmber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
            }
            if (isRunning) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(CyberCrimson.copy(alpha = 0.15f))
                        .border(1.dp, CyberCrimson.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CyberCrimson.copy(alpha = pulseAlpha))
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "RUNNING",
                            color = CyberCrimson,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Warning Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberAmber.copy(alpha = 0.08f))
                        .border(1.dp, CyberAmber.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = CyberAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Simulated events are clearly tagged as DEMO and are never mixed with real evidence. " +
                                    "Emergency triggers in demo mode show a countdown but do not send real alerts.",
                            color = CyberAmber,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Scenario Selector
            item {
                Text(
                    text = "SELECT SCENARIO",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScenarioCard(
                        icon = Icons.Default.DirectionsWalk,
                        title = "Normal Walking",
                        description = "Simulates 60 seconds of walking cadence with mild accelerometer variation.",
                        scenario = DemoSimulator.Scenario.WALKING,
                        accentColor = CyberEmerald,
                        isSelected = selectedScenario == DemoSimulator.Scenario.WALKING,
                        isRunning = isRunning && currentScenario == DemoSimulator.Scenario.WALKING,
                        onSelect = { selectedScenario = DemoSimulator.Scenario.WALKING }
                    )
                    ScenarioCard(
                        icon = Icons.Default.BugReport,
                        title = "Vehicle Transit",
                        description = "Simulates road vibration, speed changes and GPS movement patterns.",
                        scenario = DemoSimulator.Scenario.VEHICLE_TRANSIT,
                        accentColor = ElectricBlue,
                        isSelected = selectedScenario == DemoSimulator.Scenario.VEHICLE_TRANSIT,
                        isRunning = isRunning && currentScenario == DemoSimulator.Scenario.VEHICLE_TRANSIT,
                        onSelect = { selectedScenario = DemoSimulator.Scenario.VEHICLE_TRANSIT }
                    )
                    ScenarioCard(
                        icon = Icons.Default.CarCrash,
                        title = "Severe Impact / Crash",
                        description = "Simulates sudden high-G impact spike followed by inactivity — triggers emergency detection.",
                        scenario = DemoSimulator.Scenario.SEVERE_CRASH,
                        accentColor = CyberCrimson,
                        isSelected = selectedScenario == DemoSimulator.Scenario.SEVERE_CRASH,
                        isRunning = isRunning && currentScenario == DemoSimulator.Scenario.SEVERE_CRASH,
                        onSelect = { selectedScenario = DemoSimulator.Scenario.SEVERE_CRASH }
                    )
                    ScenarioCard(
                        icon = Icons.Default.SportsHandball,
                        title = "Slip & Fall",
                        description = "Simulates sudden orientation change and impact, triggering fall detection.",
                        scenario = DemoSimulator.Scenario.SLIP_AND_FALL,
                        accentColor = CyberAmber,
                        isSelected = selectedScenario == DemoSimulator.Scenario.SLIP_AND_FALL,
                        isRunning = isRunning && currentScenario == DemoSimulator.Scenario.SLIP_AND_FALL,
                        onSelect = { selectedScenario = DemoSimulator.Scenario.SLIP_AND_FALL }
                    )
                }
            }

            // Control Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyberButton(
                        text = if (isRunning) "RUNNING…" else "RUN SCENARIO",
                        onClick = {
                            val scenario = selectedScenario
                            if (scenario == null) {
                                Toast.makeText(context, "Select a scenario first", Toast.LENGTH_SHORT).show()
                                return@CyberButton
                            }
                            if (isRunning) {
                                Toast.makeText(context, "Scenario already running", Toast.LENGTH_SHORT).show()
                                return@CyberButton
                            }
                            addLog("Starting scenario: ${scenario.name}", LogLevel.INFO)
                            scope.launch {
                                simulator.runScenario(
                                    scenario = scenario,
                                    onProgress = { msg -> addLog(msg, LogLevel.INFO) },
                                    onComplete = { addLog("Scenario complete: ${scenario.name}", LogLevel.SUCCESS) },
                                    onError = { err -> addLog("ERROR: $err", LogLevel.ERROR) }
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isRunning && selectedScenario != null
                    )
                    CyberButton(
                        text = "STOP",
                        onClick = {
                            simulator.stopScenario()
                            addLog("Scenario stopped by user", LogLevel.WARN)
                        },
                        isDanger = true,
                        modifier = Modifier.weight(0.5f),
                        enabled = isRunning
                    )
                }
            }

            // Log Panel
            item {
                TraceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SIMULATION LOG",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "${logEntries.size} events",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyberBlack)
                            .border(1.dp, CyberBorder, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        if (logEntries.isEmpty()) {
                            Text(
                                text = "// no events yet — run a scenario",
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            LazyColumn(state = listState) {
                                items(logEntries) { entry ->
                                    val color = when (entry.level) {
                                        LogLevel.INFO -> TextSecondary
                                        LogLevel.WARN -> CyberAmber
                                        LogLevel.ERROR -> CyberCrimson
                                        LogLevel.SUCCESS -> CyberEmerald
                                    }
                                    Text(
                                        text = "[${entry.timestamp}] ${entry.message}",
                                        color = color,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 15.sp,
                                        modifier = Modifier.padding(vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CyberButton(
                        text = "CLEAR LOG",
                        onClick = { logEntries.clear() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = logEntries.isNotEmpty()
                    )
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun ScenarioCard(
    icon: ImageVector,
    title: String,
    description: String,
    scenario: DemoSimulator.Scenario,
    accentColor: Color,
    isSelected: Boolean,
    isRunning: Boolean,
    onSelect: () -> Unit
) {
    val borderColor = if (isSelected) accentColor else CyberBorder
    val bgColor = if (isSelected) accentColor.copy(alpha = 0.08f) else CyberNavyCard

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor.copy(alpha = if (isSelected) 0.7f else 0.3f), RoundedCornerShape(12.dp))
            .then(if (!isRunning) Modifier.clickable(onClick = onSelect) else Modifier)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f))
                    .border(1.dp, accentColor.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        color = if (isSelected) accentColor else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (isRunning) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("ACTIVE", color = accentColor, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(text = description, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Spacer(Modifier.width(10.dp))
            // Radio indicator
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) accentColor else Color.Transparent)
                    .border(2.dp, if (isSelected) accentColor else CyberBorder, CircleShape)
            )
        }
    }
}

