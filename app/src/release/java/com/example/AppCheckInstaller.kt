package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AppCheckInit"

/**
 * Release-variant App Check installer using reCAPTCHA Enterprise attestation only.
 * Never depends on or ships `firebase-appcheck-debug`.
 */
object AppCheckInstaller {
    private val installed = AtomicBoolean(false)

    fun installIfNeeded(context: Context, intent: Intent?) {
        if (!installed.compareAndSet(false, true)) return
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context) ?: return
            }

            val siteKey = context.getString(R.string.recaptcha_site_key).trim()
            if (siteKey.isNotEmpty()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.w(TAG, "recaptcha_site_key string resource is blank; skipping Release App Check installation.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase App Check (release)", e)
        }
    }
}
