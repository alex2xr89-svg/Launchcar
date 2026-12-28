package com.example.launcher

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val RES_DEFAULT_WEB_CLIENT_ID = "default_web_client_id"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit = {},
    onUnauthenticated: () -> Unit = {}
) {
    val app = ensureFirebaseInitialized(context.applicationContext)
    if (app == null) {
        onUnauthenticated()
        return
    }
    val auth = FirebaseAuth.getInstance(app)
    if (auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveStringResource(context, RES_DEFAULT_WEB_CLIENT_ID)
    if (clientId.isNullOrEmpty()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

data class GoogleSignInErrorAdvice(
    val message: String,
    val suggestBrowserFallback: Boolean
)

internal const val FAST_CANCEL_THRESHOLD_MS = 2_500L

internal fun formatSha1Fingerprint(bytes: ByteArray): String =
    bytes.joinToString(":") { b -> "%02X".format(b) }

@Suppress("DEPRECATION")
internal fun getAppSigningSha1(context: Context): String? = runCatching {
    val pm = context.packageManager
    val pkg = context.packageName
    val certBytes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
        info.signingInfo?.let { signingInfo ->
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners.firstOrNull()?.toByteArray()
            } else {
                signingInfo.signingCertificateHistory.firstOrNull()?.toByteArray()
            }
        }
    } else {
        val info = pm.getPackageInfo(pkg, android.content.pm.PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
    } ?: return null
    val digest = java.security.MessageDigest.getInstance("SHA-1").digest(certBytes)
    formatSha1Fingerprint(digest)
}.getOrNull()

internal fun classifyCredentialCancellation(
    rawMessage: String?,
    elapsedMs: Long,
    appSha1: String? = null
): GoogleSignInErrorAdvice {
    val cleanMsg = rawMessage.orEmpty().trim()
    val looksLikeConfigError = cleanMsg.contains("28444") ||
        cleanMsg.contains("developer", ignoreCase = true) ||
        cleanMsg.contains("reauth", ignoreCase = true) ||
        cleanMsg.contains("sha", ignoreCase = true) ||
        cleanMsg.contains("console", ignoreCase = true) ||
        cleanMsg.contains("misconfig", ignoreCase = true)
    if (looksLikeConfigError) {
        val shaHint = if (!appSha1.isNullOrBlank()) {
            " SHA-1 de este APK: $appSha1."
        } else {
            ""
        }
        return GoogleSignInErrorAdvice(
            message = "Google rechazó la firma del APK (SHA-1). Usa «Usar navegador (alternativo)», o agrega este SHA-1 en Firebase Console y revisa debug.keystore.base64.$shaHint Detalle: $cleanMsg",
            suggestBrowserFallback = true
        )
    }
    val isHeadUnitAutoCancel = elapsedMs in 0L until FAST_CANCEL_THRESHOLD_MS ||
        cleanMsg.contains("activity is cancelled by the user", ignoreCase = true)
    if (isHeadUnitAutoCancel) {
        return GoogleSignInErrorAdvice(
            message = "Google Play Services canceló la ventana en este equipo. Prueba «Usar navegador (alternativo)».",
            suggestBrowserFallback = true
        )
    }
    val message = if (cleanMsg.isNotBlank()) {
        "Inicio de sesión cancelado: $cleanMsg. Si vuelve a cerrarse, prueba «Usar navegador (alternativo)»."
    } else {
        "Inicio de sesión cancelado o bloqueado por Google Play Services. Prueba «Usar navegador (alternativo)»."
    }
    return GoogleSignInErrorAdvice(message = message, suggestBrowserFallback = true)
}

internal fun classifyCredentialFailure(
    errorMessage: String?,
    fallbackType: String
): GoogleSignInErrorAdvice {
    val detail = errorMessage?.trim()?.takeIf { it.isNotBlank() } ?: fallbackType
    return GoogleSignInErrorAdvice(
        message = "Error de Google Sign-In: $detail. Puedes intentar «Usar navegador (alternativo)».",
        suggestBrowserFallback = true
    )
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {}
) {
    val app = ensureFirebaseInitialized(context.applicationContext)
    if (app == null) {
        onAuthError("Firebase no está inicializado: falta app/google-services.json al compilar este APK.")
        return
    }
    val auth = FirebaseAuth.getInstance(app)
    val activity = context.findActivity() ?: run {
        onAuthError("No se encontró la pantalla principal para iniciar sesión.")
        return
    }
    val clientId = resolveStringResource(context, RES_DEFAULT_WEB_CLIENT_ID)
    if (clientId.isNullOrEmpty()) {
        onAuthError("Falta configuración de Google Sign-In (default_web_client_id).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        val startedAtMs = System.currentTimeMillis()
        try {
            val response = credentialManager.getCredential(activity, request)
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = try {
                    GoogleIdTokenCredential.createFrom(cred.data)
                } catch (e: Exception) {
                    Log.e("Auth", "Failed to parse GoogleIdTokenCredential", e)
                    onAuthError("No se pudo leer la credencial de Google: ${e.message ?: e.javaClass.simpleName}")
                    return@launch
                }
                val token = googleCred.idToken
                if (token.isBlank()) {
                    onAuthError("Google no devolvió un token válido (idToken vacío).")
                    return@launch
                }
                try {
                    val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    if (result.user == null) {
                        onAuthError("Firebase Auth no devolvió ningún usuario tras iniciar sesión.")
                        return@launch
                    }
                    onAuthSuccess()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("Auth", "Firebase signInWithCredential failed", e)
                    onAuthError(
                        "Error al autenticar en Firebase: " +
                            (e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName)
                    )
                }
            } else {
                onAuthError("Tipo de credencial inesperado: ${cred.type}")
            }
        } catch (e: GetCredentialCancellationException) {
            val elapsedMs = System.currentTimeMillis() - startedAtMs
            Log.w("Auth", "Google Sign-In cancelled/dismissed after ${elapsedMs}ms: ${e.message}", e)
            val advice = classifyCredentialCancellation(e.message, elapsedMs, getAppSigningSha1(activity))
            onAuthError(advice.message)
        } catch (e: GetCredentialException) {
            Log.e("Auth", "CredentialManager error (${e.type})", e)
            val advice = classifyCredentialFailure(e.errorMessage?.toString() ?: e.message, e.type)
            onAuthError(advice.message)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "No se pudo iniciar sesión con Google (${e.javaClass.simpleName})."
            )
        }
    }
}

fun signOutFromGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}
