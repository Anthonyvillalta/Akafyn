package com.finanza.presentation.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.core.designsystem.components.BottomNavSection
import com.finanza.core.designsystem.components.FinanzaBottomBar
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.core.security.SessionManager
import com.finanza.core.security.SessionModel
import com.finanza.presentation.accounts.AccountsScreen
import com.finanza.presentation.auth.ForgotPasswordScreen
import com.finanza.presentation.auth.LoginScreen
import com.finanza.presentation.auth.RegisterScreen
import com.finanza.presentation.auth.ResetPasswordScreen
import com.finanza.presentation.budgets.BudgetsScreen
import com.finanza.presentation.credits.CreditsScreen
import com.finanza.presentation.dashboard.DashboardScreen
import com.finanza.presentation.insights.FinancialCalendarScreen
import com.finanza.presentation.insights.MonthlyInsightsScreen
import com.finanza.presentation.notifications.NotificationsScreen
import com.finanza.presentation.onboarding.GuidedTourSpotlightOverlay
import com.finanza.presentation.onboarding.GuidedTourTarget
import com.finanza.presentation.onboarding.OnboardingScreen
import com.finanza.presentation.onboarding.finanzaDashboardTourSteps
import com.finanza.presentation.payments.PayScreen
import com.finanza.presentation.personaldebts.PersonalDebtsScreen
import com.finanza.presentation.products.ProductsScreen
import com.finanza.presentation.profile.CategoriesScreen
import com.finanza.presentation.profile.MoreOptionsScreen
import com.finanza.presentation.profile.UserProfileScreen
import com.finanza.presentation.recurring.RecurringScreen
import com.finanza.presentation.savings.SavingsScreen
import com.finanza.presentation.splash.SplashScreen
import com.finanza.presentation.statistics.StatisticsScreen
import com.finanza.presentation.transactions.MovementsScreen
import com.finanza.presentation.transactions.QuickRegisterScreen
import com.finanza.presentation.transfers.TransfersScreen
import kotlinx.coroutines.launch
import java.net.URLDecoder

