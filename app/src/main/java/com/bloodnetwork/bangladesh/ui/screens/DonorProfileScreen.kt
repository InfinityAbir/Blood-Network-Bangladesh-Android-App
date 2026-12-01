package com.bloodnetwork.bangladesh.ui.screens

import androidx.compose.foundation.layout.Arrangement
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bloodnetwork.bangladesh.data.model.AvailabilityStatus
import com.bloodnetwork.bangladesh.data.model.BloodGroup
import com.bloodnetwork.bangladesh.data.prefs.DonorProfileStore
import com.bloodnetwork.bangladesh.ui.LocalVmFactory
import com.bloodnetwork.bangladesh.ui.components.BloodGroupChips
import com.bloodnetwork.bangladesh.ui.components.DatePickerField
import com.bloodnetwork.bangladesh.ui.components.ErrorText
import com.bloodnetwork.bangladesh.ui.components.LabeledTextField
import com.bloodnetwork.bangladesh.ui.components.PickerField
import com.bloodnetwork.bangladesh.ui.components.PrimaryButton
import com.bloodnetwork.bangladesh.ui.components.RowChips
import com.bloodnetwork.bangladesh.ui.components.DonorProfileSkeleton
import com.bloodnetwork.bangladesh.ui.i18n.tr
import com.bloodnetwork.bangladesh.ui.theme.BloodRed
import com.bloodnetwork.bangladesh.ui.viewmodel.DonorViewModel
import com.bloodnetwork.bangladesh.ui.viewmodel.LocationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonorProfileScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val factory = LocalVmFactory.current
    val vm: DonorViewModel = viewModel(factory = factory)
    val locVm: LocationViewModel = viewModel(factory = factory)

    val state by vm.uiState.collectAsStateWithLifecycle()
    val locState by locVm.uiState.collectAsStateWithLifecycle()
    val draftData by vm.draftData.collectAsStateWithLifecycle()

    var bloodGroup by remember { mutableStateOf<String?>(null) }
    var gender by remember { mutableStateOf<String?>(null) }
    var dateOfBirth by remember { mutableStateOf("") }
    var divisionId by remember { mutableStateOf<String?>(null) }
    var divisionName by remember { mutableStateOf<String?>(null) }
    var districtId by remember { mutableStateOf<String?>(null) }
    var districtName by remember { mutableStateOf<String?>(null) }
    var upazilaId by remember { mutableStateOf<String?>(null) }
    var upazilaName by remember { mutableStateOf<String?>(null) }
    var area by remember { mutableStateOf("") }
    var customAddress by remember { mutableStateOf("") }
    var lastDonationDate by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectBloodGroupErr = tr("Select a blood group", "রক্তের গ্রুপ নির্বাচন করুন")
    val genderLabels = mapOf(
        "Male" to tr("Male", "পুরুষ"),
        "Female" to tr("Female", "নারী"),
        "Other" to tr("Other", "অন্যান্য"),
    )
    val selectDistrictErr = tr("Select a district", "জেলা নির্বাচন করুন")
    val selectUpazilaErr = tr("Select an upazila", "উপজেলা নির্বাচন করুন")

    var initialized by remember { mutableStateOf(false) }
    var origBloodGroup by remember { mutableStateOf<String?>(null) }
    var origGender by remember { mutableStateOf<String?>(null) }
    var origDateOfBirth by remember { mutableStateOf("") }
    var origDistrictId by remember { mutableStateOf<String?>(null) }
    var origUpazilaId by remember { mutableStateOf<String?>(null) }
    var origArea by remember { mutableStateOf("") }
    var origLastDonationDate by remember { mutableStateOf("") }
    // Approximate location (optional) so requests can be matched by real distance, not just district.
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var origLatitude by remember { mutableStateOf<Double?>(null) }
    var locating by remember { mutableStateOf(false) }
    val locationContext = androidx.compose.ui.platform.LocalContext.current
    val locationScope = androidx.compose.runtime.rememberCoroutineScope()
    val locationFailedMsg = tr("Couldn't get your location. Turn on Location in settings and try again.", "অবস্থান পাওয়া যায়নি। সেটিংসে লোকেশন চালু করে আবার চেষ্টা করুন।")
    fun fetchLocation() {
        locating = true
        locationScope.launch {
            val loc = com.bloodnetwork.bangladesh.ui.util.ApproxLocation.current(locationContext)
            locating = false
            if (loc != null) {
                latitude = loc.latitude
                longitude = loc.longitude
            } else {
                snackbarHostState.showSnackbar(locationFailedMsg)
            }
        }
    }
    val locationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) fetchLocation() }
    val historyVm: com.bloodnetwork.bangladesh.ui.viewmodel.DonationHistoryViewModel = viewModel(factory = factory)
    val history by historyVm.state.collectAsStateWithLifecycle()

    fun saveDraft() {
        vm.saveDraftData(DonorProfileStore.DonorProfileData(
            bloodGroup = bloodGroup ?: "",
            gender = gender ?: "",
            dateOfBirth = dateOfBirth,
            divisionId = divisionId ?: "",
            divisionName = divisionName ?: "",
            districtId = districtId ?: "",
            districtName = districtName ?: "",
            upazilaId = upazilaId ?: "",
            upazilaName = upazilaName ?: "",
            area = area,
            customAddress = customAddress,
            lastDonationDate = lastDonationDate,
        ))
    }

    LaunchedEffect(Unit) {
        locVm.loadDivisions()
        locVm.loadAllDistricts()
        vm.loadProfile()
    }

    LaunchedEffect(state.profile) {
        val p = state.profile
        if (p != null) {
            if (!initialized) {
                initialized = true
                bloodGroup = p.bloodGroup.label
                gender = p.gender
                dateOfBirth = p.dateOfBirth?.take(10) ?: ""
                districtId = p.districtId.takeIf { it.isNotBlank() }
                districtName = p.districtName
                upazilaId = p.upazilaId.takeIf { it.isNotBlank() }
                upazilaName = p.upazilaName
                area = p.area ?: ""
                customAddress = p.customAddress ?: ""
                lastDonationDate = p.lastDonationDate?.take(10) ?: ""
                latitude = p.latitude
                longitude = p.longitude
                origLatitude = p.latitude
                districtId?.let { locVm.loadUpazilas(it) }
                origBloodGroup = bloodGroup
                origGender = gender
                origDateOfBirth = dateOfBirth
                origDistrictId = districtId
                origUpazilaId = upazilaId
                origArea = area
                origLastDonationDate = lastDonationDate
            }
        } else if (!initialized && draftData.bloodGroup.isNotEmpty()) {
            initialized = true
            bloodGroup = draftData.bloodGroup.ifBlank { null }
            gender = draftData.gender.ifBlank { null }
            dateOfBirth = draftData.dateOfBirth
            divisionId = draftData.divisionId.ifBlank { null }
            divisionName = draftData.divisionName.ifBlank { null }
            districtId = draftData.districtId.ifBlank { null }
            districtName = draftData.districtName.ifBlank { null }
            upazilaId = draftData.upazilaId.ifBlank { null }
            upazilaName = draftData.upazilaName.ifBlank { null }
            area = draftData.area
            customAddress = draftData.customAddress
            lastDonationDate = draftData.lastDonationDate
            districtId?.let { locVm.loadUpazilas(it) }
            origBloodGroup = bloodGroup
            origGender = gender
            origDateOfBirth = dateOfBirth
            origDistrictId = districtId
            origUpazilaId = upazilaId
            origArea = area
            origLastDonationDate = lastDonationDate
        }
    }

    LaunchedEffect(locState.districts, locState.divisions, state.profile) {
        if (initialized && districtId != null && divisionId == null && locState.districts.isNotEmpty() && locState.divisions.isNotEmpty()) {
            val dist = locState.districts.firstOrNull { it.id == districtId }
            if (dist != null) {
                divisionId = dist.divisionId
                divisionName = locState.divisions.firstOrNull { it.id == dist.divisionId }?.name
            }
        }
    }

    val availabilityAvailable = state.profile?.availabilityStatus == AvailabilityStatus.Available

    val hasChanges = state.profile != null && (
        bloodGroup != origBloodGroup ||
        gender != origGender ||
        dateOfBirth != origDateOfBirth ||
        districtId != origDistrictId ||
        upazilaId != origUpazilaId ||
        area != origArea ||
        lastDonationDate != origLastDonationDate ||
        latitude != origLatitude
    )

    LaunchedEffect(hasChanges) {
        if (hasChanges && state.saved) {
            vm.clearSaved()
        }
    }

    val scrollState = rememberScrollState()

    LaunchedEffect(state.saved) {
        if (state.saved) {
            origBloodGroup = bloodGroup
            origGender = gender
            origDateOfBirth = dateOfBirth
            origDistrictId = districtId
            origUpazilaId = upazilaId
            origArea = area
            origLastDonationDate = lastDonationDate
            origLatitude = latitude
            // Saving can reveal the "Available to donate" card for the first time (it only
            // shows once a profile exists), pushing the button/confirmation further down while
            // scroll offset stays put — follow it so the user isn't left looking at content
            // above where they were.
            scrollState.animateScrollTo(Int.MAX_VALUE)
        }
    }

    // "No profile yet" is an expected state, not a failure — only surface real
    // network/API errors as a transient snackbar.
    val networkError = state.error?.takeUnless {
        it.contains("not found", ignoreCase = true) || it.contains("No donor profile", ignoreCase = true)
    }

    LaunchedEffect(networkError) {
        networkError?.let { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Donor Profile", "দাতার প্রোফাইল")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "পেছনে"))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state.isLoading && !initialized) {
            DonorProfileSkeleton()
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Availability is what donors change most often, so it sits at the top in its own card
            // instead of below a dozen profile fields.
            if (state.profile != null) {
                androidx.compose.material3.Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = if (availabilityAvailable) com.bloodnetwork.bangladesh.ui.theme.AvailableGreen.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                    if (state.profile != null) {
                        val isRecentlyDonated = state.profile?.availabilityStatus == AvailabilityStatus.RecentlyDonated
                        val statusLabel = when (state.profile?.availabilityStatus) {
                            AvailabilityStatus.Available -> tr("Available", "উপলব্ধ")
                            AvailabilityStatus.RecentlyDonated -> tr("Recently donated", "সম্প্রতি দান করেছেন")
                            AvailabilityStatus.Unavailable -> tr("Unavailable", "অনুপলব্ধ")
                            else -> tr("Unknown", "অজানা")
                        }
                        val eligibleAgainOn = remember(state.profile?.lastDonationDate) {
                            state.profile?.lastDonationDate?.take(10)?.let { dateStr ->
                                runCatching { java.time.LocalDate.parse(dateStr).plusDays(90) }.getOrNull()
                            }
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(tr("Available to donate", "রক্তদানের জন্য উপলব্ধ"), style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        tr("Current: $statusLabel", "বর্তমান অবস্থা: $statusLabel"),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Switch(
                                    checked = availabilityAvailable,
                                    enabled = !isRecentlyDonated,
                                    onCheckedChange = { checked ->
                                        vm.updateAvailability(if (checked) AvailabilityStatus.Available else AvailabilityStatus.Unavailable)
                                    },
                                )
                            }
                            if (isRecentlyDonated) {
                                Text(
                                    text = tr(
                                        "Donors need a 90-day gap between donations." + (eligibleAgainOn?.let { " Available again on $it." } ?: ""),
                                        "রক্তদানের মধ্যে অন্তত ৯০ দিনের ব্যবধান থাকা প্রয়োজন।" + (eligibleAgainOn?.let { " আবার উপলব্ধ হবেন $it তারিখে।" } ?: ""),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                    }
                }
            }

            if (state.profile != null) {
                LaunchedEffect(state.profile?.id) { historyVm.load() }
                androidx.compose.material3.Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val count = maxOf(state.profile?.totalDonationCount ?: 0, history.donations.size)
                        Text(tr("Your donations", "আপনার রক্তদান"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (count == 0) tr("No donations recorded yet. When a request you accepted is marked fulfilled, it's added here.", "এখনো কোনো রক্তদান রেকর্ড হয়নি। আপনার গ্রহণ করা অনুরোধ পূরণ হলে এখানে যোগ হবে।")
                            else tr("$count donation(s) — thank you! 🩸", "$count বার রক্তদান — ধন্যবাদ! 🩸"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        history.donations.take(5).forEach { d ->
                            Text(
                                "• ${d.donationDate.take(10)}" + (d.donationLocation?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            Text(tr("Blood Group *", "রক্তের গ্রুপ *"), style = MaterialTheme.typography.titleMedium)
            BloodGroupChips(
                options = BloodGroup.entries.map { it.label },
                selected = bloodGroup,
                onSelect = { bloodGroup = it; saveDraft() },
            )

            Text(tr("Gender", "লিঙ্গ"), style = MaterialTheme.typography.titleMedium)
            RowChips(
                options = listOf("Male", "Female", "Other"),
                selected = gender ?: "",
                labelOf = { genderLabels[it] ?: it },
                onSelect = { gender = it; saveDraft() },
            )

            DatePickerField(dateOfBirth, { dateOfBirth = it; saveDraft() }, tr("Date of Birth", "জন্ম তারিখ"), defaultYearsAgo = 25)

            Text(tr("Division", "বিভাগ"), style = MaterialTheme.typography.titleMedium)
            PickerField(
                label = divisionName ?: tr("Select Division", "বিভাগ নির্বাচন করুন"),
                options = locState.divisions.map { it.name },
                onSelect = { name ->
                    val d = locState.divisions.firstOrNull { it.name == name }
                    divisionName = name
                    divisionId = d?.id
                    districtId = null
                    districtName = null
                    upazilaId = null
                    upazilaName = null
                    if (d != null) locVm.loadDistricts(d.id)
                    saveDraft()
                },
            )
            Text(tr("District *", "জেলা *"), style = MaterialTheme.typography.titleMedium)
            PickerField(
                label = districtName ?: tr("Select District", "জেলা নির্বাচন করুন"),
                options = locState.districts.map { it.name },
                onSelect = { name ->
                    val d = locState.districts.firstOrNull { it.name == name }
                    districtName = name
                    districtId = d?.id
                    upazilaId = null
                    upazilaName = null
                    if (d != null) locVm.loadUpazilas(d.id)
                    saveDraft()
                },
            )
            Text(tr("Upazila / Area *", "উপজেলা / এলাকা *"), style = MaterialTheme.typography.titleMedium)
            PickerField(
                label = upazilaName ?: tr("Select Upazila", "উপজেলা নির্বাচন করুন"),
                options = locState.upazilas.map { it.name },
                emptyHint = if (districtId == null) tr("Select a district first", "আগে জেলা নির্বাচন করুন") else null,
                onSelect = { name ->
                    val u = locState.upazilas.firstOrNull { it.name == name }
                    upazilaName = name
                    upazilaId = u?.id
                    saveDraft()
                },
            )
            LabeledTextField(area, { area = it; saveDraft() }, tr("Area (optional)", "এলাকা (ঐচ্ছিক)"))
            LabeledTextField(
                customAddress,
                { customAddress = it; saveDraft() },
                tr("Custom Address (if not in dropdown)", "নিজের ঠিকানা লিখুন (তালিকায় না থাকলে)"),
                singleLine = false,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tr("Location (optional)", "অবস্থান (ঐচ্ছিক)"), style = MaterialTheme.typography.titleMedium)
                Text(
                    tr(
                        "Adds your approximate location so people nearby see how far you are. Only the distance is shown, never your exact place.",
                        "আপনার আনুমানিক অবস্থান যোগ করে, যাতে কাছের মানুষ দূরত্ব দেখতে পান। শুধু দূরত্ব দেখানো হয়, সঠিক জায়গা কখনো নয়।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (latitude != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("✓ " + tr("Location added", "অবস্থান যোগ হয়েছে"), color = com.bloodnetwork.bangladesh.ui.theme.AvailableGreen, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        androidx.compose.material3.TextButton(onClick = { latitude = null; longitude = null }) { Text(tr("Remove", "সরান")) }
                    }
                } else {
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            if (com.bloodnetwork.bangladesh.ui.util.ApproxLocation.hasPermission(locationContext)) fetchLocation()
                            else locationPermission.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                        },
                        enabled = !locating,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (locating) tr("Finding your location…", "অবস্থান খোঁজা হচ্ছে…") else "📍 " + tr("Use my current location", "আমার বর্তমান অবস্থান ব্যবহার করুন"))
                    }
                }
            }
            DatePickerField(lastDonationDate, { lastDonationDate = it; saveDraft() }, tr("Last Donation Date", "সর্বশেষ রক্তদানের তারিখ"))

            formError?.let { ErrorText(it) }
            if (state.saved) {
                Text("✓ " + tr("Profile saved", "প্রোফাইল সংরক্ষিত হয়েছে"), color = com.bloodnetwork.bangladesh.ui.theme.AvailableGreen, style = MaterialTheme.typography.labelLarge)
            }

            PrimaryButton(
                text = tr("Save Donor Profile", "দাতার প্রোফাইল সংরক্ষণ করুন"),
                loading = state.isLoading,
                enabled = state.profile == null || hasChanges,
                onClick = {
                    val group = bloodGroup?.let { label -> BloodGroup.entries.firstOrNull { it.label == label } }
                    formError = when {
                        group == null -> selectBloodGroupErr
                        districtId == null -> selectDistrictErr
                        upazilaId == null -> selectUpazilaErr
                        else -> null
                    }
                    if (formError == null) {
                        vm.saveOrUpdate(
                            bloodGroup = group!!,
                            gender = gender,
                            dateOfBirth = dateOfBirth.ifBlank { null },
                            districtId = districtId!!,
                            upazilaId = upazilaId!!,
                            area = area,
                            customAddress = customAddress.ifBlank { null },
                            lastDonationDate = lastDonationDate.ifBlank { null },
                            latitude = latitude,
                            longitude = longitude,
                        )
                    }
                },
            )
        }
        }
    }
}
