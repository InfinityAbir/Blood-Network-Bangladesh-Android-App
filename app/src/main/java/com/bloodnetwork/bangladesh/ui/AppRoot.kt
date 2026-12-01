package com.bloodnetwork.bangladesh.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bloodnetwork.bangladesh.data.BloodNetworkRepository
import com.bloodnetwork.bangladesh.ui.navigation.Routes
import com.bloodnetwork.bangladesh.ui.screens.ChatbotScreen
import com.bloodnetwork.bangladesh.ui.screens.DonorDashboardScreen
import com.bloodnetwork.bangladesh.ui.screens.DonorProfileScreen
import com.bloodnetwork.bangladesh.ui.screens.AboutScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminAnalyticsScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminDashboardScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminEligibilityQuestionsScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminSystemSettingsScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminUserManagementScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminReportsScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminBloodRequestsScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminMatchesScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminAuditLogsScreen
import com.bloodnetwork.bangladesh.ui.screens.AdminSettingsScreen
import com.bloodnetwork.bangladesh.ui.screens.EditProfileScreen
import com.bloodnetwork.bangladesh.ui.screens.EligibilityScreen
import com.bloodnetwork.bangladesh.ui.screens.FindBloodScreen
import com.bloodnetwork.bangladesh.ui.screens.LandingScreen
import com.bloodnetwork.bangladesh.ui.screens.NotificationsScreen
import com.bloodnetwork.bangladesh.ui.screens.RequestBloodScreen
import com.bloodnetwork.bangladesh.ui.screens.MyRequestsScreen
import com.bloodnetwork.bangladesh.ui.screens.NearbyRequestsScreen
import kotlinx.coroutines.async
import com.bloodnetwork.bangladesh.ui.screens.DonorMatchesScreen
import com.bloodnetwork.bangladesh.ui.screens.RequestDetailsScreen
import com.bloodnetwork.bangladesh.ui.screens.auth.LoginScreen
import com.bloodnetwork.bangladesh.ui.screens.auth.RegisterScreen
import com.bloodnetwork.bangladesh.ui.viewmodel.AuthViewModel
import com.bloodnetwork.bangladesh.ui.viewmodel.ChatbotViewModel

private const val ANIM_DURATION = 300

