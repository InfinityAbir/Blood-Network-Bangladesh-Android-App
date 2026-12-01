package com.bloodnetwork.bangladesh.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloodnetwork.bangladesh.ui.components.ErrorText
import com.bloodnetwork.bangladesh.ui.components.LabeledTextField
import com.bloodnetwork.bangladesh.ui.components.PrimaryButton
import com.bloodnetwork.bangladesh.ui.i18n.tr
import com.bloodnetwork.bangladesh.ui.navigation.Routes
import com.bloodnetwork.bangladesh.ui.viewmodel.AuthViewModel
import com.bloodnetwork.bangladesh.ui.util.openEmail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onNavigate: (String) -> Unit,
    vm: AuthViewModel,
    onLoggedIn: () -> Unit,
    onBack: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val invalidPhoneMsg = tr("Enter a valid Bangladeshi phone number, e.g. 017XXXXXXXX", "সঠিক বাংলাদেশী ফোন নম্বর লিখুন, যেমন 017XXXXXXXX")
    val enterPasswordMsg = tr("Enter your password", "পাসওয়ার্ড লিখুন")

    val context = androidx.compose.ui.platform.LocalContext.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val cantOpenMsg = tr("No email app found. Contact us at ", "কোনো ইমেইল অ্যাপ পাওয়া যায়নি। যোগাযোগ করুন: ")
    var showForgot by remember { mutableStateOf(false) }

    // Clear a stale error left over from an earlier attempt (e.g. a failed registration).
    LaunchedEffect(Unit) { vm.clearError() }

    val submit: () -> Unit = {
        focusManager.clearFocus()
        val trimmed = phone.trim()
        if (!trimmed.matches(Regex("^01[3-9]\\d{8}$"))) {
            localError = invalidPhoneMsg
        } else if (password.isEmpty()) {
            localError = enterPasswordMsg
        } else {
            vm.login(trimmed, password)
        }
    }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) onLoggedIn()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("Login", "লগ ইন")) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = tr("Welcome back", "স্বাগতম"),
                style = MaterialTheme.typography.titleLarge,
            )
            LabeledTextField(
                value = phone,
                onValueChange = { phone = it.filter { c -> c.isDigit() }.take(11); localError = null; vm.clearError() },
                label = tr("Phone Number", "ফোন নম্বর"),
                placeholder = "01XXXXXXXXX",
                keyboardType = KeyboardType.Phone,
                isError = localError != null,
                leadingIcon = { androidx.compose.material3.Icon(Icons.Filled.Phone, contentDescription = null) },
            )
            LabeledTextField(
                value = password,
                onValueChange = { password = it; localError = null; vm.clearError() },
                label = tr("Password", "পাসওয়ার্ড"),
                isPassword = true,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                onImeAction = submit,
                leadingIcon = { androidx.compose.material3.Icon(Icons.Filled.Lock, contentDescription = null) },
            )
            localError?.let { ErrorText(it) }
            ErrorText(state.error)
            PrimaryButton(
                text = tr("Login", "লগ ইন"),
                loading = state.isLoading,
                onClick = submit,
            )
            TextButton(onClick = { showForgot = true }, modifier = Modifier.align(androidx.compose.ui.Alignment.End)) {
                Text(tr("Forgot password?", "পাসওয়ার্ড ভুলে গেছেন?"))
            }
            TextButton(onClick = { onNavigate(Routes.REGISTER) }, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally)) {
                Text(tr("Don't have an account? Register", "অ্যাকাউন্ট নেই? রেজিস্টার করুন"))
            }
        }
    }

    if (showForgot) {
        val email = com.bloodnetwork.bangladesh.ui.util.AppLinks.supportEmail(context)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showForgot = false },
            title = { Text(tr("Reset your password", "পাসওয়ার্ড রিসেট করুন")) },
            text = {
                Text(
                    tr(
                        "Email our support team with the phone number you registered with and we'll help you reset your password.",
                        "নিবন্ধিত ফোন নম্বরসহ আমাদের সাপোর্টে ইমেইল করুন, আমরা পাসওয়ার্ড রিসেট করতে সাহায্য করব।",
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showForgot = false
                    val sent = context.openEmail(
                        email,
                        subject = "Password reset request",
                        body = "Please help me reset the password for my Blood Network BD account. Phone: ${phone.trim()}",
                    )
                    if (!sent) android.widget.Toast.makeText(context, cantOpenMsg + email, android.widget.Toast.LENGTH_LONG).show()
                }) { Text(tr("Email support", "সাপোর্টে ইমেইল করুন")) }
            },
            dismissButton = {
                TextButton(onClick = { showForgot = false }) { Text(tr("Cancel", "বাতিল")) }
            },
        )
    }
}
