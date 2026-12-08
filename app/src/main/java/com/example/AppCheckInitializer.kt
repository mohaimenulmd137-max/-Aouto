package com.example

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun ensureFirebaseInitialized(context: Context): Boolean {
    val appContext = context.applicationContext ?: context
    if (FirebaseApp.getApps(appContext).isNotEmpty()) {
        return true
    }

    val autoApp = runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
    if (autoApp != null || FirebaseApp.getApps(appContext).isNotEmpty()) {
        Log.d(TAG, "FirebaseApp initialized automatically from resources.")
        return true
    }

    // Fallback: manually construct FirebaseOptions from merged google-services string resources
    val appId = resolveStringResource(appContext, "google_app_id")
    val apiKey = resolveStringResource(appContext, "google_api_key")
    val projectId = resolveStringResource(appContext, "project_id")
    val senderId = resolveStringResource(appContext, "gcm_defaultSenderId")
    val storageBucket = resolveStringResource(appContext, "google_storage_bucket")

    if (appId.isNullOrBlank() || apiKey.isNullOrBlank()) {
        Log.e(TAG, "Missing google_app_id or google_api_key in resources; cannot initialize FirebaseApp.")
        return false
    }

    val optionsBuilder = FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)
    if (!projectId.isNullOrBlank()) optionsBuilder.setProjectId(projectId)
    if (!senderId.isNullOrBlank()) optionsBuilder.setGcmSenderId(senderId)
    if (!storageBucket.isNullOrBlank()) optionsBuilder.setStorageBucket(storageBucket)

    return try {
        FirebaseApp.initializeApp(appContext, optionsBuilder.build())
        Log.d(TAG, "FirebaseApp initialized via explicit FirebaseOptions fallback.")
        FirebaseApp.getApps(appContext).isNotEmpty()
    } catch (e: Exception) {
        Log.e(TAG, "Explicit FirebaseApp.initializeApp fallback failed", e)
        false
    }
}

private fun resolveStringResource(context: Context, name: String): String? {
    val candidates = listOf(context.packageName, "com.example").distinct()
    for (pkg in candidates) {
        val resId = context.resources.getIdentifier(name, "string", pkg)
        if (resId != 0) {
            val value = context.getString(resId)
            if (value.isNotBlank()) return value
        }
    }
    return null
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (!ensureFirebaseInitialized(context)) {
            Log.e(TAG, "Skipping App Check setup because FirebaseApp could not be initialized.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures the debug secret is persisted before provider init.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = resolveStringResource(context, RECAPTCHA_SITE_KEY_RES)
            if (!siteKey.isNullOrBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found or blank.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