@Composable
fun AppRoot(
    repository: BloodNetworkRepository,
    initialDeepLink: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val factory = remember(repository) { VmFactory(repository) }

    val authVm: AuthViewModel = viewModel(factory = factory)

    // Read synchronously from EncryptedSharedPreferences (initialized in TokenStore ctor)
    // so the correct start destination is known on the very first frame — no flash of
    // the wrong dashboard while flows emit.
    val start = remember {
        val loggedIn = repository.isLoggedInSync()
        val role = repository.currentUserRoleSync()
        if (loggedIn && role == com.bloodnetwork.bangladesh.data.model.UserRole.Admin) Routes.ADMIN_DASHBOARD
        else if (loggedIn) Routes.DONOR_DASHBOARD
        else Routes.LANDING
    }

    // Every in-app navigation goes through here. Ignoring taps while the current screen is still
    // animating in/out (not RESUMED) stops a quick double tap from stacking the same screen twice,
    // and launchSingleTop stops re-opening the screen already on top.
    val navigate: (String) -> Unit = remember(navController) {
        { route ->
            if (navController.currentBackStackEntry?.lifecycle?.currentState == androidx.lifecycle.Lifecycle.State.RESUMED) {
                navController.navigate(route) { launchSingleTop = true }
            }
        }
    }
    val dashboardRoute = {
        if (repository.currentUserRoleSync() == com.bloodnetwork.bangladesh.data.model.UserRole.Admin) Routes.ADMIN_DASHBOARD
        else Routes.DONOR_DASHBOARD
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    // The assistant button floats over content, so keep it off screens where it would sit on
    // top of form fields / submit buttons, and off admin screens (the assistant is for members).
    val chatFabHiddenRoutes = setOf(
        Routes.CHATBOT, Routes.LOGIN, Routes.REGISTER, Routes.EDIT_PROFILE,
        Routes.REQUEST_BLOOD, Routes.DONOR_PROFILE, Routes.ELIGIBILITY,
        Routes.VERIFY_EMAIL, Routes.FORGOT_PASSWORD, Routes.GOOGLE_COMPLETE, Routes.FIRST_LOGIN_CHANGE,
    )
    val showChatFab = currentRoute != null &&
        currentRoute !in chatFabHiddenRoutes &&
        !currentRoute.startsWith("admin_") &&
        !currentRoute.startsWith(Routes.REQUEST_DETAILS)

    // A refresh token the server rejected (expired, revoked by a sign-in elsewhere, account
    // deleted) clears the stored session. Without this the user stayed on a stale signed-in
    // screen showing "Session expired" with a Retry button that could never work.
    val signedIn by repository.isLoggedIn.collectAsStateWithLifecycle(initialValue = repository.isLoggedInSync())
    var wasSignedIn by remember { mutableStateOf(signedIn) }
    var sessionLost by remember { mutableStateOf(false) }
    // Logout clears the tokens only after a best-effort server call (slow on a cold Render start),
    // so the landing page must not bounce the user back to the dashboard in the meantime.
    var loggingOut by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(signedIn) {
        if (!signedIn) loggingOut = false
        if (wasSignedIn && !signedIn) sessionLost = true
        if (signedIn) sessionLost = false
        wasSignedIn = signedIn
    }
    // Kept separate from the effect above on purpose: on a cold start the session can be lost
    // (refresh rejected) before NavHost has produced a route, and a one-shot check at that moment
    // would find no route and never redirect. Waiting for a route makes it reliable.
    androidx.compose.runtime.LaunchedEffect(sessionLost, currentRoute) {
        if (sessionLost && currentRoute != null) {
            val publicRoutes = setOf(
                Routes.LANDING, Routes.LOGIN, Routes.REGISTER, Routes.FIND_BLOOD,
                Routes.ELIGIBILITY, Routes.CHATBOT, Routes.ABOUT,
                Routes.VERIFY_EMAIL, Routes.FORGOT_PASSWORD, Routes.GOOGLE_COMPLETE,
            )
            if (currentRoute !in publicRoutes) {
                navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
            }
            sessionLost = false
        }
    }

    // Fix for the free-tier server's ~50 s cold start: ping it as soon as the app opens, so it is
    // usually awake by the time the user taps Login or Search. If it takes more than a few seconds,
    // a small banner explains the wait instead of leaving a spinner unexplained.
    var serverWaking by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val ping = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).async { repository.warmUpServer() }
        val quick = kotlinx.coroutines.withTimeoutOrNull(3_000) { ping.await() }
        if (quick == null) {
            serverWaking = true
            kotlinx.coroutines.withTimeoutOrNull(90_000) { ping.await() }
            serverWaking = false
        }
    }

    // Admin accounts still on their seeded password must set their own first (the website already
    // enforces this; the app used to let them straight in).
    val authUi by authVm.uiState.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(authUi.user?.mustChangePassword, currentRoute) {
        if (authUi.user?.mustChangePassword == true && currentRoute != null && currentRoute != Routes.FIRST_LOGIN_CHANGE) {
            navController.navigate(Routes.FIRST_LOGIN_CHANGE) { popUpTo(0) { inclusive = true } }
        }
    }

    androidx.compose.runtime.LaunchedEffect(initialDeepLink) {
        if (initialDeepLink != null) {
            if (repository.isLoggedInSync()) navController.navigate(initialDeepLink)
            // Consumed either way, so a later tap on the same notification type navigates again.
            onDeepLinkConsumed()
        }
    }

    CompositionLocalProvider(LocalVmFactory provides factory) {
        Scaffold(
            floatingActionButton = {
                // Guests only get a sign-in wall in the assistant, so the button is for signed-in members.
                if (showChatFab && signedIn && repository.currentUserRoleSync() != com.bloodnetwork.bangladesh.data.model.UserRole.Admin) {
                    FloatingActionButton(
                        onClick = { navigate(Routes.CHATBOT) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = com.bloodnetwork.bangladesh.ui.i18n.tr("AI Assistant", "এআই সহকারী"))
                    }
                }
            },
        ) { innerPadding ->
          androidx.compose.foundation.layout.Box {
            NavHost(
                navController = navController,
                startDestination = start,
                // Insets are handled once, here, for every screen:
                //  - consumeWindowInsets(innerPadding): the status/navigation bar space is already applied as
                //    padding, so each screen's own Scaffold/TopAppBar must not add it a second time (that
                //    double padding left a large empty gap above every title).
                //  - imePadding(): shrinks the visible area by the keyboard's height, so the focused field -
                //    and the suggestion list under a dropdown - can be scrolled into view above the keyboard
                //    instead of being drawn behind it. It must wrap the screens (not sit after a screen's
                //    verticalScroll, where it only pads the content and leaves the viewport under the keyboard).
                modifier = androidx.compose.ui.Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
                enterTransition = { fadeIn(tween(ANIM_DURATION)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(ANIM_DURATION)) },
                exitTransition = { fadeOut(tween(ANIM_DURATION)) },
                popEnterTransition = { fadeIn(tween(ANIM_DURATION)) },
                popExitTransition = { fadeOut(tween(ANIM_DURATION)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(ANIM_DURATION)) },
            ) {
                composable(Routes.LANDING) {
                    // A signed-in user who backs out of a screen they reached through a sign-in detour
                    // (Find Blood -> Login -> Request Blood) would otherwise land on the guest welcome page
                    // with Login / Create Account buttons. Send them to their dashboard instead.
                    androidx.compose.runtime.LaunchedEffect(signedIn, loggingOut) {
                        if (signedIn && !loggingOut) navController.navigate(dashboardRoute()) { popUpTo(0) { inclusive = true } }
                    }
                    LandingScreen(onNavigate = navigate)
                }
                composable(Routes.LOGIN) {
                    LoginScreen(
                        onNavigate = navigate,
                        vm = authVm,
                        onLoggedIn = {
                            val user = authVm.uiState.value.user
                            val redirect = authVm.pendingRedirectRoute
                            authVm.pendingRedirectRoute = null
                            if (redirect != null) {
                                // Came from a specific in-progress action (e.g. Request Blood on a
                                // donor's card) — only drop Login itself, so back still returns to
                                // wherever that action started (Find Blood), not a dead end.
                                navController.navigate(redirect) { popUpTo(Routes.LOGIN) { inclusive = true } }
                            } else {
                                val dest = if (user?.role == com.bloodnetwork.bangladesh.data.model.UserRole.Admin) Routes.ADMIN_DASHBOARD else Routes.DONOR_DASHBOARD
                                navController.navigate(dest) { popUpTo(Routes.LANDING) { inclusive = true } }
                            }
                        },
                        onBack = {
                            authVm.pendingRedirectRoute = null
                            navController.popBackStack()
                        },
                        onNeedsEmailCode = { navigate(Routes.VERIFY_EMAIL) },
                        onNeedsGooglePhone = { navigate(Routes.GOOGLE_COMPLETE) },
                        onForgotPassword = { navigate(Routes.FORGOT_PASSWORD) },
                    )
                }
                composable(Routes.REGISTER) {
                    RegisterScreen(
                        onNavigate = navigate,
                        vm = authVm,
                        onRegistered = {
                            val user = authVm.uiState.value.user
                            val redirect = authVm.pendingRedirectRoute
                            authVm.pendingRedirectRoute = null
                            if (redirect != null) {
                                navController.navigate(redirect) { popUpTo(Routes.LOGIN) { inclusive = true } }
                            } else {
                                val dest = if (user?.role == com.bloodnetwork.bangladesh.data.model.UserRole.Admin) Routes.ADMIN_DASHBOARD else Routes.DONOR_DASHBOARD
                                navController.navigate(dest) { popUpTo(Routes.LANDING) { inclusive = true } }
                            }
                        },
                        onBack = { navController.popBackStack() },
                        onNeedsEmailCode = { navigate(Routes.VERIFY_EMAIL) },
                        onNeedsGooglePhone = { navigate(Routes.GOOGLE_COMPLETE) },
                    )
                }
                composable(Routes.VERIFY_EMAIL) {
                    com.bloodnetwork.bangladesh.ui.screens.auth.VerifyEmailScreen(
                        vm = authVm,
                        onBack = { navController.popBackStack() },
                        onVerified = { navController.navigate(dashboardRoute()) { popUpTo(0) { inclusive = true } } },
                    )
                }
                composable(Routes.FORGOT_PASSWORD) {
                    com.bloodnetwork.bangladesh.ui.screens.auth.ForgotPasswordScreen(
                        onBack = { navController.popBackStack() },
                        onDone = { navController.popBackStack() },
                    )
                }
                composable(Routes.GOOGLE_COMPLETE) {
                    com.bloodnetwork.bangladesh.ui.screens.auth.GoogleCompleteScreen(
                        vm = authVm,
                        onBack = { navController.popBackStack() },
                        onSignedIn = { navController.navigate(dashboardRoute()) { popUpTo(0) { inclusive = true } } },
                    )
                }
                composable(Routes.FIRST_LOGIN_CHANGE) {
                    com.bloodnetwork.bangladesh.ui.screens.auth.FirstLoginChangeScreen(
                        vm = authVm,
                        // The server signs out every session after a password change, so sign in again.
                        onDone = {
                            loggingOut = true
                            authVm.logout()
                            navController.navigate(Routes.LOGIN) { popUpTo(0) { inclusive = true } }
                        },
                        onLogout = {
                            loggingOut = true
                            authVm.logout()
                            navController.navigate(Routes.LANDING) { popUpTo(0) { inclusive = true } }
                        },
                    )
                }
                composable(Routes.NEARBY_REQUESTS) {
                    val donorProfile by repository.currentDonorProfile.collectAsStateWithLifecycle()
                    NearbyRequestsScreen(
                        onBack = { navController.popBackStack() },
                        canVolunteer = authUi.user?.role == com.bloodnetwork.bangladesh.data.model.UserRole.Donor,
                        defaultBloodGroup = null,
                        defaultDistrictId = donorProfile?.districtId?.takeIf { it.isNotBlank() },
                        defaultDistrictName = donorProfile?.districtName?.takeIf { it.isNotBlank() },
                    )
                }
                composable(Routes.FIND_BLOOD) {
                    FindBloodScreen(onNavigate = navigate, onBack = { navController.popBackStack() }, authVm = authVm)
                }
                composable(Routes.REQUEST_BLOOD) {
                    RequestBloodScreen(
                        onBack = { navController.popBackStack() },
                        authVm = authVm,
                        // After posting, show the request in the user's list (where matches and status live)
                        // instead of leaving them on a half-cleared form.
                        onSubmitted = {
                            navController.navigate(Routes.MY_REQUESTS) {
                                popUpTo(Routes.REQUEST_BLOOD) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }
                composable(Routes.MY_REQUESTS) {
                    MyRequestsScreen(onNavigate = navigate, onBack = { navController.popBackStack() })
                }
                composable(Routes.MY_MATCHES) {
                    DonorMatchesScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    "${Routes.REQUEST_DETAILS}/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("id") ?: return@composable
                    RequestDetailsScreen(requestId = id, onBack = { navController.popBackStack() })
                }
                composable(Routes.ELIGIBILITY) {
                    EligibilityScreen(onNavigate = navigate, onBack = { navController.popBackStack() })
                }
                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(onNavigate = navigate, onBack = { navController.popBackStack() })
                }
                composable(Routes.DONOR_DASHBOARD) {
                    DonorDashboardScreen(
                        onNavigate = navigate,
                        vm = authVm,
                        onLogout = {
                            loggingOut = true
                            authVm.logout()
                            navController.navigate(Routes.LANDING) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                }
                composable(Routes.DONOR_PROFILE) {
                    DonorProfileScreen(onNavigate = navigate, onBack = { navController.popBackStack() })
                }
                composable(Routes.CHATBOT) {
                    val vm: ChatbotViewModel = viewModel(factory = factory)
                    ChatbotScreen(
                        onBack = { navController.popBackStack() },
                        vm = vm,
                        onSignIn = { navigate(Routes.LOGIN) },
                    )
                }
                composable(Routes.EDIT_PROFILE) {
                    EditProfileScreen(
                        onNavigate = navigate,
                        onBack = { navController.popBackStack() },
                        authVm = authVm,
                        onAccountDeleted = {
                            loggingOut = true
                            navController.navigate(Routes.LANDING) { popUpTo(0) { inclusive = true } }
                        },
                    )
                }
                composable(Routes.ADMIN_DASHBOARD) {
                    AdminDashboardScreen(
                        onNavigate = navigate,
                        onBack = { navController.popBackStack() },
                        onLogout = {
                            loggingOut = true
                            authVm.logout()
                            navController.navigate(Routes.LANDING) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                }
                composable(Routes.ADMIN_ANALYTICS) {
                    AdminAnalyticsScreen(onBack = { navController.popBackStack() })
                }
                composable(
                    "${Routes.ADMIN_USERS}?role={role}&verify={verify}",
                    arguments = listOf(
                        navArgument("role") { type = NavType.StringType; nullable = true; defaultValue = null },
                        navArgument("verify") { type = NavType.StringType; nullable = true; defaultValue = null },
                    ),
                ) { backStackEntry ->
                    AdminUserManagementScreen(
                        onNavigate = navigate,
                        onBack = { navController.popBackStack() },
                        initialRole = backStackEntry.arguments?.getString("role"),
                        initialVerification = backStackEntry.arguments?.getString("verify"),
                    )
                }
                composable(
                    "${Routes.ADMIN_REPORTS}?status={status}",
                    arguments = listOf(navArgument("status") { type = NavType.StringType; nullable = true; defaultValue = null }),
                ) { backStackEntry ->
                    AdminReportsScreen(
                        onNavigate = navigate,
                        onBack = { navController.popBackStack() },
                        initialStatus = backStackEntry.arguments?.getString("status"),
                    )
                }
                composable(
                    "${Routes.ADMIN_BLOOD_REQUESTS}?status={status}",
                    arguments = listOf(navArgument("status") { type = NavType.StringType; nullable = true; defaultValue = null }),
                ) { backStackEntry ->
                    AdminBloodRequestsScreen(
                        onBack = { navController.popBackStack() },
                        initialStatus = backStackEntry.arguments?.getString("status"),
                    )
                }
                composable(
                    "${Routes.ADMIN_MATCHES}?response={response}",
                    arguments = listOf(navArgument("response") { type = NavType.StringType; nullable = true; defaultValue = null }),
                ) { backStackEntry ->
                    AdminMatchesScreen(
                        onBack = { navController.popBackStack() },
                        initialResponse = backStackEntry.arguments?.getString("response"),
                    )
                }
                composable(Routes.ADMIN_AUDIT_LOGS) {
                    AdminAuditLogsScreen(onNavigate = navigate, onBack = { navController.popBackStack() })
                }
                composable(Routes.ADMIN_SETTINGS) {
                    AdminSettingsScreen(onNavigate = navigate, onBack = { navController.popBackStack() }, vm = authVm)
                }
                composable(Routes.ADMIN_ELIGIBILITY_QUESTIONS) {
                    AdminEligibilityQuestionsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.ADMIN_SYSTEM_SETTINGS) {
                    AdminSystemSettingsScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.ABOUT) {
                    val authState by authVm.uiState.collectAsStateWithLifecycle()
                    AboutScreen(
                        onBack = { navController.popBackStack() },
                        isAdmin = authState.user?.role == com.bloodnetwork.bangladesh.data.model.UserRole.Admin,
                    )
                }
            }
            // Offline: one clear message at the top of every screen instead of spinners and raw
            // network errors. It disappears by itself when the connection is back.
            val online by com.bloodnetwork.bangladesh.ui.util.rememberIsOnline()
            androidx.compose.animation.AnimatedVisibility(
                visible = !online,
                modifier = androidx.compose.ui.Modifier
                    .align(androidx.compose.ui.Alignment.TopCenter)
                    .padding(innerPadding),
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
            ) {
                OfflineBanner()
            }
            if (serverWaking && online) {
                ServerWakingBanner(
                    modifier = androidx.compose.ui.Modifier
                        .align(androidx.compose.ui.Alignment.BottomCenter)
                        .padding(innerPadding)
                        .padding(16.dp),
                )
            }
          }
        }
    }
}

@Composable
private fun OfflineBanner() {
    androidx.compose.material3.Surface(
        modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
        shadowElevation = 4.dp,
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            Icon(androidx.compose.material.icons.Icons.Filled.WifiOff, contentDescription = null, modifier = androidx.compose.ui.Modifier.size(20.dp))
            androidx.compose.foundation.layout.Column {
                androidx.compose.material3.Text(
                    com.bloodnetwork.bangladesh.ui.i18n.tr("No internet connection", "ইন্টারনেট সংযোগ নেই"),
                    style = MaterialTheme.typography.titleSmall,
                )
                androidx.compose.material3.Text(
                    com.bloodnetwork.bangladesh.ui.i18n.tr(
                        "Turn on mobile data or Wi-Fi. The app will reconnect automatically.",
                        "মোবাইল ডেটা বা ওয়াই-ফাই চালু করুন। সংযোগ এলে অ্যাপ নিজেই আবার যুক্ত হবে।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ServerWakingBanner(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    androidx.compose.material3.Surface(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 4.dp,
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = androidx.compose.ui.Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = androidx.compose.ui.Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.inverseOnSurface,
            )
            androidx.compose.material3.Text(
                com.bloodnetwork.bangladesh.ui.i18n.tr(
                    "Connecting to the server… the first visit after a while can take up to a minute.",
                    "সার্ভারের সাথে সংযোগ হচ্ছে… কিছুক্ষণ পর প্রথমবার খুলতে এক মিনিট পর্যন্ত লাগতে পারে।",
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
