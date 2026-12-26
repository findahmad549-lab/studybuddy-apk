package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_RECAPTCHA_PLACEHOLDER = "recaptcha-site-key-pending-publish"
private const val INIT_PREFS_NAME = "study_buddy_app_check_prefs"
private const val KEY_HAS_INTENT_DEBUG_TOKEN = "has_intent_debug_token"

@Volatile
private var isAppCheckInstalled: Boolean = false

fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    val appContext = context.applicationContext ?: context
    FirebaseApp.getApps(appContext).firstOrNull()?.let { return it }
    return try {
        val initialized = FirebaseApp.initializeApp(appContext)
        if (initialized == null) {
            val hasGoogleAppId = appContext.resources.getIdentifier(
                "google_app_id",
                "string",
                appContext.packageName
            ) != 0
            Log.e(
                TAG,
                "FirebaseApp.initializeApp returned null (google_app_id present=$hasGoogleAppId). " +
                    "Ensure app/google-services.json is included when building the APK."
            )
        }
        initialized
    } catch (t: Throwable) {
        if (t is VirtualMachineError) throw t
        Log.e(TAG, "FirebaseApp.initializeApp threw an error", t)
        null
    }
}

fun ensureAppCheckConfigured(context: Context) {
    if (!isAppCheckInstalled) {
        configureAppCheck(context, null)
    }
}

private fun resolveRecaptchaSiteKey(context: Context): String? {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) return null
    val siteKey = context.getString(resId).trim()
    if (siteKey.isEmpty() || siteKey == PENDING_RECAPTCHA_PLACEHOLDER) return null
    return siteKey
}

private fun installRecaptchaIfAvailable(context: Context): Boolean {
    val siteKey = resolveRecaptchaSiteKey(context)
    if (siteKey != null) {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
        )
        isAppCheckInstalled = true
        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
        return true
    }
    Log.e(TAG, "recaptcha_site_key string resource not found or pending publish.")
    return false
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val app = ensureFirebaseInitialized(context)
        if (app == null) {
            Log.e(TAG, "Skipping App Check setup because FirebaseApp is not initialized.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val initPrefs = context.getSharedPreferences(INIT_PREFS_NAME, Context.MODE_PRIVATE)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = app.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // CRITICAL: MUST use synchronous commit() so the debug secret is persisted
                // before DebugAppCheckProviderFactory reads it.
                if (prefs.getString(DEBUG_SECRET_KEY, null) != debugToken) {
                    prefs.edit()
                        .putString(DEBUG_SECRET_KEY, debugToken)
                        .commit()
                }
                if (!initPrefs.getBoolean(KEY_HAS_INTENT_DEBUG_TOKEN, false)) {
                    initPrefs.edit()
                        .putBoolean(KEY_HAS_INTENT_DEBUG_TOKEN, true)
                        .commit()
                }
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                isAppCheckInstalled = true
                Log.d(TAG, "App Check debug secret configured; DebugAppCheckProviderFactory installed.")
            } else if (initPrefs.getBoolean(KEY_HAS_INTENT_DEBUG_TOKEN, false)) {
                // Relaunch in an environment that previously supplied a verified debug token.
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                isAppCheckInstalled = true
                Log.d(TAG, "Reusing verified debug token with DebugAppCheckProviderFactory.")
            } else {
                // Standalone debug APK (e.g. built via GitHub Actions and installed directly on a phone):
                // no launch debug token is present, so prefer reCAPTCHA Enterprise over an unregistered random UUID.
                val installedRecaptcha = installRecaptchaIfAvailable(context)
                if (!installedRecaptcha) {
                    Log.w(TAG, "No debug token or reCAPTCHA site key available; falling back to debug provider.")
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        DebugAppCheckProviderFactory.getInstance()
                    )
                    isAppCheckInstalled = true
                }
            }
        } else {
            installRecaptchaIfAvailable(context)
        }
    } catch (t: Throwable) {
        if (t is VirtualMachineError) throw t
        Log.e(TAG, "Failed to initialize Firebase App Check", t)
    }
}
