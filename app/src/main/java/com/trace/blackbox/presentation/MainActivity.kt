package com.trace.blackbox.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.trace.blackbox.TraceApplication
import com.trace.blackbox.monitoring.TraceMonitoringService
import com.trace.blackbox.presentation.screens.OnboardingScreen
import com.trace.blackbox.presentation.theme.CyberBlack
import com.trace.blackbox.presentation.theme.TraceTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as TraceApplication).container

        setContent {
            TraceTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CyberBlack)
                        .systemBarsPadding()
                ) {
                    val hasCompletedOnboarding by container.settingsManager.hasCompletedOnboarding.collectAsState()

                    if (!hasCompletedOnboarding) {
                        OnboardingScreen(
                            onComplete = {
                                container.settingsManager.hasCompletedOnboardingVal = true
                                // Start the monitoring foreground service
                                startMonitoringService()
                            }
                        )
                    } else {
                        TraceAppNavigation(container = container)
                    }
                }
            }
        }
    }

    private fun startMonitoringService() {
        try {
            val intent = Intent(this, TraceMonitoringService::class.java).apply {
                action = TraceMonitoringService.ACTION_START
            }
            startForegroundService(intent)
        } catch (e: Exception) {
            // Service start may fail in test environments; log and continue
            android.util.Log.w("TRACE", "Could not start monitoring service: ${e.message}")
        }
    }

    override fun onResume() {
        super.onResume()
        // Resume location tracking if permission is available
        val container = (application as TraceApplication).container
        if (container.settingsManager.isMonitoringActive) {
            container.locationTracker.startTracking()
        }
    }

    override fun onPause() {
        super.onPause()
        // Location tracker continues via service; no action needed here
    }
}
