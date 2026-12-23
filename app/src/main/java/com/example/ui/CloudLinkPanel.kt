package com.example.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.launcher.CloudLinkUiState
import com.example.launcher.CloudLinkValidator
import com.example.launcher.CompanionBridgeRepository
import com.example.launcher.CompanionBridgeUiState
import com.example.launcher.CompanionDeviceRole
import com.example.launcher.GoogleSignInActivity
import com.example.launcher.QrCodeGenerator
import com.example.launcher.QrPairingPayload
import com.example.launcher.signOutFromGoogle

@Composable
fun CloudLinkPanel(
    role: CompanionDeviceRole,
    bridge: CompanionBridgeUiState,
    cloudLink: CloudLinkUiState,
    onGoogleAuthSuccess: () -> Unit,
    onBeforeGoogleSignOut: suspend () -> Unit,
    onGoogleSignOutComplete: () -> Unit,
    onRegeneratePin: () -> Unit,
    onJoinPin: (String) -> Unit,
    onRetryCloudSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context.applicationContext) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var suggestBrowserFallback by remember { mutableStateOf(false) }
    var pinInputDraft by remember(cloudLink.pin) { mutableStateOf(cloudLink.pin) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isSigningIn = false
        if (result.resultCode == Activity.RESULT_OK) {
            authError = null
            suggestBrowserFallback = false
            onGoogleAuthSuccess()
        } else {
            val message = result.data?.getStringExtra(GoogleSignInActivity.EXTRA_AUTH_ERROR)
                ?.takeIf { it.isNotBlank() }
                ?: "Inicio de sesión cancelado o sin respuesta de Google."
            suggestBrowserFallback = result.data?.getBooleanExtra(
                GoogleSignInActivity.EXTRA_SUGGEST_BROWSER_FALLBACK,
                true
            ) ?: true
            authError = message
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    val projectId = remember { "gen-lang-client-0872075370" }
    val databaseId = remember(context) {
        runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val statusIcon = when {
                cloudLink.isPhoneJoined || (role == CompanionDeviceRole.PHONE_TRANSMITTER && cloudLink.isSessionActive) ->
                    Icons.Outlined.CloudDone
                cloudLink.isSignedIn -> Icons.Outlined.Cloud
                else -> Icons.Outlined.CloudOff
            }
            Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = if (cloudLink.isPhoneJoined || cloudLink.isSessionActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cloud_link_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.cloud_link_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (cloudLink.isSignedIn) {
                TextButton(
                    onClick = {
                        signOutFromGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = onBeforeGoogleSignOut,
                            onSignOutComplete = onGoogleSignOutComplete
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cloud_link_sign_out_button")
                ) {
                    Text(text = stringResource(R.string.cloud_link_sign_out))
                }
            }
        }

        if (!cloudLink.isSignedIn) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cloud_link_auth_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val primaryContentColor = MaterialTheme.colorScheme.onPrimary
                    Button(
                        onClick = {
                            authError = null
                            isSigningIn = true
                            try {
                                googleSignInLauncher.launch(
                                    GoogleSignInActivity.createIntent(
                                        context,
                                        method = GoogleSignInActivity.METHOD_CREDENTIAL_MANAGER
                                    )
                                )
                            } catch (e: Exception) {
                                isSigningIn = false
                                suggestBrowserFallback = true
                                val msg = "No se pudo abrir Google Sign-In: ${e.message ?: e.javaClass.simpleName}"
                                authError = msg
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = primaryContentColor,
                            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                            disabledContentColor = primaryContentColor.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("cloud_link_google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = primaryContentColor
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = primaryContentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cloud_link_sign_in_google),
                            color = primaryContentColor,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            authError = null
                            isSigningIn = true
                            try {
                                googleSignInLauncher.launch(
                                    GoogleSignInActivity.createIntent(
                                        context,
                                        method = GoogleSignInActivity.METHOD_BROWSER_OAUTH
                                    )
                                )
                            } catch (e: Exception) {
                                isSigningIn = false
                                val msg = "No se pudo abrir el navegador: ${e.message ?: e.javaClass.simpleName}"
                                authError = msg
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        },
                        enabled = !isSigningIn,
                        border = BorderStroke(
                            width = if (suggestBrowserFallback) 1.5.dp else 1.dp,
                            color = if (suggestBrowserFallback) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("cloud_link_browser_sign_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInBrowser,
                            contentDescription = null,
                            tint = if (suggestBrowserFallback) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cloud_link_sign_in_browser),
                            color = if (suggestBrowserFallback) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (suggestBrowserFallback) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val visibleError = authError?.takeIf { it.isNotBlank() }
                        ?: cloudLink.errorMessage?.takeIf { it.isNotBlank() }
                    if (visibleError != null) {
                        Text(
                            text = visibleError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("cloud_link_auth_error")
                        )
                    }
                }
            }
        } else {
            val statusLabel = when {
                cloudLink.isSyncing -> stringResource(R.string.cloud_link_status_syncing)
                role == CompanionDeviceRole.CAR_RECEIVER && cloudLink.isPhoneJoined ->
                    stringResource(
                        R.string.cloud_link_status_joined,
                        cloudLink.phoneName?.takeIf { it.isNotBlank() } ?: "Velo Link"
                    )
                role == CompanionDeviceRole.CAR_RECEIVER && cloudLink.isSessionActive ->
                    stringResource(R.string.cloud_link_status_waiting_phone)
                role == CompanionDeviceRole.PHONE_TRANSMITTER && cloudLink.isSessionActive ->
                    stringResource(R.string.cloud_link_status_phone_linked)
                else -> stringResource(R.string.cloud_link_status_idle)
            }

            Surface(
                color = if (cloudLink.isPhoneJoined || (role == CompanionDeviceRole.PHONE_TRANSMITTER && cloudLink.isSessionActive)) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (cloudLink.isPhoneJoined || cloudLink.isSessionActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.testTag("cloud_link_status_label")
                        )
                        if (!cloudLink.userEmail.isNullOrBlank()) {
                            Text(
                                text = cloudLink.userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onRetryCloudSession,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("cloud_link_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.cloud_link_sync_button))
                    }
                }
            }

            if (role == CompanionDeviceRole.CAR_RECEIVER && CloudLinkValidator.isValidPin(cloudLink.pin)) {
                val primaryIp = bridge.localIpAddresses.firstOrNull().orEmpty()
                val qrPayload = remember(cloudLink.pin, primaryIp, bridge.localBluetoothName, databaseId) {
                    QrPairingPayload(
                        pin = cloudLink.pin,
                        wifiIp = primaryIp,
                        wifiPort = CompanionBridgeRepository.WIFI_PORT,
                        btName = bridge.localBluetoothName.orEmpty(),
                        btAddress = "",
                        btUuid = CompanionBridgeRepository.VELO_BT_UUID.toString(),
                        projectId = projectId,
                        databaseId = databaseId
                    ).toCompactJson()
                }
                val qrBitmap = remember(qrPayload) {
                    QrCodeGenerator.generateImageBitmap(qrPayload, sizePx = 384)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(156.dp)
                            .testTag("cloud_link_qr_card")
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = stringResource(R.string.cloud_link_qr_cd),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(136.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.QrCode2,
                                    contentDescription = stringResource(R.string.cloud_link_qr_cd),
                                    tint = Color.Black,
                                    modifier = Modifier.size(72.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.cloud_link_pin_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = CloudLinkValidator.formatPinSpaced(cloudLink.pin),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp, horizontal = 8.dp)
                                    .testTag("cloud_link_pin_value")
                            )
                        }
                        Text(
                            text = stringResource(R.string.cloud_link_qr_caption),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = onRegeneratePin,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cloud_link_new_pin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.cloud_link_new_pin))
                        }
                    }
                }
            } else if (role == CompanionDeviceRole.PHONE_TRANSMITTER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = pinInputDraft,
                        onValueChange = { raw ->
                            pinInputDraft = CloudLinkValidator.sanitizePinInput(raw)
                        },
                        singleLine = true,
                        label = { Text(stringResource(R.string.cloud_link_enter_pin_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cloud_link_pin_input")
                    )
                    Button(
                        onClick = { onJoinPin(pinInputDraft) },
                        enabled = CloudLinkValidator.isValidPin(pinInputDraft) && !cloudLink.isSyncing,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cloud_link_join_pin_button")
                    ) {
                        Text(text = stringResource(R.string.cloud_link_join_button))
                    }
                }
            }

            if (!cloudLink.errorMessage.isNullOrBlank()) {
                Text(
                    text = cloudLink.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("cloud_link_error_message")
                )
            }
        }
    }
}
