package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.theme.LocalEmpireColors
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

data class AuthFailureInfo(
    val message: String,
    val showAddGoogleAccount: Boolean = false
)

private fun isPlayServicesReady(context: Context): Boolean {
    return runCatching {
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    }.getOrDefault(true)
}

private fun mapSignInException(
    e: Throwable,
    isPersian: Boolean
): AuthFailureInfo {
    val raw = e.message.orEmpty()
    return when {
        e is NoCredentialException || raw.contains("NoCredential", ignoreCase = true) -> AuthFailureInfo(
            message = if (isPersian) {
                "هیچ حساب گوگلی روی این دستگاه یافت نشد. لطفاً ابتدا در تنظیمات گوشی یک حساب گوگل اضافه کنید و سپس دوباره تلاش کنید."
            } else {
                "No Google account found on this device. Please add a Google account in device Settings and try again."
            },
            showAddGoogleAccount = true
        )
        e is GetCredentialUnsupportedException || e is GetCredentialProviderConfigurationException -> AuthFailureInfo(
            message = if (isPersian) {
                "سرویس Google Play یا Credential Manager روی این دستگاه به‌روز نیست یا در دسترس نیست."
            } else {
                "Google Play Services or Credential Manager is unavailable or needs updating on this device."
            },
            showAddGoogleAccount = true
        )
        e is FirebaseNetworkException || raw.contains("network", ignoreCase = true) || raw.contains("timeout", ignoreCase = true) -> AuthFailureInfo(
            message = if (isPersian) {
                "خطای اتصال شبکه هنگام ورود به سرور گوگل/فایربیس. لطفاً اتصال اینترنت، VPN یا DNS 1.1.1.1 را بررسی کرده و دوباره تلاش کنید."
            } else {
                "Network error reaching Google/Firebase auth servers. Check your internet, VPN, or 1.1.1.1 DNS and retry."
            }
        )
        e is FirebaseAuthException -> AuthFailureInfo(
            message = if (isPersian) {
                "خطای احراز هویت گوگل (${e.errorCode}). لطفاً اتصال اینترنت را بررسی کرده و دوباره امتحان کنید."
            } else {
                "Google authentication error (${e.errorCode}). Please check connection and retry."
            }
        )
        else -> AuthFailureInfo(
            message = if (isPersian) {
                "ورود ناموفق بود: ${e.localizedMessage ?: "لطفاً شبکه و حساب گوگل را بررسی کنید"}"
            } else {
                e.localizedMessage ?: "Google Sign-In failed. Please check your Google account and network."
            }
        )
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    if (!isPlayServicesReady(activity)) {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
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
                withTimeout(15_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    isPersian: Boolean = false,
    onAuthSuccess: () -> Unit,
    onAuthError: (AuthFailureInfo) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError(
            AuthFailureInfo(
                if (isPersian) "دسترسی به Activity برای ورود گوگل وجود ندارد."
                else "Unable to launch Google Sign-In without an Activity context"
            )
        )
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(
            AuthFailureInfo(
                if (isPersian) "تنظیمات ورود گوگل (default_web_client_id) یافت نشد."
                else "Google Sign-In configuration missing: default_web_client_id not found"
            )
        )
        return
    }

    if (!isPlayServicesReady(activity)) {
        onAuthError(
            AuthFailureInfo(
                if (isPersian) "سرویس‌های Google Play روی این دستگاه فعال یا به‌روز نیستند. لطفاً Google Play Services را فعال/به‌روزرسانی کنید."
                else "Google Play Services is unavailable or outdated on this device.",
                showAddGoogleAccount = true
            )
        )
        return
    }

    scope.launch {
        try {
            // Stage 1: Standard Sign-In with Google modal bottom sheet
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val credResult = try {
                credentialManager.getCredential(activity, primaryRequest)
            } catch (e: GetCredentialCancellationException) {
                throw e
            } catch (primaryEx: GetCredentialException) {
                Log.w("Auth", "Primary GetSignInWithGoogleOption failed (${primaryEx::class.simpleName}), trying GetGoogleIdOption fallback", primaryEx)
                // Stage 2 Fallback: Broad Google ID option allowing any signed-in Google account on device
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest)
            }

            val cred = credResult.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                withTimeout(20_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                onAuthSuccess()
            } else {
                onAuthError(
                    AuthFailureInfo(
                        if (isPersian) "نوع اعتبارنامه دریافتی از گوگل نامعتبر بود."
                        else "Unexpected credential type returned by Google."
                    )
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(mapSignInException(e, isPersian))
        }
    }
}

fun signOutEmpire(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onPlayOffline: () -> Unit = {},
    onToggleLanguage: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val empireColors = LocalEmpireColors.current
    val strings = LocalEmpireStrings.current
    val fa = strings.isPersian

    var isLoading by remember { mutableStateOf(false) }
    var autoChecking by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var failureInfo by remember { mutableStateOf<AuthFailureInfo?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                autoChecking = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                autoChecking = false
            },
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pro Exchange Live Market Preview Ticker Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(empireColors.profit)
                        )
                        Text(
                            text = if (fa) "بازار زنده صرافی" else "LIVE EXCHANGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = empireColors.profit,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "AURUM $4,280 +1.8%  •  GOLD $2,645 +0.8%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Hero Banner Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, empireColors.gold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empire_hero_1797091506820),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x330B0E11), Color(0xE60B0E11))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.testTag("auth_language_toggle"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (fa) "English" else "فارسی",
                            color = empireColors.gold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = empireColors.gold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.authSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFEAECEF)
                    )
                }
            }

            // Exchange Terminal Capabilities Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.authCardTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AuthPillarRow(Icons.AutoMirrored.Filled.ShowChart, strings.authPillar2Title, strings.authPillar2Sub)
                    AuthPillarRow(Icons.Filled.Public, strings.authPillar1Title, strings.authPillar1Sub)
                    AuthPillarRow(Icons.Filled.AccountBalance, strings.authPillar3Title, strings.authPillar3Sub)
                    AuthPillarRow(Icons.Filled.Security, strings.authPillar4Title, strings.authPillar4Sub)
                }
            }

            if (failureInfo != null) {
                val info = failureInfo!!
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, empireColors.loss.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                    color = empireColors.loss.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = empireColors.loss)
                            Text(
                                text = info.message,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (info.showAddGoogleAccount) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                                            putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (fa) "افزودن حساب گوگل در تنظیمات گوشی" else "Add Google Account in Settings")
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    failureInfo = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        isPersian = fa,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { info ->
                            isLoading = false
                            failureInfo = info
                        },
                        scope = scope,
                        onAuthCancelled = { isLoading = false }
                    )
                },
                enabled = !isLoading && !autoChecking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = empireColors.gold,
                    contentColor = Color(0xFF0B0E11)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading || autoChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color(0xFF0B0E11),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = strings.signInGoogle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedButton(
                onClick = onPlayOffline,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("offline_play_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiOff,
                    contentDescription = null,
                    tint = empireColors.gold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (fa) "بازی آفلاین (بدون نیاز به اینترنت و ورود)" else "Play Offline (Local Empire)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Filled.WifiTethering,
                    contentDescription = null,
                    tint = empireColors.profit,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (fa) {
                        "بدون محدودیت IP • سازگار با انواع VPN و DNS 1.1.1.1"
                    } else {
                        "Open Global Access • Compatible with any IP, VPN & 1.1.1.1 DNS"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun AuthPillarRow(icon: ImageVector, title: String, subtitle: String) {
    val empireColors = LocalEmpireColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(empireColors.gold.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = empireColors.gold,
                modifier = Modifier.size(20.dp)
            )
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
