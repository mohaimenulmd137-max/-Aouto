package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "FirebaseInitManager"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

data class FirebaseConfigSnapshot(
    val packageName: String,
    val hasGoogleAppId: Boolean,
    val hasGoogleApiKey: Boolean,
    val hasProjectId: Boolean,
    val hasSenderId: Boolean,
    val hasStorageBucket: Boolean,
    val hasRecaptchaSiteKey: Boolean,
    val projectId: String?,
    val appIdMasked: String?,
    val missingKeys: List<String>
)

sealed interface FirebaseInitState {
    data object Checking : FirebaseInitState
    data class Ready(
        val config: FirebaseConfigSnapshot,
        val appCheckMode: String
    ) : FirebaseInitState

    data class MissingConfig(
        val config: FirebaseConfigSnapshot,
        val reason: String
    ) : FirebaseInitState

    data class Failed(
        val config: FirebaseConfigSnapshot?,
        val reason: String,
        val technicalDetail: String
    ) : FirebaseInitState
}

object FirebaseInitManager {

    private val _initState = MutableStateFlow<FirebaseInitState>(FirebaseInitState.Checking)
    val initState: StateFlow<FirebaseInitState> = _initState.asStateFlow()

    fun inspectConfig(context: Context): FirebaseConfigSnapshot {
        val appContext = context.applicationContext ?: context
        val appId = resolveStringResource(appContext, "google_app_id")
        val apiKey = resolveStringResource(appContext, "google_api_key")
        val projectId = resolveStringResource(appContext, "project_id")
        val senderId = resolveStringResource(appContext, "gcm_defaultSenderId")
        val storageBucket = resolveStringResource(appContext, "google_storage_bucket")
        val recaptchaKey = resolveStringResource(appContext, RECAPTCHA_SITE_KEY_RES)

        val missing = buildList {
            if (appId.isNullOrBlank()) add("google_app_id")
            if (apiKey.isNullOrBlank()) add("google_api_key")
            if (projectId.isNullOrBlank()) add("project_id")
            if (!BuildConfig.DEBUG && recaptchaKey.isNullOrBlank()) add("recaptcha_site_key")
        }

        val maskedAppId = appId?.let { id ->
            if (id.length > 14) "${id.take(8)}...${id.takeLast(6)}" else id
        }

        return FirebaseConfigSnapshot(
            packageName = appContext.packageName,
            hasGoogleAppId = !appId.isNullOrBlank(),
            hasGoogleApiKey = !apiKey.isNullOrBlank(),
            hasProjectId = !projectId.isNullOrBlank(),
            hasSenderId = !senderId.isNullOrBlank(),
            hasStorageBucket = !storageBucket.isNullOrBlank(),
            hasRecaptchaSiteKey = !recaptchaKey.isNullOrBlank(),
            projectId = projectId,
            appIdMasked = maskedAppId,
            missingKeys = missing
        )
    }

    @Synchronized
    fun initialize(context: Context, intent: Intent? = null): FirebaseInitState {
        val appContext = context.applicationContext ?: context
        val config = inspectConfig(appContext)

        return try {
            val alreadyInitialized = FirebaseApp.getApps(appContext).isNotEmpty()
            if (!alreadyInitialized) {
                val autoApp = runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
                if (autoApp == null && FirebaseApp.getApps(appContext).isEmpty()) {
                    val appId = resolveStringResource(appContext, "google_app_id")
                    val apiKey = resolveStringResource(appContext, "google_api_key")
                    if (appId.isNullOrBlank() || apiKey.isNullOrBlank()) {
                        val reason = "app/google-services.json থেকে তৈরি হওয়া রিসোর্স (${config.missingKeys.joinToString(", ")}) এই বিল্ডে পাওয়া যায়নি।"
                        Log.e(TAG, "Firebase config missing: ${config.missingKeys}")
                        val missingState = FirebaseInitState.MissingConfig(config = config, reason = reason)
                        _initState.value = missingState
                        return missingState
                    }

                    val optionsBuilder = FirebaseOptions.Builder()
                        .setApplicationId(appId)
                        .setApiKey(apiKey)
                    resolveStringResource(appContext, "project_id")?.let { optionsBuilder.setProjectId(it) }
                    resolveStringResource(appContext, "gcm_defaultSenderId")?.let { optionsBuilder.setGcmSenderId(it) }
                    resolveStringResource(appContext, "google_storage_bucket")?.let { optionsBuilder.setStorageBucket(it) }

                    FirebaseApp.initializeApp(appContext, optionsBuilder.build())
                    Log.d(TAG, "FirebaseApp initialized via explicit FirebaseOptions fallback.")
                }
            }

            if (FirebaseApp.getApps(appContext).isEmpty()) {
                val failedState = FirebaseInitState.Failed(
                    config = config,
                    reason = "FirebaseApp চালু করা যায়নি।",
                    technicalDetail = "FirebaseApp.getApps() is empty after initialization attempt."
                )
                _initState.value = failedState
                return failedState
            }

            val appCheckMode = configureAppCheckSafely(appContext, intent)
            val readyState = FirebaseInitState.Ready(
                config = config,
                appCheckMode = appCheckMode
            )
            _initState.value = readyState
            readyState
        } catch (e: Exception) {
            Log.e(TAG, "Firebase initialization failed", e)
            val failedState = FirebaseInitState.Failed(
                config = config,
                reason = "Firebase চালু করার সময় ত্রুটি হয়েছে।",
                technicalDetail = e.localizedMessage ?: e::class.java.simpleName
            )
            _initState.value = failedState
            failedState
        }
    }

    fun ensureReady(context: Context): FirebaseInitState {
        val appContext = context.applicationContext ?: context
        val current = _initState.value
        if (current is FirebaseInitState.Ready && FirebaseApp.getApps(appContext).isNotEmpty()) {
            return current
        }
        return initialize(appContext, null)
    }

    private fun configureAppCheckSafely(appContext: Context, intent: Intent?): String {
        return try {
            if (BuildConfig.DEBUG) {
                val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                if (!debugToken.isNullOrEmpty()) {
                    val persistenceKey = FirebaseApp.getInstance().persistenceKey
                    val prefs = appContext.getSharedPreferences(
                        "$DEBUG_STORE_PREFIX$persistenceKey",
                        Context.MODE_PRIVATE
                    )
                    // Synchronous commit() ensures the debug secret is persisted before provider init.
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                    Log.d(TAG, "App Check debug secret configured successfully.")
                }
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                "Debug AppCheck"
            } else {
                val siteKey = resolveStringResource(appContext, RECAPTCHA_SITE_KEY_RES)
                if (!siteKey.isNullOrBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    "reCAPTCHA AppCheck"
                } else {
                    Log.e(TAG, "recaptcha_site_key missing in release build.")
                    "reCAPTCHA Key Missing"
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "App Check setup failed", e)
            "AppCheck Error: ${e.message ?: "unknown"}"
        }
    }

    private fun resolveStringResource(context: Context, name: String): String? {
        val candidates = listOf(context.packageName, "com.example").distinct()
        for (pkg in candidates) {
            val resId = context.resources.getIdentifier(name, "string", pkg)
            if (resId != 0) {
                val value = runCatching { context.getString(resId) }.getOrNull()
                if (!value.isNullOrBlank()) return value
            }
        }
        return null
    }
}
