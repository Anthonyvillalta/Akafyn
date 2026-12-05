package com.finanza

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.core.notifications.FinanzaNotificationHelper
import com.finanza.core.notifications.NotificationSyncCoordinator
import com.finanza.core.security.BiometricLockManager
import com.finanza.core.security.BiometricLockOverlay
import com.finanza.core.security.SessionManager
import com.finanza.core.security.SessionModel
import com.finanza.presentation.navigation.FinanzaNavHost
import com.finanza.presentation.navigation.FinanzaRoutes
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var preferencesDataStore: UserPreferencesDataStore

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var notificationSyncCoordinator: NotificationSyncCoordinator

    @Inject
    lateinit var financialEventsBus: FinancialEventsBus

    private val pendingDeepLinkRoute = mutableStateOf<String?>(null)
    private val pendingSharedReceiptUri = mutableStateOf<Uri?>(null)
    private val biometricLockRequested = mutableStateOf(true)
    private var wentToBackgroundAtMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val snackbarHostState = remember { SnackbarHostState() }
            val snackbarScope = rememberCoroutineScope()
            val session by sessionManager.sessionFlow.collectAsStateWithLifecycle(initialValue = SessionModel())
            val userPrefs by preferencesDataStore.preferences.collectAsStateWithLifecycle(initialValue = null)
            val deepLinkRoute by pendingDeepLinkRoute
            val sharedReceiptUri by pendingSharedReceiptUri
            val lockRequested by biometricLockRequested
            var biometricError by remember { mutableStateOf<String?>(null) }

            val showSnackbarNonBlocking: (String) -> Unit = { msg ->
                snackbarScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg)
                }
            }

            // Protege pantalla en multitarea (FLAG_SECURE) cuando el usuario activa la opción de privacidad
            LaunchedEffect(userPrefs?.privacyScreenEnabled) {
                if (userPrefs?.privacyScreenEnabled == true) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val shouldShowBiometricGate = session.isAuthenticated &&
                userPrefs?.biometricLockEnabled == true &&
                lockRequested &&
                BiometricLockManager.isAvailable(this@MainActivity)

            val launchBiometricPrompt: () -> Unit = {
                biometricError = null
                BiometricLockManager.authenticate(
                    activity = this@MainActivity,
                    onSuccess = {
                        biometricError = null
                        biometricLockRequested.value = false
                    },
                    onError = { err ->
                        biometricError = err
                    }
                )
            }

            LaunchedEffect(shouldShowBiometricGate) {
                if (shouldShowBiometricGate) {
                    delay(200)
                    launchBiometricPrompt()
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                snackbarScope.launch {
                    preferencesDataStore.setPushPermissionPrompted(true)
                    if (granted) {
                        notificationSyncCoordinator.syncNow(triggerServerCheck = true)
                    }
                }
            }

            // Solicita el permiso nativo POST_NOTIFICATIONS (Android 13+) una vez iniciada la sesión
            LaunchedEffect(session.isAuthenticated, userPrefs?.pushPermissionPrompted, shouldShowBiometricGate) {
                val prefs = userPrefs
                if (session.isAuthenticated &&
                    !shouldShowBiometricGate &&
                    prefs != null &&
                    !prefs.pushPermissionPrompted &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !FinanzaNotificationHelper.hasPushPermission(this@MainActivity)
                ) {
                    delay(800)
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            // Activa la sincronización periódica (WorkManager) y revisa alertas al abrir la app
            LaunchedEffect(session.isAuthenticated) {
                if (session.isAuthenticated) {
                    notificationSyncCoordinator.syncNow(triggerServerCheck = true)
                } else {
                    biometricLockRequested.value = false
                    notificationSyncCoordinator.onLoggedOut()
                }
            }

            // Ante cualquier cambio financiero (gasto, presupuesto, saldo negativo), revisa alertas al instante
            LaunchedEffect(session.isAuthenticated) {
                if (!session.isAuthenticated) return@LaunchedEffect
                financialEventsBus.events.collect {
                    notificationSyncCoordinator.syncNow(triggerServerCheck = true)
                }
            }

            LaunchedEffect(Unit) {
                sessionManager.sessionExpiredEvents.collect { reason ->
                    showSnackbarNonBlocking(reason)
                }
            }

            FinanzaTheme(darkTheme = false) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.navigationBarsPadding()
                            )
                        }
                    ) { innerPadding ->
                        FinanzaNavHost(
                            sessionManager = sessionManager,
                            preferencesDataStore = preferencesDataStore,
                            rootPadding = innerPadding,
                            pendingDeepLinkRoute = deepLinkRoute,
                            onDeepLinkConsumed = { pendingDeepLinkRoute.value = null },
                            pendingSharedReceiptUri = sharedReceiptUri,
                            onSharedReceiptConsumed = { pendingSharedReceiptUri.value = null },
                            onShowMessage = { msg -> showSnackbarNonBlocking(msg) }
                        )
                    }

                    if (shouldShowBiometricGate) {
                        BiometricLockOverlay(
                            errorText = biometricError,
                            onUnlockClick = launchBiometricPrompt
                        )
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        wentToBackgroundAtMs = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        if (wentToBackgroundAtMs > 0L && (System.currentTimeMillis() - wentToBackgroundAtMs) > 5_000L) {
            biometricLockRequested.value = true
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val route = intent.getStringExtra(FinanzaNotificationHelper.EXTRA_OPEN_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingDeepLinkRoute.value = route
            intent.removeExtra(FinanzaNotificationHelper.EXTRA_OPEN_ROUTE)
        }

        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            val sharedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (sharedUri != null) {
                pendingSharedReceiptUri.value = sharedUri
                pendingDeepLinkRoute.value = FinanzaRoutes.QUICK_REGISTER
            }
        }
    }
}
