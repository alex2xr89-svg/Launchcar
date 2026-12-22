package com.example.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lightweight translucent Activity (launchMode="standard") that hosts Google Sign-In
 * via CredentialManager outside MainActivity's singleTask/clearTaskOnLaunch HOME task.
 */
class GoogleSignInActivity : ComponentActivity() {

    private var launchedRequest = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchedRequest = savedInstanceState?.getBoolean(KEY_LAUNCHED) ?: false
        if (launchedRequest) return
        launchedRequest = true

        val app = ensureFirebaseInitialized(applicationContext)
        if (app == null) {
            finishWithError("Firebase no está inicializado: falta app/google-services.json al compilar este APK.")
            return
        }

        val clientId = resolveStringResource(this, RES_DEFAULT_WEB_CLIENT_ID)
        if (clientId.isNullOrEmpty()) {
            finishWithError("Falta configuración de Google Sign-In (default_web_client_id).")
            return
        }

        val auth = FirebaseAuth.getInstance(app)
        val credentialManager = CredentialManager.create(this)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        lifecycleScope.launch {
            try {
                val response = withTimeoutOrNull(CREDENTIAL_TIMEOUT_MS) {
                    credentialManager.getCredential(this@GoogleSignInActivity, request)
                }
                if (response == null) {
                    finishWithError("Tiempo de espera agotado al esperar respuesta de Google Play Services.")
                    return@launch
                }

                val cred = response.credential
                if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    finishWithError("Tipo de credencial inesperado: ${cred.type}")
                    return@launch
                }

                val googleCred = try {
                    GoogleIdTokenCredential.createFrom(cred.data)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse GoogleIdTokenCredential", e)
                    finishWithError("No se pudo leer la credencial de Google: ${e.message ?: e.javaClass.simpleName}")
                    return@launch
                }

                val token = googleCred.idToken
                if (token.isBlank()) {
                    finishWithError("Google no devolvió un token válido (idToken vacío).")
                    return@launch
                }

                val authResult = try {
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Firebase signInWithCredential failed", e)
                    finishWithError(
                        "Error al autenticar en Firebase: " +
                            (e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName)
                    )
                    return@launch
                }

                val user = authResult.user
                if (user == null) {
                    finishWithError("Firebase Auth no devolvió ningún usuario tras iniciar sesión.")
                    return@launch
                }

                setResult(
                    Activity.RESULT_OK,
                    Intent().apply {
                        putExtra(EXTRA_AUTH_EMAIL, user.email)
                        putExtra(EXTRA_AUTH_UID, user.uid)
                    }
                )
                finish()
            } catch (e: GetCredentialCancellationException) {
                val rawMsg = e.message.orEmpty()
                Log.w(TAG, "Google Sign-In cancelled/dismissed: $rawMsg", e)
                val looksLikeConfigError = rawMsg.contains("28444") ||
                    rawMsg.contains("developer", ignoreCase = true) ||
                    rawMsg.contains("reauth", ignoreCase = true) ||
                    rawMsg.contains("sha", ignoreCase = true) ||
                    rawMsg.contains("console", ignoreCase = true) ||
                    rawMsg.contains("misconfig", ignoreCase = true)
                val msg = when {
                    looksLikeConfigError ->
                        "Google rechazó la firma del APK (SHA-1). Revisa debug.keystore.base64 y Firebase Auth: $rawMsg"
                    rawMsg.isNotBlank() ->
                        "Inicio de sesión cancelado: $rawMsg"
                    else ->
                        "Inicio de sesión cancelado o bloqueado por Google Play Services."
                }
                finishWithError(msg)
            } catch (e: GetCredentialException) {
                Log.e(TAG, "CredentialManager error (${e.type})", e)
                val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: e.type
                finishWithError("Error de Google Sign-In: $detail")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected Google Sign-In failure", e)
                finishWithError(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "No se pudo iniciar sesión con Google (${e.javaClass.simpleName})."
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LAUNCHED, launchedRequest)
    }

    private fun finishWithError(message: String) {
        setResult(
            Activity.RESULT_CANCELED,
            Intent().apply {
                putExtra(EXTRA_AUTH_ERROR, message)
            }
        )
        finish()
    }

    companion object {
        private const val TAG = "GoogleSignInActivity"
        private const val RES_DEFAULT_WEB_CLIENT_ID = "default_web_client_id"
        private const val KEY_LAUNCHED = "launched_credential_request"
        private const val CREDENTIAL_TIMEOUT_MS = 90_000L

        const val EXTRA_AUTH_ERROR = "extra_auth_error"
        const val EXTRA_AUTH_EMAIL = "extra_auth_email"
        const val EXTRA_AUTH_UID = "extra_auth_uid"

        fun createIntent(context: Context): Intent =
            Intent(context, GoogleSignInActivity::class.java)
    }
}
