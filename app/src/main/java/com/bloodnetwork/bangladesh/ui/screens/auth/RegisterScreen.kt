package com.bloodnetwork.bangladesh.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.filled.Email
import androidx.compose.foundation.layout.fillMaxWidth
import com.bloodnetwork.bangladesh.ui.util.AppLinks
import com.bloodnetwork.bangladesh.ui.util.openHttpsUrl
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloodnetwork.bangladesh.data.model.UserRole
import com.bloodnetwork.bangladesh.data.prefs.RegistrationStore
import com.bloodnetwork.bangladesh.ui.components.ErrorText
import com.bloodnetwork.bangladesh.ui.components.LabeledTextField
import com.bloodnetwork.bangladesh.ui.components.PrimaryButton
import com.bloodnetwork.bangladesh.ui.components.RowChips
import com.bloodnetwork.bangladesh.ui.i18n.tr
import com.bloodnetwork.bangladesh.ui.navigation.Routes
import com.bloodnetwork.bangladesh.ui.viewmodel.AuthViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterScreen(
    onNavigate: (String) -> Unit,
    vm: AuthViewModel,
    onRegistered: () -> Unit,
    onBack: () -> Unit,
    onNeedsEmailCode: () -> Unit = {},
    onNeedsGooglePhone: () -> Unit = {},
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val savedData by vm.registrationData.collectAsStateWithLifecycle()

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.Requester) }
    var localError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf(false) }
    var initialized by remember { mutableStateOf(false) }

    val fillNameMsg = tr("Please fill in your name", "আপনার নাম লিখুন")
    val invalidEmailMsg = tr("Enter a valid email address", "সঠিক ইমেইল ঠিকানা লিখুন")
    val invalidPhoneMsg = tr("Enter a valid Bangladeshi phone number", "সঠিক বাংলাদেশী ফোন নম্বর লিখুন")
    val passwordLengthMsg = tr("Password must be at least 8 characters", "পাসওয়ার্ড অন্তত ৮ অক্ষরের হতে হবে")
    val passwordUppercaseMsg = tr("Password must contain an uppercase letter", "পাসওয়ার্ডে অন্তত একটি বড় হাতের অক্ষর থাকতে হবে")
    val passwordLowercaseMsg = tr("Password must contain a lowercase letter", "পাসওয়ার্ডে অন্তত একটি ছোট হাতের অক্ষর থাকতে হবে")
    val passwordDigitMsg = tr("Password must contain a digit", "পাসওয়ার্ডে অন্তত একটি সংখ্যা থাকতে হবে")
    val passwordsMismatchMsg = tr("Passwords do not match", "পাসওয়ার্ড দুটি মিলছে না")

    LaunchedEffect(savedData) {
        if (!initialized) {
            initialized = true
            firstName = savedData.firstName
            lastName = savedData.lastName
            phone = savedData.phoneNumber
        }
    }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) onRegistered()
    }
    LaunchedEffect(state.pendingVerification) { if (state.pendingVerification != null) onNeedsEmailCode() }
    LaunchedEffect(state.googlePending) { if (state.googlePending != null) onNeedsGooglePhone() }

    LaunchedEffect(state.error) {
        val err = state.error
        phoneError = err?.contains("phone", ignoreCase = true) == true
        emailError = err?.contains("email", ignoreCase = true) == true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Create Account", "অ্যাকাউন্ট তৈরি করুন")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "পিছনে"))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = tr("Register to donate or request blood", "রক্তদান বা রক্তের জন্য অনুরোধ করতে রেজিস্টার করুন"),
                style = MaterialTheme.typography.titleLarge,
            )
            LabeledTextField(firstName, { firstName = it; vm.saveRegistrationData(RegistrationStore.RegistrationData(firstName = it, lastName = lastName, phoneNumber = phone)) }, tr("First Name", "প্রথম নাম"),
                capitalization = KeyboardCapitalization.Words,
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) })
            LabeledTextField(lastName, { lastName = it; vm.saveRegistrationData(RegistrationStore.RegistrationData(firstName = firstName, lastName = it, phoneNumber = phone)) }, tr("Last Name", "শেষ নাম"),
                capitalization = KeyboardCapitalization.Words,
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) })
            LabeledTextField(phone, { phone = it.filter { c -> c.isDigit() }.take(11); phoneError = false; localError = null; vm.saveRegistrationData(RegistrationStore.RegistrationData(firstName = firstName, lastName = lastName, phoneNumber = it)) }, tr("Phone Number", "ফোন নম্বর"),
                keyboardType = KeyboardType.Phone, isError = phoneError,
                supportingText = tr("e.g. 017XXXXXXXX", "যেমন 017XXXXXXXX"),
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) })
            LabeledTextField(email, { email = it; emailError = false; localError = null }, tr("Email", "ইমেইল"),
                supportingText = tr("We'll send a code here to confirm it's you", "নিশ্চিত করতে এখানে একটি কোড পাঠানো হবে"),
                keyboardType = KeyboardType.Email, isError = emailError,
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) })
            LabeledTextField(password, { password = it }, tr("Password", "পাসওয়ার্ড"),
                isPassword = true,
                supportingText = tr("At least 8 characters with upper & lower case letters and a number", "কমপক্ষে ৮ অক্ষর, বড় ও ছোট হাতের অক্ষর এবং একটি সংখ্যা"),
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })
            LabeledTextField(confirm, { confirm = it }, tr("Confirm Password", "পাসওয়ার্ড নিশ্চিত করুন"),
                isPassword = true,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                onImeAction = { focusManager.clearFocus() },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })

            Text(tr("I want to", "আমি চাই"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            // Two plain chips ("Requester" / "Donor") didn't say what either choice means.
            RoleOption(
                selected = selectedRole == UserRole.Donor,
                title = tr("Donate blood", "রক্ত দিতে"),
                subtitle = tr("Get alerts when someone nearby needs your blood group. You can also request blood.", "কাছাকাছি কারও আপনার গ্রুপের রক্ত লাগলে অ্যালার্ট পাবেন। রক্তের অনুরোধও করতে পারবেন।"),
                onClick = { selectedRole = UserRole.Donor },
            )
            RoleOption(
                selected = selectedRole == UserRole.Requester,
                title = tr("Only request blood", "শুধু রক্তের অনুরোধ করতে"),
                subtitle = tr("Post requests and find donors. You can become a donor later.", "অনুরোধ পোস্ট করুন ও দাতা খুঁজুন। পরে দাতা হতে পারবেন।"),
                onClick = { selectedRole = UserRole.Requester },
            )
            if (selectedRole == UserRole.Donor) {
                Text(
                    tr(
                        "Next: you'll check your eligibility, then create your donor profile so people can find you.",
                        "এরপর: আপনি যোগ্যতা যাচাই করবেন, তারপর দাতা প্রোফাইল তৈরি করবেন, যাতে মানুষ আপনাকে খুঁজে পায়।",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            localError?.let { ErrorText(it) }
            state.error?.let { ErrorText(it) }

            val context = androidx.compose.ui.platform.LocalContext.current
            TextButton(
                onClick = { context.openHttpsUrl(AppLinks.privacyPolicyUrl(context)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    tr("By registering you agree to our Privacy Policy", "রেজিস্টার করে আপনি আমাদের গোপনীয়তা নীতিতে সম্মত হচ্ছেন"),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }

            PrimaryButton(
                text = tr("Register", "রেজিস্টার করুন"),
                loading = state.isLoading,
                onClick = {
                    localError = when {
                        firstName.isBlank() || lastName.isBlank() -> fillNameMsg
                        !email.trim().matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) -> invalidEmailMsg
                        !phone.matches(Regex("^01[3-9]\\d{8}$")) -> invalidPhoneMsg
                        password.length < 8 -> passwordLengthMsg
                        !password.any { it.isUpperCase() } -> passwordUppercaseMsg
                        !password.any { it.isLowerCase() } -> passwordLowercaseMsg
                        !password.any { it.isDigit() } -> passwordDigitMsg
                        password != confirm -> passwordsMismatchMsg
                        else -> null
                    }
                    if (localError == null) vm.register(firstName, lastName, phone, password, email, selectedRole)
                },
            )
            com.bloodnetwork.bangladesh.ui.components.GoogleSignInSection(
                enabled = !state.isLoading,
                onIdToken = { vm.signInWithGoogle(it) },
                onError = { vm.showError(it) },
            )
            TextButton(onClick = { onNavigate(Routes.LOGIN) }) {
                Text(tr("Already have an account? Login", "ইতিমধ্যে অ্যাকাউন্ট আছে? লগ ইন করুন"))
            }
        }
    }
}

@Composable
private fun RoleOption(selected: Boolean, title: String, subtitle: String, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = if (selected) primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
        ),
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            androidx.compose.material3.RadioButton(selected = selected, onClick = onClick)
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
