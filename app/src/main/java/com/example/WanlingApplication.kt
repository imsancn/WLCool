package com.example

import android.app.Application
import android.content.Context
import android.content.Intent

/**
 * Process-scoped Application class for Wanling Pu (万灵谱).
 * Ensures Firebase & App Check initialization happens once per process instead of
 * re-running on every Activity configuration change.
 */
class WanlingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCheckInstaller.installIfNeeded(applicationContext, intent = null)
    }
}

/**
 * Entrypoint kept compatible with debug Intent-based App Check token injection.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    AppCheckInstaller.installIfNeeded(context.applicationContext, intent)
}
