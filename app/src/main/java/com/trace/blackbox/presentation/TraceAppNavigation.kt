package com.trace.blackbox.presentation

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.trace.blackbox.di.AppContainer
import com.trace.blackbox.emergency.EmergencyManager
import com.trace.blackbox.monitoring.TraceMonitoringService
import com.trace.blackbox.presentation.components.CustomBottomNav
import com.trace.blackbox.presentation.screens.BlackBoxScreen
import com.trace.blackbox.presentation.screens.DashboardScreen
import com.trace.blackbox.presentation.screens.DemoSimulatorScreen
import com.trace.blackbox.presentation.screens.EvidenceVaultScreen
import com.trace.blackbox.presentation.screens.IncidentSituationScreen
import com.trace.blackbox.presentation.screens.IncidentTimelineScreen
import com.trace.blackbox.presentation.screens.JourneySafetyScreen
import com.trace.blackbox.presentation.screens.MedicalIdScreen
import com.trace.blackbox.presentation.screens.ProfileScreen
import com.trace.blackbox.presentation.screens.SafetyHubScreen
import com.trace.blackbox.presentation.screens.TrustedContactsScreen
import com.trace.blackbox.presentation.theme.CyberBlack

// Destinations
private const val DEST_HOME = "HOME"
private const val DEST_INCIDENT = "INCIDENT"
private const val DEST_TIMELINE = "TIMELINE"
private const val DEST_SAFETY = "SAFETY"
private const val DEST_PROFILE = "PROFILE"
private const val DEST_EMERGENCY = "EMERGENCY"
private const val DEST_BLACK_BOX = "BLACK_BOX"
private const val DEST_VAULT = "VAULT"
private const val DEST_MEDICAL_ID = "MEDICAL_ID"
private const val DEST_CONTACTS = "CONTACTS"
private const val DEST_JOURNEY = "JOURNEY"
private const val DEST_DEMO_SIMULATION = "DEMO_SIMULATION"

/** Destinations that show the bottom navigation bar */
private val BOTTOM_NAV_ROOTS = setOf(DEST_HOME, DEST_INCIDENT, DEST_TIMELINE, DEST_SAFETY, DEST_PROFILE)

/** Send a control intent to TraceMonitoringService */
private fun sendServiceIntent(context: Context, action: String) {
    val intent = Intent(context, TraceMonitoringService::class.java).apply { this.action = action }
    try {
        context.startForegroundService(intent)
    } catch (e: Exception) {
        // Service may already be in target state; ignore
    }
}

@Composable
fun TraceAppNavigation(container: AppContainer) {
    val context = LocalContext.current
    var currentScreen by rememberSaveable { mutableStateOf(DEST_HOME) }
    var previousBottomTab by rememberSaveable { mutableStateOf(DEST_HOME) }

    val emergencyState by container.emergencyManager.emergencyState.collectAsState()
    val isEmergencyActive = emergencyState == EmergencyManager.State.COUNTDOWN || emergencyState == EmergencyManager.State.CONFIRMED_FROZEN

    // Automatically navigate to the dedicated Incident Situation tab whenever an emergency triggers
    LaunchedEffect(emergencyState) {
        if (isEmergencyActive) {
            currentScreen = DEST_INCIDENT
            previousBottomTab = DEST_INCIDENT
        }
    }

    fun navigate(dest: String) {
        val target = if (dest == "EMERGENCY") DEST_INCIDENT else dest
        if (target in BOTTOM_NAV_ROOTS) previousBottomTab = target
        currentScreen = target
    }

    fun navigateBack() {
        currentScreen = previousBottomTab
    }

    fun toggleMonitoring() {
        val settings = container.settingsManager
        if (settings.isMonitoringActive) {
            settings.isMonitoringActive = false
            sendServiceIntent(context, TraceMonitoringService.ACTION_PAUSE)
        } else {
            settings.isMonitoringActive = true
            sendServiceIntent(context, TraceMonitoringService.ACTION_RESUME)
        }
    }

    val showBottomNav = currentScreen in BOTTOM_NAV_ROOTS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (currentScreen) {
                DEST_HOME -> DashboardScreen(
                    repository = container.blackBoxRepository,
                    emergencyManager = container.emergencyManager,
                    locationTracker = container.locationTracker,
                    onNavigate = { dest ->
                        if (dest == "EMERGENCY" || dest == "INCIDENT") navigate(DEST_INCIDENT)
                        else if (dest == "BLACK_BOX") navigate(DEST_BLACK_BOX)
                        else if (dest == "DEMO_SIMULATION") navigate(DEST_DEMO_SIMULATION)
                        else navigate(dest)
                    },
                    onToggleMonitoring = ::toggleMonitoring
                )

                DEST_INCIDENT, DEST_EMERGENCY -> IncidentSituationScreen(
                    emergencyManager = container.emergencyManager,
                    locationTracker = container.locationTracker,
                    onNavigateToVault = { navigate(DEST_VAULT) },
                    onNavigateToMedicalId = { navigate(DEST_MEDICAL_ID) }
                )

                DEST_TIMELINE -> IncidentTimelineScreen(
                    repository = container.blackBoxRepository
                )

                DEST_SAFETY -> SafetyHubScreen(
                    container = container,
                    onNavigateToJourney = { navigate(DEST_JOURNEY) },
                    onNavigateToMedicalId = { navigate(DEST_MEDICAL_ID) },
                    onNavigateToContacts = { navigate(DEST_CONTACTS) },
                    onNavigateToVault = { navigate(DEST_VAULT) }
                )

                DEST_PROFILE -> ProfileScreen(
                    container = container,
                    onNavigateToDemoSim = { navigate(DEST_DEMO_SIMULATION) }
                )

                DEST_BLACK_BOX -> BlackBoxScreen(
                    repository = container.blackBoxRepository,
                    settings = container.settingsManager,
                    onBack = ::navigateBack,
                    onToggleMonitoring = ::toggleMonitoring
                )

                DEST_VAULT -> EvidenceVaultScreen(
                    incidentRepository = container.incidentRepository,
                    onBack = ::navigateBack
                )

                DEST_MEDICAL_ID -> MedicalIdScreen(
                    safetyRepository = container.safetyRepository,
                    onBack = ::navigateBack
                )

                DEST_CONTACTS -> TrustedContactsScreen(
                    safetyRepository = container.safetyRepository,
                    onBack = ::navigateBack
                )

                DEST_JOURNEY -> JourneySafetyScreen(
                    safetyRepository = container.safetyRepository
                )

                DEST_DEMO_SIMULATION -> DemoSimulatorScreen(
                    container = container,
                    onBack = ::navigateBack
                )

                else -> DashboardScreen(
                    repository = container.blackBoxRepository,
                    emergencyManager = container.emergencyManager,
                    locationTracker = container.locationTracker,
                    onNavigate = { dest -> navigate(dest) },
                    onToggleMonitoring = ::toggleMonitoring
                )
            }
        }

        if (showBottomNav) {
            CustomBottomNav(
                currentScreen = currentScreen,
                isEmergencyActive = isEmergencyActive,
                onNavigate = ::navigate
            )
        }
    }
}
