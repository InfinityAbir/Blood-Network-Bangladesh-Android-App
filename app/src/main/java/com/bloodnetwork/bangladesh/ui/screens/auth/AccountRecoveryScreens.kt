package com.bloodnetwork.bangladesh.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bloodnetwork.bangladesh.data.model.UserRole
import com.bloodnetwork.bangladesh.ui.LocalVmFactory
import com.bloodnetwork.bangladesh.ui.components.ErrorText
import com.bloodnetwork.bangladesh.ui.components.LabeledTextField
import com.bloodnetwork.bangladesh.ui.components.PrimaryButton
import com.bloodnetwork.bangladesh.ui.i18n.tr
import com.bloodnetwork.bangladesh.ui.theme.AvailableGreen
import com.bloodnetwork.bangladesh.ui.viewmodel.AuthViewModel
import com.bloodnetwork.bangladesh.ui.viewmodel.PasswordResetViewModel
import kotlinx.coroutines.delay

private val PASSWORD_RULE = Regex("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$")
private val BD_PHONE = Regex("^01[3-9]\\d{8}$")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthScaffold(title: String, onBack: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "পেছনে")) }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) { content() }
    }
}

/** Countdown so "Resend code" can't be hammered (the server also limits it to once a minute). */
@Composable
private fun rememberResendCountdown(trigger: Any?): Int {
    var seconds by remember { mutableIntStateOf(60) }
    LaunchedEffect(trigger) {
        seconds = 60
        while (seconds > 0) {
            delay(1000)
            seconds -= 1
        }
    }
    return seconds
}

// ------------------------------------------------------------------ verify email