@Composable
fun FinanzaNavHost(
    sessionManager: SessionManager,
    preferencesDataStore: UserPreferencesDataStore,
    @Suppress("UNUSED_PARAMETER") rootPadding: PaddingValues,
    pendingDeepLinkRoute: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    pendingSharedReceiptUri: Uri? = null,
    onSharedReceiptConsumed: () -> Unit = {},
    onShowMessage: suspend (String) -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val session by sessionManager.sessionFlow.collectAsStateWithLifecycle(initialValue = SessionModel())
    val userPrefs by preferencesDataStore.preferences.collectAsStateWithLifecycle(initialValue = null)

    val tourBounds = remember { mutableStateMapOf<GuidedTourTarget, Rect>() }
    var isTourActive by remember { mutableStateOf(false) }
    var tourStepIndex by remember { mutableIntStateOf(0) }
    var dashboardLoaded by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val mainTabs = remember {
        setOf(
            FinanzaRoutes.DASHBOARD,
            FinanzaRoutes.MOVEMENTS,
            FinanzaRoutes.PRODUCTS,
            FinanzaRoutes.MORE_OPTIONS
        )
    }
    val authenticatedRoutes = remember {
        mainTabs + setOf(
            FinanzaRoutes.USER_PROFILE,
            FinanzaRoutes.STATISTICS,
            FinanzaRoutes.BUDGETS,
            FinanzaRoutes.QUICK_REGISTER,
            FinanzaRoutes.ACCOUNTS,
            FinanzaRoutes.TRANSFERS,
            FinanzaRoutes.PAY,
            FinanzaRoutes.CREDITS,
            FinanzaRoutes.SAVINGS,
            FinanzaRoutes.RECURRING,
            FinanzaRoutes.NOTIFICATIONS,
            FinanzaRoutes.NOTIFICATION_SETTINGS,
            FinanzaRoutes.CATEGORIES,
            FinanzaRoutes.CALENDAR,
            FinanzaRoutes.INSIGHTS,
            FinanzaRoutes.PERSONAL_DEBTS
        )
    }

    LaunchedEffect(session.isAuthenticated, currentRoute) {
        if (!session.isAuthenticated && currentRoute in authenticatedRoutes) {
            isTourActive = false
            navController.navigate(FinanzaRoutes.LOGIN) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    // Abre la pantalla destino cuando el usuario toca una notificación push del sistema
    LaunchedEffect(session.isAuthenticated, pendingDeepLinkRoute, currentRoute) {
        val target = pendingDeepLinkRoute
        if (session.isAuthenticated &&
            !target.isNullOrBlank() &&
            currentRoute != null &&
            currentRoute != FinanzaRoutes.SPLASH
        ) {
            onDeepLinkConsumed()
            if (currentRoute != target) {
                navController.navigate(target) {
                    launchSingleTop = true
                }
            }
        }
    }

    // Inicia el tour guiado automáticamente la primera vez que el Dashboard termina de cargar
    LaunchedEffect(userPrefs?.dashboardTourCompleted, currentRoute, dashboardLoaded) {
        val prefs = userPrefs
        if (prefs != null && !prefs.dashboardTourCompleted && currentRoute == FinanzaRoutes.DASHBOARD && dashboardLoaded) {
            tourStepIndex = 0
            isTourActive = true
        }
    }

    val finishTour: () -> Unit = {
        isTourActive = false
        scope.launch {
            preferencesDataStore.setDashboardTourCompleted(true)
        }
    }

    val navigateToTab: (String) -> Unit = { targetRoute ->
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showBottomBar = currentRoute in mainTabs
    val isFullBleedSplash = currentRoute == FinanzaRoutes.SPLASH || currentRoute == null

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = FinanzaTheme.colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    FinanzaBottomBar(
                        currentRoute = currentRoute,
                        onNavigate = { section: BottomNavSection ->
                            navigateToTab(section.route)
                        },
                        onQuickRegisterClick = {
                            navController.navigate(FinanzaRoutes.QUICK_REGISTER) {
                                launchSingleTop = true
                            }
                        },
                        onBottomBarBoundsChanged = { rect ->
                            tourBounds[GuidedTourTarget.BOTTOM_NAV] = rect
                        },
                        onCenterFabBoundsChanged = { rect ->
                            tourBounds[GuidedTourTarget.CENTER_FAB] = rect
                        }
                    )
                }
            }
        ) { innerPadding ->
            val navHostModifier = when {
                isFullBleedSplash -> Modifier.fillMaxSize()
                showBottomBar -> Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                else -> Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            }
            NavHost(
                navController = navController,
                startDestination = FinanzaRoutes.SPLASH,
                modifier = navHostModifier
            ) {
                composable(FinanzaRoutes.SPLASH) {
                    SplashScreen(
                        onNavigate = { target ->
                            navController.navigate(target) {
                                popUpTo(FinanzaRoutes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(FinanzaRoutes.ONBOARDING) {
                    OnboardingScreen(
                        onFinished = {
                            navController.navigate(FinanzaRoutes.LOGIN) {
                                popUpTo(FinanzaRoutes.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(FinanzaRoutes.LOGIN) {
                    LoginScreen(
                        onAuthenticated = {
                            navController.navigate(FinanzaRoutes.DASHBOARD) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onNavigateToRegister = { navController.navigate(FinanzaRoutes.REGISTER) },
                        onNavigateToForgotPassword = { navController.navigate(FinanzaRoutes.FORGOT_PASSWORD) },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.REGISTER) {
                    RegisterScreen(
                        onAuthenticated = {
                            navController.navigate(FinanzaRoutes.DASHBOARD) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onBackToLogin = { navController.popBackStack() }
                    )
                }

                composable(FinanzaRoutes.FORGOT_PASSWORD) {
                    ForgotPasswordScreen(
                        onBack = { navController.popBackStack() },
                        onCodeSent = { email ->
                            navController.navigate(FinanzaRoutes.resetPassword(email))
                        }
                    )
                }

                composable(
                    route = FinanzaRoutes.RESET_PASSWORD,
                    arguments = listOf(navArgument("email") { type = NavType.StringType })
                ) { entry ->
                    val rawEmail = entry.arguments?.getString("email").orEmpty()
                    val decodedEmail = runCatching { URLDecoder.decode(rawEmail, "UTF-8") }.getOrDefault(rawEmail)
                    ResetPasswordScreen(
                        email = decodedEmail,
                        onBack = { navController.popBackStack() },
                        onPasswordResetSuccess = {
                            navController.navigate(FinanzaRoutes.LOGIN) {
                                popUpTo(FinanzaRoutes.LOGIN) { inclusive = true }
                            }
                        },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.DASHBOARD) {
                    DashboardScreen(
                        onQuickRegister = { navController.navigate(FinanzaRoutes.QUICK_REGISTER) },
                        onOpenAccounts = { navController.navigate(FinanzaRoutes.ACCOUNTS) },
                        onOpenTransfers = { navController.navigate(FinanzaRoutes.TRANSFERS) },
                        onOpenPay = { navController.navigate(FinanzaRoutes.PAY) },
                        onOpenSavings = { navController.navigate(FinanzaRoutes.SAVINGS) },
                        onOpenRecurring = { navController.navigate(FinanzaRoutes.RECURRING) },
                        onOpenNotifications = { navController.navigate(FinanzaRoutes.NOTIFICATIONS) },
                        onOpenMovements = { navigateToTab(FinanzaRoutes.MOVEMENTS) },
                        onOpenStatistics = { navController.navigate(FinanzaRoutes.STATISTICS) },
                        onOpenProfile = { navController.navigate(FinanzaRoutes.USER_PROFILE) },
                        onOpenCalendar = { navController.navigate(FinanzaRoutes.CALENDAR) },
                        onOpenInsights = { navController.navigate(FinanzaRoutes.INSIGHTS) },
                        onOpenPersonalDebts = { navController.navigate(FinanzaRoutes.PERSONAL_DEBTS) },
                        isTourActive = isTourActive,
                        showSetupChecklist = userPrefs?.setupChecklistDismissed == false,
                        onRegisterTourBounds = { target, rect -> tourBounds[target] = rect },
                        onReplayTour = {
                            tourStepIndex = 0
                            isTourActive = true
                        },
                        onDismissChecklist = {
                            scope.launch { preferencesDataStore.setSetupChecklistDismissed(true) }
                        },
                        onDashboardContentReady = {
                            dashboardLoaded = true
                        }
                    )
                }

                composable(FinanzaRoutes.MOVEMENTS) {
                    MovementsScreen(
                        onQuickRegister = { navController.navigate(FinanzaRoutes.QUICK_REGISTER) },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.PRODUCTS) {
                    ProductsScreen(
                        onOpenAccounts = { navController.navigate(FinanzaRoutes.ACCOUNTS) },
                        onOpenBudgets = { navController.navigate(FinanzaRoutes.BUDGETS) },
                        onOpenSavings = { navController.navigate(FinanzaRoutes.SAVINGS) },
                        onOpenStatistics = { navController.navigate(FinanzaRoutes.STATISTICS) },
                        onOpenTransfers = { navController.navigate(FinanzaRoutes.TRANSFERS) },
                        onOpenCredits = { navController.navigate(FinanzaRoutes.CREDITS) },
                        onOpenRecurring = { navController.navigate(FinanzaRoutes.RECURRING) },
                        onOpenNotifications = { navController.navigate(FinanzaRoutes.NOTIFICATIONS) },
                        onOpenCalendar = { navController.navigate(FinanzaRoutes.CALENDAR) },
                        onOpenInsights = { navController.navigate(FinanzaRoutes.INSIGHTS) },
                        onOpenPersonalDebts = { navController.navigate(FinanzaRoutes.PERSONAL_DEBTS) }
                    )
                }

                composable(FinanzaRoutes.STATISTICS) {
                    StatisticsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.BUDGETS) {
                    BudgetsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.MORE_OPTIONS) {
                    MoreOptionsScreen(
                        onOpenAccounts = { navController.navigate(FinanzaRoutes.ACCOUNTS) },
                        onOpenTransfers = { navController.navigate(FinanzaRoutes.TRANSFERS) },
                        onOpenSavings = { navController.navigate(FinanzaRoutes.SAVINGS) },
                        onOpenRecurring = { navController.navigate(FinanzaRoutes.RECURRING) },
                        onOpenNotifications = { navController.navigate(FinanzaRoutes.NOTIFICATIONS) },
                        onOpenNotificationSettings = { navController.navigate(FinanzaRoutes.NOTIFICATION_SETTINGS) },
                        onOpenCategories = { navController.navigate(FinanzaRoutes.CATEGORIES) },
                        onOpenCredits = { navController.navigate(FinanzaRoutes.CREDITS) },
                        onOpenProfile = { navController.navigate(FinanzaRoutes.USER_PROFILE) },
                        onOpenCalendar = { navController.navigate(FinanzaRoutes.CALENDAR) },
                        onOpenInsights = { navController.navigate(FinanzaRoutes.INSIGHTS) },
                        onOpenPersonalDebts = { navController.navigate(FinanzaRoutes.PERSONAL_DEBTS) },
                        onStartGuidedTour = {
                            navigateToTab(FinanzaRoutes.DASHBOARD)
                            tourStepIndex = 0
                            isTourActive = true
                        },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.CATEGORIES) {
                    CategoriesScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.USER_PROFILE) {
                    UserProfileScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.QUICK_REGISTER) {
                    QuickRegisterScreen(
                        onBack = { navController.popBackStack() },
                        onCreateAccountClick = { navController.navigate(FinanzaRoutes.ACCOUNTS) },
                        onShowMessage = onShowMessage,
                        initialReceiptUri = pendingSharedReceiptUri,
                        onInitialReceiptConsumed = onSharedReceiptConsumed
                    )
                }

                composable(FinanzaRoutes.ACCOUNTS) {
                    AccountsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.TRANSFERS) {
                    TransfersScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.PAY) {
                    PayScreen(
                        onBack = { navController.popBackStack() },
                        onOpenAccounts = { navController.navigate(FinanzaRoutes.ACCOUNTS) },
                        onOpenRecurring = { navController.navigate(FinanzaRoutes.RECURRING) },
                        onOpenCredits = { navController.navigate(FinanzaRoutes.CREDITS) },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.CREDITS) {
                    CreditsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.SAVINGS) {
                    SavingsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.RECURRING) {
                    RecurringScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }

                composable(FinanzaRoutes.NOTIFICATIONS) {
                    NotificationsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage,
                        initialTab = 0
                    )
                }

                composable(FinanzaRoutes.NOTIFICATION_SETTINGS) {
                    NotificationsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage,
                        initialTab = 1
                    )
                }

                composable(FinanzaRoutes.CALENDAR) {
                    FinancialCalendarScreen(
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(FinanzaRoutes.INSIGHTS) {
                    MonthlyInsightsScreen(
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(FinanzaRoutes.PERSONAL_DEBTS) {
                    PersonalDebtsScreen(
                        onBack = { navController.popBackStack() },
                        onShowMessage = onShowMessage
                    )
                }
            }
        }

        // Overlay Spotlight del tour guiado cubriendo pantalla + barra inferior + botón +
        if (isTourActive && currentRoute == FinanzaRoutes.DASHBOARD) {
            GuidedTourSpotlightOverlay(
                steps = finanzaDashboardTourSteps,
                currentStepIndex = tourStepIndex,
                targetBounds = tourBounds,
                onNext = {
                    if (tourStepIndex < finanzaDashboardTourSteps.lastIndex) {
                        tourStepIndex += 1
                    } else {
                        finishTour()
                    }
                },
                onPrevious = {
                    if (tourStepIndex > 0) tourStepIndex -= 1
                },
                onSkip = finishTour,
                onDirectAction = { target ->
                    finishTour()
                    if (target == GuidedTourTarget.BALANCE_CARD) {
                        navController.navigate(FinanzaRoutes.ACCOUNTS)
                    }
                }
            )
        }
    }
}
