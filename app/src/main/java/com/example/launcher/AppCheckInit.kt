package com.example.launcher

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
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

private const val RES_GOOGLE_APP_ID = "google_app_id"
private const val RES_GOOGLE_API_KEY = "google_api_key"
private const val RES_PROJECT_ID = "project_id"
private const val RES_GCM_SENDER_ID = "gcm_defaultSenderId"
private const val RES_STORAGE_BUCKET = "google_storage_bucket"

private val firebaseInitLock = Any()

internal fun resolveStringResource(context: Context, name: String): String? {
    val candidatePackages = listOf(
        context.packageName,
        BuildConfig.APPLICATION_ID,
        "com.example"
    ).distinct()

    for (pkg in candidatePackages) {
        val resId = runCatching {
            context.resources.getIdentifier(name, "string", pkg)
        }.getOrDefault(0)
        if (resId != 0) {
            val value = runCatching { context.getString(resId) }.getOrNull()?.trim()
            if (!value.isNullOrEmpty()) {
                return value
            }
        }
    }
    return null
}

private fun buildFirebaseOptionsFromResources(context: Context): FirebaseOptions? {
    val appId = resolveStringResource(context, RES_GOOGLE_APP_ID)
    val apiKey = resolveStringResource(context, RES_GOOGLE_API_KEY)
    if (appId.isNullOrEmpty() || apiKey.isNullOrEmpty()) {
        Log.e(
            TAG,
            "Missing required Firebase string resources in ${context.packageName}: " +
                "hasAppId=${!appId.isNullOrEmpty()}, hasApiKey=${!apiKey.isNullOrEmpty()}"
        )
        return null
    }

    val builder = FirebaseOptions.Builder()
        .setApplicationId(appId)
        .setApiKey(apiKey)

    resolveStringResource(context, RES_PROJECT_ID)?.let { builder.setProjectId(it) }
    resolveStringResource(context, RES_GCM_SENDER_ID)?.let { builder.setGcmSenderId(it) }
    resolveStringResource(context, RES_STORAGE_BUCKET)?.let { builder.setStorageBucket(it) }

    return builder.build()
}

fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    val appContext = context.applicationContext ?: context
    synchronized(firebaseInitLock) {
        runCatching { FirebaseApp.getInstance() }.getOrNull()?.let { return it }

        val defaultInit = runCatching {
            FirebaseApp.initializeApp(appContext)
        }.onFailure { e ->
            Log.w(TAG, "Standard FirebaseApp.initializeApp(context) failed; trying resource fallback.", e)
        }.getOrNull()
        if (defaultInit != null) {
            return defaultInit
        }

        val options = buildFirebaseOptionsFromResources(appContext) ?: return null
        val fallbackInit = runCatching {
            FirebaseApp.initializeApp(appContext, options)
        }.onFailure { e ->
            Log.e(TAG, "Fallback FirebaseApp.initializeApp(context, options) failed.", e)
        }.getOrNull()

        return fallbackInit ?: runCatching { FirebaseApp.getInstance() }.getOrNull()
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    val appContext = context.applicationContext ?: context
    try {
        val app = ensureFirebaseInitialized(appContext)
        if (app == null) {
            Log.e(TAG, "FirebaseApp could not be initialized; skipping App Check setup.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = app.persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = resolveStringResource(appContext, RECAPTCHA_SITE_KEY_RES)
            if (!siteKey.isNullOrBlank()) {
                FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key resource string not found or blank.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
