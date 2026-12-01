package com.bloodnetwork.bangladesh.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bloodnetwork.bangladesh.data.model.UserRole
import com.bloodnetwork.bangladesh.ui.components.DonorOnboardingCard
import com.bloodnetwork.bangladesh.ui.viewmodel.DonorOnboardingViewModel
import com.bloodnetwork.bangladesh.ui.viewmodel.OnboardingStep
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bloodnetwork.bangladesh.ui.LocalVmFactory
import com.bloodnetwork.bangladesh.ui.i18n.tr
import com.bloodnetwork.bangladesh.ui.navigation.Routes
import com.bloodnetwork.bangladesh.ui.viewmodel.AuthViewModel
import com.bloodnetwork.bangladesh.ui.viewmodel.NotificationsViewModel

data class DashboardAction(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
)

// Ordered by how often each is needed. Donor-only tiles (profile, matches) are hidden from requesters,
// who instead get one clear "Become a donor" entry: creating a donor profile upgrades their account.
@Composable
private fun dashboardActions(isDonor: Boolean): List<DashboardAction> = buildList {
    add(DashboardAction(tr("Find Blood", "রক্ত খুঁজুন"), tr("Search donors by blood group and area", "রক্তের গ্রুপ ও এলাকা অনুযায়ী দাতা খুঁজুন"), Icons.Filled.Search, Routes.FIND_BLOOD))
    add(DashboardAction(tr("Request Blood", "রক্তের অনুরোধ"), tr("Post a request and alert matching donors", "অনুরোধ পোস্ট করুন, মানানসই দাতারা জানবেন"), Icons.Filled.HealthAndSafety, Routes.REQUEST_BLOOD))
    add(DashboardAction(tr("My Requests", "আমার অনুরোধসমূহ"), tr("Track, edit or close your requests", "আপনার অনুরোধ দেখুন, সম্পাদনা বা বন্ধ করুন"), Icons.Filled.Assignment, Routes.MY_REQUESTS))
    if (isDonor) {
        add(DashboardAction(tr("Requests Near Me", "কাছাকাছি অনুরোধ"), tr("Open requests you can help with", "যে অনুরোধে আপনি সাহায্য করতে পারেন"), Icons.Filled.VolunteerActivism, Routes.NEARBY_REQUESTS))
        add(DashboardAction(tr("My Matches", "আমার মিল"), tr("Requests that need your blood group", "যে অনুরোধে আপনার রক্তের গ্রুপ দরকার"), Icons.Filled.Bloodtype, Routes.MY_MATCHES))
        add(DashboardAction(tr("Donor Profile", "দাতা প্রোফাইল"), tr("Blood group, area and availability", "রক্তের গ্রুপ, এলাকা ও প্রাপ্যতা"), Icons.Filled.Person, Routes.DONOR_PROFILE))
        add(DashboardAction(tr("Eligibility Check", "যোগ্যতা যাচাই"), tr("See if you can donate today", "আজ রক্ত দিতে পারবেন কিনা দেখুন"), Icons.Filled.WaterDrop, Routes.ELIGIBILITY))
    } else {
        add(DashboardAction(tr("Become a Donor", "দাতা হোন"), tr("Check eligibility and create a donor profile", "যোগ্যতা যাচাই করে দাতা প্রোফাইল তৈরি করুন"), Icons.Filled.WaterDrop, Routes.ELIGIBILITY))
    }
    add(DashboardAction(tr("Account", "অ্যাকাউন্ট"), tr("Photo, phone, email, password", "ছবি, ফোন, ইমেইল, পাসওয়ার্ড"), Icons.Filled.Settings, Routes.EDIT_PROFILE))
    add(DashboardAction(tr("About", "সম্পর্কে"), tr("About this app and its developer", "এই অ্যাপ ও ডেভেলপার সম্পর্কে"), Icons.Filled.Info, Routes.ABOUT))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonorDashboardScreen(
    onNavigate: (String) -> Unit,
    vm: AuthViewModel,
    onLogout: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val factory = LocalVmFactory.current
    val notifVm: NotificationsViewModel = viewModel(factory = factory)
    val notifState by notifVm.uiState.collectAsStateWithLifecycle()
    var showNotifSheet by remember { mutableStateOf(false) }

    // New donors are walked through eligibility -> profile -> availability. Only people who
    // registered as donors see it, and it disappears once all three are done.
    val onboardingVm: DonorOnboardingViewModel = viewModel(factory = factory)
    val onboarding by onboardingVm.state.collectAsStateWithLifecycle()
    val isDonor = state.user?.role == UserRole.Donor
    val actions = dashboardActions(isDonor)
    val showOnboarding = isDonor && (onboarding.loading || (onboarding.known && onboarding.step != OnboardingStep.Done))
    val highlightedRoute = if (showOnboarding && onboarding.known) {
        if (onboarding.step == OnboardingStep.Eligibility) Routes.ELIGIBILITY else Routes.DONOR_PROFILE
    } else null

    LaunchedEffect(Unit) { notifVm.loadUnreadCount() }
    // Coming back from the eligibility / profile screens: re-read progress so the next step shows.
    LifecycleResumeEffect(isDonor) {
        if (isDonor) onboardingVm.refresh()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Blood Network BD", "ব্লাড নেটওয়ার্ক বিডি")) },
                actions = {
                    BadgedBox(
                        badge = { com.bloodnetwork.bangladesh.ui.components.AnimatedCountBadge(notifState.unreadCount) },
                    ) {
                        IconButton(onClick = { showNotifSheet = true }) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = tr("Notifications", "নোটিফিকেশন"),
                            )
                        }
                    }
                    com.bloodnetwork.bangladesh.ui.components.AccountOverflowMenu(onLogout = onLogout)
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isProfileRefreshing,
            onRefresh = {
                vm.refreshProfile()
                notifVm.loadUnreadCount()
                if (isDonor) onboardingVm.refresh()
            },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp), // room for the AI assistant button
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.meLoadFailed) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                tr("Couldn't load your profile.", "প্রোফাইল লোড করা যায়নি।"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            androidx.compose.material3.TextButton(onClick = { vm.refreshProfile() }) {
                                Text(tr("Retry", "আবার চেষ্টা"))
                            }
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    com.bloodnetwork.bangladesh.ui.components.Avatar(
                        photoUrl = state.user?.photoUrl,
                        donorName = state.user?.firstName.orEmpty(),
                        size = 48.dp,
                    )
                    Column {
                        Text(
                            text = "${tr("Welcome", "স্বাগতম")}${state.user?.let { ", ${it.firstName}" } ?: ""}",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            if (isDonor) tr("Donor account", "দাতা অ্যাকাউন্ট") else tr("Requester account", "অনুরোধকারী অ্যাকাউন্ট"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (showOnboarding) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    DonorOnboardingCard(state = onboarding, onNavigate = onNavigate)
                }
            }
            items(actions) { action ->
                ActionCard(action, onNavigate, highlight = action.route == highlightedRoute)
            }
        }
        }
    }

    if (showNotifSheet) {
        NotificationBottomSheet(
            vm = notifVm,
            onDismiss = {
                showNotifSheet = false
                notifVm.loadUnreadCount()
            },
            onNavigate = onNavigate,
        )
    }
}

@Composable
fun ActionCard(action: DashboardAction, onNavigate: (String) -> Unit, highlight: Boolean = false) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val containerColor by animateColorAsState(
        targetValue = if (isPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        label = "cardColor",
    )

    Card(
        onClick = { onNavigate(action.route) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 132.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 4.dp),
        border = if (highlight) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (highlight) {
                Text(
                    tr("NEXT STEP", "পরবর্তী ধাপ"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(action.title, style = MaterialTheme.typography.titleMedium)
            Text(
                action.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2,
            )
        }
    }
}
