package com.bloodnetwork.bangladesh.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bloodnetwork.bangladesh.data.model.BloodGroup
import com.bloodnetwork.bangladesh.data.model.PublicBloodRequestDto
import com.bloodnetwork.bangladesh.data.model.Urgency
import com.bloodnetwork.bangladesh.data.prefs.AppLanguage
import com.bloodnetwork.bangladesh.ui.LocalVmFactory
import com.bloodnetwork.bangladesh.ui.components.BloodGroupChips
import com.bloodnetwork.bangladesh.ui.components.EmptyState
import com.bloodnetwork.bangladesh.ui.components.PickerField
import com.bloodnetwork.bangladesh.ui.components.PrimaryButton
import com.bloodnetwork.bangladesh.ui.components.SkeletonCard
import com.bloodnetwork.bangladesh.ui.i18n.LocalAppLanguage
import com.bloodnetwork.bangladesh.ui.i18n.tr
import com.bloodnetwork.bangladesh.ui.theme.BloodRed
import com.bloodnetwork.bangladesh.ui.util.ShareRequest
import com.bloodnetwork.bangladesh.ui.viewmodel.LocationViewModel
import com.bloodnetwork.bangladesh.ui.viewmodel.NearbyRequestsViewModel

/**
 * Open requests a donor can browse and offer to help with, even if the matching engine didn't
 * pick them. "I can donate" works like accepting a match: the requester is told and gets the
 * donor's number. Contact details of the requester are never shown here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyRequestsScreen(onBack: () -> Unit, canVolunteer: Boolean, defaultBloodGroup: BloodGroup?, defaultDistrictId: String?, defaultDistrictName: String?) {
    val factory = LocalVmFactory.current
    val vm: NearbyRequestsViewModel = viewModel(factory = factory)
    val locVm: LocationViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val locState by locVm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val bangla = LocalAppLanguage.current == AppLanguage.Bangla
    val snackbar = remember { SnackbarHostState() }
    var confirmTarget by remember { mutableStateOf<PublicBloodRequestDto?>(null) }
    var districtName by remember { mutableStateOf(defaultDistrictName) }
    val successMsg = tr(
        "Thank you! The requester has been told and can now see your number. You'll find their number in My Matches.",
        "ধন্যবাদ! অনুরোধকারীকে জানানো হয়েছে, তিনি এখন আপনার নম্বর দেখতে পাবেন। তার নম্বর 'আমার মিল'-এ পাবেন।",
    )

    LaunchedEffect(Unit) {
        locVm.loadAllDistricts()
        if (state.requests.isEmpty()) vm.load(defaultBloodGroup, defaultDistrictId)
    }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); vm.messageShown() }
    }

    confirmTarget?.let { req ->
        AlertDialog(
            onDismissRequest = { confirmTarget = null },
            title = { Text(tr("Offer to donate?", "রক্ত দিতে চান?")) },
            text = {
                Text(
                    tr(
                        "The requester will be notified and will see your phone number so they can call you. Only offer if you can go to ${req.hospitalName} by ${req.requiredBy.take(10)}.",
                        "অনুরোধকারীকে জানানো হবে এবং তিনি আপনার ফোন নম্বর দেখে কল করতে পারবেন। ${req.requiredBy.take(10)} তারিখের মধ্যে ${req.hospitalName}-এ যেতে পারলে তবেই রাজি হন।",
                    ),
                )
            },
            confirmButton = { TextButton(onClick = { confirmTarget = null; vm.volunteer(req.id, successMsg) }) { Text(tr("Yes, I can donate", "হ্যাঁ, দিতে পারব")) } },
            dismissButton = { TextButton(onClick = { confirmTarget = null }) { Text(tr("Cancel", "বাতিল")) } },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Requests near me", "কাছাকাছি অনুরোধ")) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "পেছনে")) } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { vm.load(refresh = true) },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            tr("Open blood requests people have posted. Filter by blood group and district.", "মানুষের পোস্ট করা খোলা রক্তের অনুরোধ। রক্তের গ্রুপ ও জেলা দিয়ে ছাঁকুন।"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        BloodGroupChips(
                            options = BloodGroup.entries.map { it.label },
                            selected = state.bloodGroup?.label,
                            onSelect = { label -> vm.load(bloodGroup = BloodGroup.entries.firstOrNull { it.label == label }) },
                            onClear = { vm.load(bloodGroup = null) },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                PickerField(
                                    label = districtName ?: tr("All districts", "সব জেলা"),
                                    options = locState.districts.map { it.name },
                                    onSelect = { name ->
                                        districtName = name
                                        vm.load(districtId = locState.districts.firstOrNull { it.name == name }?.id)
                                    },
                                )
                            }
                            if (state.districtId != null) {
                                TextButton(onClick = { districtName = null; vm.load(districtId = null) }) { Text(tr("Clear", "মুছুন")) }
                            }
                        }
                    }
                }
                when {
                    state.isLoading -> items(3) { Card(Modifier.fillMaxWidth()) { SkeletonCard() } }
                    state.error != null && state.requests.isEmpty() -> item {
                        EmptyState(
                            icon = Icons.Filled.VolunteerActivism,
                            title = tr("Couldn't load requests", "অনুরোধ লোড করা যায়নি"),
                            message = state.error.orEmpty(),
                            actionLabel = tr("Retry", "আবার চেষ্টা করুন"),
                            onAction = { vm.load() },
                        )
                    }
                    state.requests.isEmpty() -> item {
                        EmptyState(
                            icon = Icons.Filled.VolunteerActivism,
                            title = tr("No open requests here", "এখানে কোনো খোলা অনুরোধ নেই"),
                            message = tr("Try another blood group or all districts. We'll also alert you when a request matches you.", "অন্য রক্তের গ্রুপ বা সব জেলা দিয়ে দেখুন। আপনার সাথে মিলে এমন অনুরোধ এলে আমরা জানাব।"),
                        )
                    }
                    else -> items(state.requests, key = { it.id }) { req ->
                        OpenRequestCard(
                            req = req,
                            canVolunteer = canVolunteer,
                            volunteering = state.volunteeringId == req.id,
                            volunteered = req.id in state.volunteeredIds,
                            onVolunteer = { confirmTarget = req },
                            onShare = {
                                ShareRequest.share(
                                    context, req.bloodGroup.label, req.unitsRequired - req.unitsFulfilled, req.hospitalName,
                                    listOfNotNull(req.area?.takeIf { it.isNotBlank() }, req.upazilaName, req.districtName).joinToString(", "),
                                    req.requiredBy.take(10), req.urgency.name, contactPhone = null, bangla = bangla,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenRequestCard(
    req: PublicBloodRequestDto,
    canVolunteer: Boolean,
    volunteering: Boolean,
    volunteered: Boolean,
    onVolunteer: () -> Unit,
    onShare: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(BloodRed.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Text(req.bloodGroup.label, color = BloodRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
                Column(Modifier.weight(1f)) {
                    val left = (req.unitsRequired - req.unitsFulfilled).coerceAtLeast(0)
                    Text(tr("Needs $left bag(s)", "$left ব্যাগ প্রয়োজন"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    UrgencyLabel(req.urgency)
                }
                IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = tr("Share", "শেয়ার")) }
            }
            InfoLine(Icons.Filled.LocalHospital, req.hospitalName)
            val place = listOfNotNull(req.area?.takeIf { it.isNotBlank() }, req.upazilaName, req.districtName).joinToString(", ")
            if (place.isNotBlank()) InfoLine(Icons.Filled.LocationOn, place)
            InfoLine(Icons.Filled.Event, tr("Needed by ${req.requiredBy.take(10)}", "প্রয়োজন ${req.requiredBy.take(10)} তারিখের মধ্যে"))
            if (canVolunteer) {
                if (volunteered) {
                    Text("✓ " + tr("You offered to donate", "আপনি রক্ত দিতে রাজি হয়েছেন"), color = Color(0xFF2E7D32), fontWeight = FontWeight.SemiBold)
                } else {
                    PrimaryButton(text = tr("I can donate", "আমি দিতে পারব"), onClick = onVolunteer, loading = volunteering)
                }
            } else {
                OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Share to find donors", "দাতা খুঁজতে শেয়ার করুন"))
                }
            }
        }
    }
}

@Composable
private fun InfoLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun UrgencyLabel(urgency: Urgency) {
    val (color, label) = when (urgency) {
        Urgency.Critical -> Color(0xFFC62828) to tr("Critical", "সংকটাপন্ন")
        Urgency.Urgent -> Color(0xFFEF6C00) to tr("Urgent", "জরুরি")
        else -> Color(0xFF616161) to tr("Normal", "স্বাভাবিক")
    }
    Text(label, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
}
