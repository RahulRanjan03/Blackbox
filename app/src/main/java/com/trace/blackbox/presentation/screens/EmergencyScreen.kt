package com.trace.blackbox.presentation.screens

import androidx.compose.runtime.Composable
import com.trace.blackbox.emergency.EmergencyManager
import com.trace.blackbox.location.LocationTracker

@Composable
fun EmergencyScreen(
    emergencyManager: EmergencyManager,
    locationTracker: LocationTracker,
    onNavigate: (String) -> Unit
) {
    IncidentSituationScreen(
        emergencyManager = emergencyManager,
        locationTracker = locationTracker,
        onNavigateToVault = { onNavigate("VAULT") },
        onNavigateToMedicalId = { onNavigate("MEDICAL_ID") }
    )
}
