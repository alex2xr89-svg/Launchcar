package com.example.launcher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.ui.theme.LauncherThemeMode
import com.example.ui.theme.VeloLauncherTheme
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Dedicated opaque Activity (launchMode="standard") hosting Google Sign-In
 * outside MainActivity's singleTask/clearTaskOnLaunch HOME task.
 *
 * Supports both Jetpack Credential Manager (with CancellationSignal + step-specific
 * timeouts) and Firebase Auth browser OAuth (OAuthProvider("google.com")) for car
 * head units whose Play Services cancels or hangs Credential Manager sheets.
 */
class GoogleSignInActivity : ComponentActivity() {

    private var launchedRequest = false
    private var statusMessageRes by mutableStateOf(R.string.cloud_link_auth_connecting)
    private var finishedWithResult = false
    private var activeCancellationSignal: CancellationSignal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val authMethod = intent?.getStringExtra(EXTRA_AUTH_METHOD) ?: METHOD_CREDENTIAL_MANAGER
        statusMessageRes = if (authMethod == METHOD_BROWSER_OAUTH) {
            R.string.cloud_link_auth_opening_browser
        } else {
            R.string.cloud_link_auth_connecting
        }

        setContent {
            VeloLauncherTheme(themeMode = LauncherThemeMode.DARK) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.widthIn(min = 260.dp, max = 420.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(36.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(statusMessageRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                if (authMethod == METHOD_CREDENTIAL_MANAGER) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!finishedWithResult) {
                                                cancelActiveCredentialRequest()
                                                val app = ensureFirebaseInitialized(applicationContext)
                                                if (app != null) {
                                                    launchedRequest = true
                                                    launchBrowserOAuth(FirebaseAuth.getInstance(app))
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("google_sign_in_switch_browser_button")
                                    ) {
                                        Text(text = stringResource(R.string.cloud_link_sign_in_browser))
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        cancelActiveCredentialRequest()
                                        finishWithError(
                                            message = "Inicio de sesión cancelado.",
                                            suggestBrowserFallback = authMethod == METHOD_CREDENTIAL_MANAGER
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("google_sign_in_cancel_button")
                                ) {
                                    Text(text = stringResource(R.string.cloud_link_auth_cancel))
                                }
                            }
                        }
                    }
                }
            }
        }

        val app = ensureFirebaseInitialized(applicationContext)
        if (app == null) {
            finishWithError(
                message = "Firebase no está inicializado: falta app/google-services.json al compilar este APK.",
                suggestBrowserFallback = false
            )
            return
        }

        val auth = FirebaseAuth.getInstance(app)

        // If the browser OAuth flow returned after process/activity recreation, consume it first.
        val pendingTask = auth.pendingAuthResult
        if (pendingTask != null) {
            launchedRequest = true
            statusMessageRes = R.string.cloud_link_auth_verifying_firebase
            observeBrowserAuthTask(pendingTask)
            return
        }

        launchedRequest = savedInstanceState?.getBoolean(KEY_LAUNCHED) ?: false
        if (launchedRequest) return

        lifecycleScope.launch {
            // Wait until the Activity reaches RESUMED once, without repeatOnLifecycle,
            // because opening the Google Sign-In sheet pauses this Activity and
            // repeatOnLifecycle would cancel getCredential() before the result returns.
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
            if (launchedRequest || finishedWithResult) return@launch
            awaitWindowReady()
            if (launchedRequest || finishedWithResult) return@launch
            launchedRequest = true
            if (authMethod == METHOD_BROWSER_OAUTH) {
                launchBrowserOAuth(auth)
            } else {
                launchCredentialManagerSignIn(auth)
            }
        }
    }

    private suspend fun awaitWindowReady() {
        val ready = CompletableDeferred<Unit>()
        window.decorView.post {
            if (!ready.isCompleted) ready.complete(Unit)
        }
        withTimeoutOrNull(WINDOW_READY_TIMEOUT_MS) { ready.await() }
        // Brief settle delay helps older Android car head unit ROMs finish window focus transition.
        delay(WINDOW_SETTLE_DELAY_MS)
    }

    private fun cancelActiveCredentialRequest() {
        runCatching { activeCancellationSignal?.cancel() }
        activeCancellationSignal = null
    }

    private suspend fun getCredentialWithSignal(
        credentialManager: CredentialManager,
        request: GetCredentialRequest,
        signal: CancellationSignal
    ): GetCredentialResponse = suspendCancellableCoroutine { cont ->
        val executor = ContextCompat.getMainExecutor(this)
        cont.invokeOnCancellation {
            runCatching { signal.cancel() }
        }
        credentialManager.getCredentialAsync(
            context = this,
            request = request,
            cancellationSignal = signal,
            executor = executor,
            callback = object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                override fun onResult(result: GetCredentialResponse) {
                    if (cont.isActive) cont.resume(result)
                }

                override fun onError(e: GetCredentialException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }
            }
        )
    }

    private suspend fun launchCredentialManagerSignIn(auth: FirebaseAuth) {
        val clientId = resolveStringResource(this, RES_DEFAULT_WEB_CLIENT_ID)
        if (clientId.isNullOrEmpty()) {
            finishWithError(
                message = "Falta configuración de Google Sign-In (default_web_client_id).",
                suggestBrowserFallback = true
            )
            return
        }

        statusMessageRes = R.string.cloud_link_auth_waiting_picker
        val credentialManager = CredentialManager.create(this)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        val signal = CancellationSignal()
        activeCancellationSignal = signal
        val startedAtMs = SystemClock.elapsedRealtime()
        try {
            val response = withTimeoutOrNull(CREDENTIAL_TIMEOUT_MS) {
                getCredentialWithSignal(credentialManager, request, signal)
            }
            activeCancellationSignal = null
            if (response == null) {
                runCatching { signal.cancel() }
                finishWithError(
                    message = "Google Play Services no respondió tras seleccionar la cuenta. Usa «Usar navegador (alternativo)».",
                    suggestBrowserFallback = true
                )
                return
            }

            val cred = response.credential
            if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                finishWithError(
                    message = "Tipo de credencial inesperado: ${cred.type}",
                    suggestBrowserFallback = true
                )
                return
            }

            val googleCred = try {
                GoogleIdTokenCredential.createFrom(cred.data)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse GoogleIdTokenCredential", e)
                finishWithError(
                    message = "No se pudo leer la credencial de Google: ${e.message ?: e.javaClass.simpleName}",
                    suggestBrowserFallback = true
                )
                return
            }

            val token = googleCred.idToken
            if (token.isBlank()) {
                finishWithError(
                    message = "Google no devolvió un token válido (idToken vacío).",
                    suggestBrowserFallback = true
                )
                return
            }

            statusMessageRes = R.string.cloud_link_auth_verifying_firebase
            val authResult = try {
                withTimeoutOrNull(FIREBASE_AUTH_TIMEOUT_MS) {
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase signInWithCredential failed", e)
                finishWithError(
                    message = "Error al autenticar en Firebase: " +
                        (e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName),
                    suggestBrowserFallback = true
                )
                return
            }

            if (authResult == null) {
                finishWithError(
                    message = "Firebase Auth no respondió a tiempo al verificar tu cuenta. Revisa tu conexión o usa «Usar navegador (alternativo)».",
                    suggestBrowserFallback = true
                )
                return
            }

            finishWithUser(authResult)
        } catch (e: GetCredentialCancellationException) {
            activeCancellationSignal = null
            val elapsedMs = SystemClock.elapsedRealtime() - startedAtMs
            Log.w(TAG, "Google Sign-In cancelled/dismissed after ${elapsedMs}ms: ${e.message}", e)
            val advice = classifyCredentialCancellation(e.message, elapsedMs, getAppSigningSha1(this))
            finishWithError(
                message = advice.message,
                suggestBrowserFallback = advice.suggestBrowserFallback
            )
        } catch (e: GetCredentialException) {
            activeCancellationSignal = null
            Log.e(TAG, "CredentialManager error (${e.type})", e)
            val advice = classifyCredentialFailure(e.errorMessage?.toString() ?: e.message, e.type)
            finishWithError(
                message = advice.message,
                suggestBrowserFallback = advice.suggestBrowserFallback
            )
        } catch (e: CancellationException) {
            activeCancellationSignal = null
            throw e
        } catch (e: Exception) {
            activeCancellationSignal = null
            Log.e(TAG, "Unexpected Google Sign-In failure", e)
            finishWithError(
                message = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "No se pudo iniciar sesión con Google (${e.javaClass.simpleName}).",
                suggestBrowserFallback = true
            )
        }
    }

    private fun launchBrowserOAuth(auth: FirebaseAuth) {
        statusMessageRes = R.string.cloud_link_auth_opening_browser
        try {
            val provider = OAuthProvider.newBuilder("google.com")
                .addCustomParameter("prompt", "select_account")
                .setScopes(listOf("email", "profile"))
                .build()
            val task = auth.startActivityForSignInWithProvider(this, provider)
            observeBrowserAuthTask(task)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "No browser available for Google OAuth", e)
            finishWithError(
                message = "Este equipo no tiene un navegador compatible para iniciar sesión.",
                suggestBrowserFallback = false
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Firebase browser OAuth", e)
            finishWithError(
                message = "No se pudo abrir el inicio de sesión en el navegador: " +
                    (e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName),
                suggestBrowserFallback = false
            )
        }
    }

    private fun observeBrowserAuthTask(task: Task<AuthResult>) {
        task.addOnSuccessListener(this) { authResult ->
            finishWithUser(authResult)
        }.addOnFailureListener(this) { e ->
            Log.e(TAG, "Firebase browser OAuth failed", e)
            val raw = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            val message = when {
                raw.contains("certificate hash", ignoreCase = true) ||
                    raw.contains("package certificate", ignoreCase = true) -> {
                    val sha1 = getAppSigningSha1(this)
                    val shaHint = if (!sha1.isNullOrBlank()) " SHA-1 de este APK: $sha1." else ""
                    "Firebase no reconoce la firma (SHA-1) de este APK. Sube debug.keystore.base64 a GitHub o agrega este SHA-1 en Firebase Console.$shaHint ($raw)"
                }
                raw.contains("canceled", ignoreCase = true) || raw.contains("cancelled", ignoreCase = true) ->
                    "Inicio de sesión por navegador cancelado."
                else ->
                    "Error en inicio de sesión por navegador: $raw"
            }
            finishWithError(message = message, suggestBrowserFallback = false)
        }
    }

    private fun finishWithUser(authResult: AuthResult) {
        if (finishedWithResult) return
        val user = authResult.user
        if (user == null) {
            finishWithError(
                message = "Firebase Auth no devolvió ningún usuario tras iniciar sesión.",
                suggestBrowserFallback = true
            )
            return
        }
        finishedWithResult = true
        setResult(
            Activity.RESULT_OK,
            Intent().apply {
                putExtra(EXTRA_AUTH_EMAIL, user.email)
                putExtra(EXTRA_AUTH_UID, user.uid)
            }
        )
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LAUNCHED, launchedRequest)
    }

    override fun onDestroy() {
        cancelActiveCredentialRequest()
        super.onDestroy()
    }

    private fun finishWithError(
        message: String,
        suggestBrowserFallback: Boolean
    ) {
        if (finishedWithResult) return
        finishedWithResult = true
        setResult(
            Activity.RESULT_CANCELED,
            Intent().apply {
                putExtra(EXTRA_AUTH_ERROR, message)
                putExtra(EXTRA_SUGGEST_BROWSER_FALLBACK, suggestBrowserFallback)
            }
        )
        finish()
    }

    companion object {
        private const val TAG = "GoogleSignInActivity"
        private const val RES_DEFAULT_WEB_CLIENT_ID = "default_web_client_id"
        private const val KEY_LAUNCHED = "launched_credential_request"
        private const val CREDENTIAL_TIMEOUT_MS = 25_000L
        private const val FIREBASE_AUTH_TIMEOUT_MS = 20_000L
        private const val WINDOW_READY_TIMEOUT_MS = 1_500L
        private const val WINDOW_SETTLE_DELAY_MS = 180L

        const val EXTRA_AUTH_METHOD = "extra_auth_method"
        const val EXTRA_AUTH_ERROR = "extra_auth_error"
        const val EXTRA_AUTH_EMAIL = "extra_auth_email"
        const val EXTRA_AUTH_UID = "extra_auth_uid"
        const val EXTRA_SUGGEST_BROWSER_FALLBACK = "extra_suggest_browser_fallback"

        const val METHOD_CREDENTIAL_MANAGER = "credential_manager"
        const val METHOD_BROWSER_OAUTH = "browser_oauth"

        fun createIntent(
            context: Context,
            method: String = METHOD_CREDENTIAL_MANAGER
        ): Intent = Intent(context, GoogleSignInActivity::class.java).apply {
            putExtra(EXTRA_AUTH_METHOD, method)
        }
    }
}