@Composable
fun VerifyEmailScreen(vm: AuthViewModel, onBack: () -> Unit, onVerified: () -> Unit) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val pending = state.pendingVerification
    var code by remember { mutableStateOf("") }
    var resendTrigger by remember { mutableIntStateOf(0) }
    val countdown = rememberResendCountdown(resendTrigger)

    LaunchedEffect(state.isLoggedIn) { if (state.isLoggedIn) onVerified() }
    LaunchedEffect(state.info) { if (state.info == "sent") resendTrigger++ }

    AuthScaffold(tr("Confirm your email", "ইমেইল নিশ্চিত করুন"), onBack = { vm.cancelVerification(); onBack() }) {
        Icon(Icons.Filled.MarkEmailRead, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
        Text(
            tr("Check your inbox", "আপনার ইনবক্স দেখুন"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        Text(
            tr(
                "We sent a 6-digit code to ${pending?.maskedEmail.orEmpty()}. Enter it below to finish. It can take a minute to arrive; check the Spam folder too.",
                "${pending?.maskedEmail.orEmpty()} ঠিকানায় ৬ সংখ্যার একটি কোড পাঠানো হয়েছে। নিচে লিখে শেষ করুন। আসতে এক মিনিট লাগতে পারে; স্প্যাম ফোল্ডারও দেখুন।",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        LabeledTextField(
            value = code,
            onValueChange = { code = it.filter(Char::isDigit).take(6) },
            label = tr("6-digit code", "৬ সংখ্যার কোড"),
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done,
            onImeAction = { if (code.length == 6) vm.verifyEmail(code) },
        )
        ErrorText(state.error)
        if (state.info == "sent") {
            Text(tr("A new code is on its way.", "নতুন কোড পাঠানো হয়েছে।"), color = AvailableGreen, style = MaterialTheme.typography.labelLarge)
        }
        PrimaryButton(
            text = tr("Confirm", "নিশ্চিত করুন"),
            loading = state.isLoading,
            enabled = code.length == 6,
            onClick = { vm.verifyEmail(code) },
        )
        TextButton(
            onClick = { vm.resendVerificationCode() },
            enabled = countdown == 0 && !state.isLoading,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(if (countdown > 0) tr("Resend code in ${countdown}s", "${countdown} সেকেন্ড পর আবার পাঠান") else tr("Resend code", "আবার কোড পাঠান"))
        }
    }
}

// ------------------------------------------------------------------ forgot / reset password

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, onDone: () -> Unit, initialIdentifier: String = "") {
    val vm: PasswordResetViewModel = viewModel(factory = LocalVmFactory.current)
    val state by vm.state.collectAsStateWithLifecycle()
    var identifier by remember { mutableStateOf(initialIdentifier) }
    var code by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var resendTrigger by remember { mutableIntStateOf(0) }
    val countdown = rememberResendCountdown(resendTrigger)
    LaunchedEffect(state.info) { if (state.info == "sent") resendTrigger++ }

    val enterIdMsg = tr("Enter your phone number or email", "ফোন নম্বর বা ইমেইল লিখুন")
    val pwRuleMsg = tr("At least 8 characters with upper & lower case letters and a number", "কমপক্ষে ৮ অক্ষর, বড় ও ছোট হাতের অক্ষর এবং একটি সংখ্যা")
    val mismatchMsg = tr("Passwords do not match", "পাসওয়ার্ড দুটি মিলছে না")
    val codeMsg = tr("Enter the 6-digit code from the email", "ইমেইলের ৬ সংখ্যার কোড লিখুন")

    AuthScaffold(tr("Reset password", "পাসওয়ার্ড রিসেট"), onBack = { if (state.step == 2) vm.back() else onBack() }) {
        when (state.step) {
            1 -> {
                Text(
                    tr(
                        "Enter your account's phone number or email so we can find it. The code goes to the email address on your account, not by SMS.",
                        "অ্যাকাউন্ট খুঁজে পেতে আপনার অ্যাকাউন্টের ফোন নম্বর বা ইমেইল লিখুন। কোডটি SMS-এ নয়, আপনার অ্যাকাউন্টের ইমেইলে পাঠানো হবে।",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LabeledTextField(
                    value = identifier,
                    onValueChange = { identifier = it.trim(); localError = null },
                    label = tr("Account phone number or email", "অ্যাকাউন্টের ফোন নম্বর বা ইমেইল"),
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                )
                ErrorText(localError ?: state.error)
                PrimaryButton(
                    text = tr("Email me a code", "ইমেইলে কোড পাঠান"),
                    loading = state.isLoading,
                    onClick = { if (identifier.isBlank()) localError = enterIdMsg else vm.sendCode(identifier) },
                )
            }
            2 -> {
                Text(
                    tr("We sent a code to ${state.maskedEmail}.", "${state.maskedEmail} ঠিকানায় কোড পাঠানো হয়েছে।"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LabeledTextField(
                    value = code,
                    onValueChange = { code = it.filter(Char::isDigit).take(6); localError = null },
                    label = tr("6-digit code", "৬ সংখ্যার কোড"),
                    keyboardType = KeyboardType.NumberPassword,
                )
                LabeledTextField(
                    value = newPassword, onValueChange = { newPassword = it; localError = null },
                    label = tr("New password", "নতুন পাসওয়ার্ড"), isPassword = true,
                    supportingText = pwRuleMsg,
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                )
                LabeledTextField(
                    value = confirm, onValueChange = { confirm = it; localError = null },
                    label = tr("Confirm new password", "নতুন পাসওয়ার্ড নিশ্চিত করুন"), isPassword = true,
                    imeAction = ImeAction.Done,
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                )
                ErrorText(localError ?: state.error)
                PrimaryButton(
                    text = tr("Set new password", "নতুন পাসওয়ার্ড দিন"),
                    loading = state.isLoading,
                    onClick = {
                        localError = when {
                            code.length != 6 -> codeMsg
                            !PASSWORD_RULE.matches(newPassword) -> pwRuleMsg
                            newPassword != confirm -> mismatchMsg
                            else -> null
                        }
                        if (localError == null) vm.reset(code, newPassword)
                    },
                )
                TextButton(onClick = { vm.resend() }, enabled = countdown == 0 && !state.isLoading, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(if (countdown > 0) tr("Resend code in ${countdown}s", "${countdown} সেকেন্ড পর আবার পাঠান") else tr("Resend code", "আবার কোড পাঠান"))
                }
            }
            else -> {
                Text(
                    "✓ " + tr("Password updated", "পাসওয়ার্ড হালনাগাদ হয়েছে"),
                    style = MaterialTheme.typography.titleLarge,
                    color = AvailableGreen,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    tr("You can now log in with your new password.", "এখন নতুন পাসওয়ার্ড দিয়ে লগ ইন করতে পারবেন।"),
                    style = MaterialTheme.typography.bodyMedium,
                )
                PrimaryButton(text = tr("Back to login", "লগইনে ফিরে যান"), onClick = onDone)
            }
        }
    }
}

// ------------------------------------------------------------------ finish Google sign-up

@Composable
fun GoogleCompleteScreen(vm: AuthViewModel, onBack: () -> Unit, onSignedIn: () -> Unit) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val pending = state.googlePending
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.Donor) }
    var localError by remember { mutableStateOf<String?>(null) }
    val invalidPhoneMsg = tr("Enter a valid Bangladeshi phone number, e.g. 017XXXXXXXX", "সঠিক বাংলাদেশী ফোন নম্বর লিখুন, যেমন 017XXXXXXXX")

    LaunchedEffect(state.isLoggedIn) { if (state.isLoggedIn) onSignedIn() }

    AuthScaffold(tr("Almost done", "প্রায় শেষ"), onBack = { vm.cancelGoogleSignUp(); onBack() }) {
        Text(
            tr("Welcome${pending?.firstName?.let { ", $it" } ?: ""}!", "স্বাগতম${pending?.firstName?.let { ", $it" } ?: ""}!"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            tr(
                "Add your phone number so donors and requesters can reach you. It's shared only after a donor accepts a request.",
                "ফোন নম্বর যোগ করুন, যাতে দাতা ও অনুরোধকারীরা যোগাযোগ করতে পারেন। কোনো দাতা অনুরোধ গ্রহণ করলেই কেবল নম্বর দেখানো হয়।",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LabeledTextField(
            value = phone,
            onValueChange = { phone = it.filter(Char::isDigit).take(11); localError = null },
            label = tr("Phone Number", "ফোন নম্বর"),
            placeholder = "01XXXXXXXXX",
            keyboardType = KeyboardType.Phone,
            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
        )
        Text(tr("I want to", "আমি চাই"), style = MaterialTheme.typography.titleSmall)
        RoleChoice(selected = role == UserRole.Donor, title = tr("Donate blood", "রক্ত দিতে"),
            subtitle = tr("Get alerts when someone nearby needs your blood group.", "কাছাকাছি কারও আপনার গ্রুপের রক্ত লাগলে অ্যালার্ট পাবেন।"),
            onClick = { role = UserRole.Donor })
        RoleChoice(selected = role == UserRole.Requester, title = tr("Only request blood", "শুধু রক্তের অনুরোধ করতে"),
            subtitle = tr("You can become a donor later.", "পরে দাতা হতে পারবেন।"),
            onClick = { role = UserRole.Requester })
        ErrorText(localError ?: state.error)
        PrimaryButton(
            text = tr("Create account", "অ্যাকাউন্ট তৈরি করুন"),
            loading = state.isLoading,
            onClick = {
                if (!BD_PHONE.matches(phone)) localError = invalidPhoneMsg else vm.completeGoogleSignUp(phone, role)
            },
        )
    }
}

@Composable
private fun RoleChoice(selected: Boolean, title: String, subtitle: String, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    androidx.compose.material3.Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        border = androidx.compose.foundation.BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = if (selected) primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface),
    ) {
        androidx.compose.foundation.layout.Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.RadioButton(selected = selected, onClick = onClick)
            Column(modifier = Modifier.padding(start = 4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ------------------------------------------------------------------ admin: forced first change

@Composable
fun FirstLoginChangeScreen(vm: AuthViewModel, onDone: () -> Unit, onLogout: () -> Unit) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var email by remember(state.user?.email) { mutableStateOf(state.user?.email.orEmpty()) }
    var current by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val pwRuleMsg = tr("At least 8 characters with upper & lower case letters and a number", "কমপক্ষে ৮ অক্ষর, বড় ও ছোট হাতের অক্ষর এবং একটি সংখ্যা")
    val mismatchMsg = tr("Passwords do not match", "পাসওয়ার্ড দুটি মিলছে না")
    val emailMsg = tr("Enter a valid email", "সঠিক ইমেইল লিখুন")
    val currentMsg = tr("Enter your current password", "বর্তমান পাসওয়ার্ড লিখুন")

    AuthScaffold(tr("Secure your account", "অ্যাকাউন্ট সুরক্ষিত করুন"), onBack = onLogout) {
        Text(
            tr(
                "This account still uses the password it was set up with. Choose your own password (and a recovery email) before continuing.",
                "এই অ্যাকাউন্ট এখনো শুরুর পাসওয়ার্ড ব্যবহার করছে। চালিয়ে যাওয়ার আগে নিজের পাসওয়ার্ড (ও রিকভারি ইমেইল) দিন।",
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LabeledTextField(email, { email = it.trim(); localError = null }, tr("Recovery email", "রিকভারি ইমেইল"), keyboardType = KeyboardType.Email,
            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) })
        LabeledTextField(current, { current = it; localError = null }, tr("Current password", "বর্তমান পাসওয়ার্ড"), isPassword = true,
            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })
        LabeledTextField(newPassword, { newPassword = it; localError = null }, tr("New password", "নতুন পাসওয়ার্ড"), isPassword = true,
            supportingText = pwRuleMsg, leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })
        LabeledTextField(confirm, { confirm = it; localError = null }, tr("Confirm new password", "নতুন পাসওয়ার্ড নিশ্চিত করুন"), isPassword = true,
            imeAction = ImeAction.Done, leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) })
        ErrorText(localError ?: state.error)
        PrimaryButton(
            text = tr("Save and continue", "সংরক্ষণ করে চালিয়ে যান"),
            loading = state.isLoading,
            onClick = {
                localError = when {
                    !email.contains('@') -> emailMsg
                    current.isEmpty() -> currentMsg
                    !PASSWORD_RULE.matches(newPassword) -> pwRuleMsg
                    newPassword != confirm -> mismatchMsg
                    else -> null
                }
                if (localError == null) vm.completeFirstLoginChange(email, newPassword, current, onDone)
            },
        )
        TextButton(onClick = onLogout, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(tr("Log out", "লগ আউট")) }
    }
}
