package com.trace.blackbox

import android.app.Application
import com.trace.blackbox.di.AppContainer
import com.trace.blackbox.monitoring.TraceMonitoringService

class TraceApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // If monitoring was enabled previously, ensure service starts
        if (container.settingsManager.isMonitoringActive && container.settingsManager.hasCompletedOnboardingVal) {
            TraceMonitoringService.startService(this)
        }
    }
}
