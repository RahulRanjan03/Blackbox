package com.trace.blackbox.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsManager(context: Context) {
    companion object {
        private const val PREFS_NAME = "trace_blackbox_settings"
        private const val KEY_MONITORING = "monitoring_enabled"
        private const val KEY_SAMPLING_RATE = "sampling_rate_hz"
        private const val KEY_SENSITIVITY = "detection_sensitivity"
        private const val KEY_COUNTDOWN = "emergency_countdown_sec"
        private const val KEY_DEMO_MODE = "simulation_demo_mode"
        private const val KEY_ONBOARDING = "onboarding_completed"
        private const val KEY_SOUND = "sound_alerts"
        private const val KEY_VIBRATION = "vibration_alerts"
        private const val KEY_RETENTION_MIN = "retention_window_minutes"
        private const val KEY_ACCEL_ENABLED = "sensor_accel_enabled"
        private const val KEY_GYRO_ENABLED = "sensor_gyro_enabled"
        private const val KEY_LOCATION_ENABLED = "sensor_location_enabled"

        @Volatile
        private var instance: SettingsManager? = null

        fun getInstance(context: Context): SettingsManager {
            return instance ?: synchronized(this) {
                instance ?: SettingsManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ── Monitoring ───────────────────────────────────────────────────────────
    private val _isMonitoring = MutableStateFlow(prefs.getBoolean(KEY_MONITORING, true))
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    var isMonitoringActive: Boolean
        get() = prefs.getBoolean(KEY_MONITORING, true)
        set(value) {
            prefs.edit().putBoolean(KEY_MONITORING, value).apply()
            _isMonitoring.value = value
        }

    // ── Demo mode ────────────────────────────────────────────────────────────
    private val _isDemoMode = MutableStateFlow(prefs.getBoolean(KEY_DEMO_MODE, false))
    val isDemoMode: StateFlow<Boolean> = _isDemoMode.asStateFlow()

    var isDemoModeActive: Boolean
        get() = prefs.getBoolean(KEY_DEMO_MODE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_DEMO_MODE, value).apply()
            _isDemoMode.value = value
        }

    fun setDemoMode(value: Boolean) { isDemoModeActive = value }

    // ── Onboarding ───────────────────────────────────────────────────────────
    private val _hasCompletedOnboarding = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING, false))
    val hasCompletedOnboarding: StateFlow<Boolean> = _hasCompletedOnboarding.asStateFlow()

    var hasCompletedOnboardingVal: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) {
            prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()
            _hasCompletedOnboarding.value = value
        }

    // ── Sensors ──────────────────────────────────────────────────────────────
    private val _isAccelEnabled = MutableStateFlow(prefs.getBoolean(KEY_ACCEL_ENABLED, true))
    val isAccelEnabled: StateFlow<Boolean> = _isAccelEnabled.asStateFlow()

    fun setAccelEnabled(value: Boolean) {
        prefs.edit().putBoolean(KEY_ACCEL_ENABLED, value).apply()
        _isAccelEnabled.value = value
    }

    private val _isGyroEnabled = MutableStateFlow(prefs.getBoolean(KEY_GYRO_ENABLED, true))
    val isGyroEnabled: StateFlow<Boolean> = _isGyroEnabled.asStateFlow()

    fun setGyroEnabled(value: Boolean) {
        prefs.edit().putBoolean(KEY_GYRO_ENABLED, value).apply()
        _isGyroEnabled.value = value
    }

    private val _isLocationEnabled = MutableStateFlow(prefs.getBoolean(KEY_LOCATION_ENABLED, false))
    val isLocationEnabled: StateFlow<Boolean> = _isLocationEnabled.asStateFlow()

    fun setLocationEnabled(value: Boolean) {
        prefs.edit().putBoolean(KEY_LOCATION_ENABLED, value).apply()
        _isLocationEnabled.value = value
    }

    // ── Detection sensitivity ─────────────────────────────────────────────────
    private val _detectionSensitivity = MutableStateFlow(prefs.getString(KEY_SENSITIVITY, "MEDIUM") ?: "MEDIUM")
    val detectionSensitivityFlow: StateFlow<String> = _detectionSensitivity.asStateFlow()

    var detectionSensitivity: String
        get() = prefs.getString(KEY_SENSITIVITY, "MEDIUM") ?: "MEDIUM"
        set(value) {
            prefs.edit().putString(KEY_SENSITIVITY, value).apply()
            _detectionSensitivity.value = value
        }

    // ── Emergency countdown ───────────────────────────────────────────────────
    private val _countdownDuration = MutableStateFlow(prefs.getInt(KEY_COUNTDOWN, 10))
    val countdownDuration: StateFlow<Int> = _countdownDuration.asStateFlow()

    var emergencyCountdownSeconds: Int
        get() = prefs.getInt(KEY_COUNTDOWN, 10)
        set(value) {
            prefs.edit().putInt(KEY_COUNTDOWN, value).apply()
            _countdownDuration.value = value
        }

    fun setCountdownDuration(value: Int) { emergencyCountdownSeconds = value }

    // ── Data retention ────────────────────────────────────────────────────────
    private val _dataRetentionHours = MutableStateFlow(prefs.getInt(KEY_RETENTION_MIN, 60) / 60)
    val dataRetentionHours: StateFlow<Int> = _dataRetentionHours.asStateFlow()

    var retentionWindowMinutes: Int
        get() = prefs.getInt(KEY_RETENTION_MIN, 60)
        set(value) = prefs.edit().putInt(KEY_RETENTION_MIN, value).apply()

    fun setDataRetentionHours(hours: Int) {
        retentionWindowMinutes = hours * 60
        _dataRetentionHours.value = hours
    }

    // ── Sampling ─────────────────────────────────────────────────────────────
    var samplingRateHz: Int
        get() = prefs.getInt(KEY_SAMPLING_RATE, 10)
        set(value) = prefs.edit().putInt(KEY_SAMPLING_RATE, value).apply()

    // ── Alerts ───────────────────────────────────────────────────────────────
    private val _vibrationEnabled = MutableStateFlow(prefs.getBoolean(KEY_VIBRATION, true))
    val vibrationEnabled: StateFlow<Boolean> = _vibrationEnabled.asStateFlow()

    var vibrationAlerts: Boolean
        get() = prefs.getBoolean(KEY_VIBRATION, true)
        set(value) {
            prefs.edit().putBoolean(KEY_VIBRATION, value).apply()
            _vibrationEnabled.value = value
        }

    fun setVibrationEnabled(value: Boolean) { vibrationAlerts = value }

    var soundAlerts: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()
}
