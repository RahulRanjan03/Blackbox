package com.trace.blackbox.emergency

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.trace.blackbox.data.local.SettingsManager
import com.trace.blackbox.data.repository.IncidentRepository
import com.trace.blackbox.data.repository.SafetyRepository
import com.trace.blackbox.domain.model.Incident
import com.trace.blackbox.domain.model.IncidentTelemetry
import com.trace.blackbox.domain.model.MedicalId
import com.trace.blackbox.location.LocationTracker
import com.trace.blackbox.notifications.TraceNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EmergencyManager(
    private val context: Context,
    private val incidentRepository: IncidentRepository,
    private val safetyRepository: SafetyRepository,
    private val locationTracker: LocationTracker,
    private val notificationManager: TraceNotificationManager,
    private val settings: SettingsManager
) {
    enum class State {
        IDLE,
        COUNTDOWN,
        CONFIRMED_FROZEN,
        CANCELLED
    }

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var countdownJob: Job? = null

    private val _emergencyState = MutableStateFlow(State.IDLE)
    val emergencyState: StateFlow<State> = _emergencyState.asStateFlow()

    private val _countdownRemaining = MutableStateFlow(10)
    val countdownRemaining: StateFlow<Int> = _countdownRemaining.asStateFlow()

    private val _lastFrozenIncident = MutableStateFlow<Incident?>(null)
    val lastFrozenIncident: StateFlow<Incident?> = _lastFrozenIncident.asStateFlow()

    private val _emergencyTriggerReason = MutableStateFlow("Manual SOS")
    val emergencyTriggerReason: StateFlow<String> = _emergencyTriggerReason.asStateFlow()

    private val _currentTelemetry = MutableStateFlow<IncidentTelemetry?>(null)
    val currentTelemetry: StateFlow<IncidentTelemetry?> = _currentTelemetry.asStateFlow()

    private val _medicalProfile = MutableStateFlow<MedicalId?>(null)
    val medicalProfile: StateFlow<MedicalId?> = _medicalProfile.asStateFlow()

    private val _trustedContactsNotificationStatus = MutableStateFlow<List<ContactAlertStatus>>(emptyList())
    val trustedContactsNotificationStatus: StateFlow<List<ContactAlertStatus>> = _trustedContactsNotificationStatus.asStateFlow()

    data class ContactAlertStatus(
        val name: String,
        val phone: String,
        val status: String // "Pending Dispatch", "Prepared via SMS", "Offline Queued"
    )

    init {
        scope.launch(Dispatchers.IO) {
            try {
                _medicalProfile.value = safetyRepository.getMedicalId()
                // Also preload last incident from repository if exists
                val incidents = incidentRepository.getAllIncidents()
                if (incidents.isNotEmpty()) {
                    _lastFrozenIncident.value = incidents.first()
                }
            } catch (e: Exception) {}
        }
    }

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun triggerEmergencyCountdown(
        reason: String = "Manual SOS Trigger",
        telemetry: IncidentTelemetry? = null
    ) {
        if (_emergencyState.value == State.COUNTDOWN) return

        _emergencyTriggerReason.value = reason
        _currentTelemetry.value = telemetry ?: IncidentTelemetry(
            triggerType = reason,
            confidenceScore = 1.0f,
            peakAcceleration = 0f,
            timestamp = System.currentTimeMillis()
        )
        _emergencyState.value = State.COUNTDOWN
        val initialSeconds = settings.emergencyCountdownSeconds
        _countdownRemaining.value = initialSeconds

        notificationManager.showEmergencyAlert(
            "EMERGENCY COUNTDOWN STARTED",
            "Reason: $reason. Tap to cancel if safe."
        )

        countdownJob?.cancel()
        countdownJob = scope.launch {
            for (sec in initialSeconds downTo 1) {
                _countdownRemaining.value = sec
                pulseVibration()
                delay(1000L)
            }
            // Countdown ended without cancellation -> Confirm emergency & Freeze evidence
            confirmEmergency()
        }
    }

    fun cancelEmergency(reason: String = "User marked safe") {
        countdownJob?.cancel()
        _emergencyState.value = State.CANCELLED
        scope.launch {
            delay(1500L)
            _emergencyState.value = State.IDLE
        }
    }

    fun resetToIdle() {
        countdownJob?.cancel()
        _emergencyState.value = State.IDLE
    }

    fun confirmEmergencyNow() {
        countdownJob?.cancel()
        confirmEmergency()
    }

    private fun confirmEmergency() {
        _emergencyState.value = State.CONFIRMED_FROZEN

        scope.launch(Dispatchers.IO) {
            val loc = locationTracker.currentLocation.value
            val lat = loc?.latitude
            val lon = loc?.longitude
            val address = if (lat != null && lon != null) "Coordinates: $lat, $lon" else "Location unavailable"

            // 1. Freeze 60 minutes of evidence and encrypt
            val incident = incidentRepository.freezeIncident(
                type = _emergencyTriggerReason.value,
                latitude = lat,
                longitude = lon,
                address = address
            )
            _lastFrozenIncident.value = incident

            // 2. Prepare Trusted Contact Alerts
            val contacts = safetyRepository.getTrustedContacts().filter { it.notifyOnSos }
            val statuses = contacts.map { contact ->
                ContactAlertStatus(
                    name = contact.name,
                    phone = contact.phone,
                    status = "Prepared (Offline Queued / SMS Intent Ready)"
                )
            }
            _trustedContactsNotificationStatus.value = statuses

            // Show persistent emergency notification
            notificationManager.showEmergencyAlert(
                "TRACE EVIDENCE FROZEN",
                "Incident ${incident.id} secured in Evidence Vault. Tap to view or dial 112."
            )
        }
    }

    fun dialIndiaEmergency112() {
        try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:112")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Dial fallback
        }
    }

    fun sendEmergencySmsIntent(phone: String, incidentId: String, lat: Double?, lon: Double?) {
        try {
            val message = buildString {
                append("EMERGENCY ALERT from TRACE Digital Black Box!\n")
                append("Incident ID: $incidentId\n")
                if (lat != null && lon != null) {
                    append("Location: https://maps.google.com/?q=$lat,$lon\n")
                }
                append("Please contact emergency services immediately.")
            }
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$phone")
                putExtra("sms_body", message)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {}
    }

    fun dialContactDirect(phone: String) {
        try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$phone")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {}
    }

    fun openLocationInMaps(lat: Double, lon: Double) {
        try {
            val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon(TRACE Incident Location)")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback to web browser
            try {
                val webUri = Uri.parse("https://maps.google.com/?q=$lat,$lon")
                val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(webIntent)
            } catch (ignored: Exception) {}
        }
    }

    fun shareIncidentReport(incidentId: String, lat: Double?, lon: Double?, reason: String, rootHash: String) {
        try {
            val shareText = buildString {
                append("🚨 TRACE DIGITAL BLACK BOX — INCIDENT DOSSIER\n")
                append("Status: Evidence Frozen & Cryptographically Sealed\n")
                append("Incident ID: $incidentId\n")
                append("Trigger Reason: $reason\n")
                if (lat != null && lon != null) {
                    append("GPS Coordinates: $lat, $lon\n")
                    append("Google Maps: https://maps.google.com/?q=$lat,$lon\n")
                }
                append("SHA-256 Root Hash: $rootHash\n")
                append("Encryption: AES-256-GCM Hardware-Backed\n")
                append("Forensic Evidence Secured: 60-Minute Sensor Window")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "EMERGENCY: TRACE Black Box Incident Report")
                putExtra(Intent.EXTRA_TEXT, shareText)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val chooser = Intent.createChooser(intent, "Share Incident Evidence").apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(chooser)
        } catch (e: Exception) {}
    }

    private fun pulseVibration() {
        if (!settings.vibrationAlerts || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(300)
            }
        } catch (e: Exception) {}
    }
}

