package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.EmpireBankingAndAssetsRepository
import com.example.data.EmpireBusinessAndPoliticsRepository
import com.example.data.EmpireMarketRepository
import com.example.data.EmpireReadRepository
import com.example.data.OfflineEmpireRepository
import com.example.data.ThemePreferences
import com.example.ui.AuthScreen
import com.example.ui.GlobalEmpireShell
import com.example.ui.GlobalEmpireViewModel
import com.example.ui.theme.GlobalEmpireTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember(context) { ThemePreferences(context.applicationContext) }
            val isDarkTheme by prefs.isDarkTheme.collectAsStateWithLifecycle(initialValue = true)
            val isPersian by prefs.isPersian.collectAsStateWithLifecycle(initialValue = true)
            val isOfflineMode by prefs.isOfflineMode.collectAsStateWithLifecycle(initialValue = false)
            val scope = rememberCoroutineScope()

            GlobalEmpireTheme(darkTheme = isDarkTheme, isPersian = isPersian) {
                AppNavigation(
                    isDarkTheme = isDarkTheme,
                    isPersian = isPersian,
                    isOfflineMode = isOfflineMode,
                    onToggleTheme = {
                        scope.launch { prefs.setDarkTheme(!isDarkTheme) }
                    },
                    onToggleLanguage = {
                        scope.launch { prefs.setPersian(!isPersian) }
                    },
                    onSetOfflineMode = { enabled ->
                        scope.launch { prefs.setOfflineMode(enabled) }
                    }
                )
            }
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    trySend(currentUser)
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(
    isDarkTheme: Boolean,
    isPersian: Boolean = true,
    isOfflineMode: Boolean = false,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSetOfflineMode: (Boolean) -> Unit = {},
    auth: FirebaseAuth = Firebase.auth
) {
    var authRefreshSignal by remember { mutableIntStateOf(0) }
    val currentUser by remember(auth, authRefreshSignal) {
        auth.authStateFlow()
    }.collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser ?: auth.currentUser

    when {
        user != null -> {
            val uid = user.uid
            val displayName = user.displayName ?: "Aurelius Founder"
            key(uid) {
                val vm: GlobalEmpireViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId).apply {
                                runCatching {
                                    firestoreSettings = firestoreSettings {
                                        setLocalCacheSettings(
                                            persistentCacheSettings {
                                                setSizeBytes(100L * 1024L * 1024L)
                                            }
                                        )
                                    }
                                }
                            }
                            GlobalEmpireViewModel(
                                readRepo = EmpireReadRepository(db, auth),
                                marketRepo = EmpireMarketRepository(db, auth),
                                bankRepo = EmpireBankingAndAssetsRepository(db, auth),
                                bizRepo = EmpireBusinessAndPoliticsRepository(db, auth),
                                currentUserId = uid,
                                initialDisplayName = displayName,
                                auth = auth,
                                isOfflineMode = false
                            )
                        }
                    }
                )
                DisposableEffect(uid) {
                    vm.onSessionAttached()
                    onDispose { vm.onSessionDetached() }
                }
                GlobalEmpireShell(
                    viewModel = vm,
                    currentUserId = uid,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage
                )
            }
        }

        isOfflineMode -> {
            val offlineUid = OfflineEmpireRepository.OFFLINE_UID
            val defaultName = if (isPersian) "فرمانده آفلاین" else "Offline Commander"
            key(offlineUid) {
                val vm: GlobalEmpireViewModel = viewModel(
                    key = offlineUid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            GlobalEmpireViewModel(
                                currentUserId = offlineUid,
                                initialDisplayName = defaultName,
                                auth = auth,
                                isOfflineMode = true,
                                offlineRepo = OfflineEmpireRepository(app)
                            )
                        }
                    }
                )
                DisposableEffect(offlineUid) {
                    vm.onSessionAttached()
                    onDispose { vm.onSessionDetached() }
                }
                GlobalEmpireShell(
                    viewModel = vm,
                    currentUserId = offlineUid,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage,
                    onExitOfflineToLogin = { onSetOfflineMode(false) }
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    onSetOfflineMode(false)
                    authRefreshSignal++
                },
                onPlayOffline = { onSetOfflineMode(true) },
                onToggleLanguage = onToggleLanguage
            )
        }
    }
}
