package com.bloodnetwork.bangladesh.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bloodnetwork.bangladesh.data.BloodNetworkRepository
import com.bloodnetwork.bangladesh.data.model.BloodGroup
import com.bloodnetwork.bangladesh.data.model.UserDto
import com.bloodnetwork.bangladesh.data.network.toDisplayMessage
import com.bloodnetwork.bangladesh.data.prefs.RegistrationStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val user: UserDto? = null,
    val isLoggedIn: Boolean = false,
    val meLoadFailed: Boolean = false,
    val isProfileRefreshing: Boolean = false,
    /** Set when the account exists but its email isn't confirmed yet: show the code screen. */
    val pendingVerification: PendingVerification? = null,
    /** Set when Google sign-in needs a phone number to finish creating a new account. */
    val googlePending: GooglePending? = null,
    val info: String? = null,
)

data class PendingVerification(val phoneNumber: String, val maskedEmail: String)

data class GooglePending(val idToken: String, val email: String, val firstName: String)

class AuthViewModel(
    private val repository: BloodNetworkRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _registrationData = MutableStateFlow(RegistrationStore.RegistrationData())
    val registrationData: StateFlow<RegistrationStore.RegistrationData> = _registrationData.asStateFlow()

    final val loggedInState = MutableStateFlow(false)

    /** Set by a screen that sent the user to Login/Register because an action needed an
     * account (e.g. tapping "Request Blood" while signed out) — consumed once, in AppRoot's
     * onLoggedIn, to land back on that screen instead of the default post-login dashboard. */
    var pendingRedirectRoute: String? = null

    /** The specific donor a "Request Blood" tap came from, carried across the Login/Register
     * detour (if any) so RequestBloodScreen can pre-fill instead of opening blank. Consumed
     * once by RequestBloodScreen. */
    data class PendingRequestPrefill(
        val bloodGroup: BloodGroup,
        val districtId: String,
        val districtName: String,
        val upazilaId: String,
        val upazilaName: String,
    )
    var pendingRequestPrefill: PendingRequestPrefill? = null

    init {
        viewModelScope.launch {
            repository.isLoggedIn.collect { isLoggedIn ->
                loggedInState.value = isLoggedIn
                if (isLoggedIn) {
                    repository.notificationSocket.start()
                    if (_uiState.value.user == null) loadMe()
                    registerFcmIfNeeded()
                } else {
                    repository.notificationSocket.stop()
                    unregisterFcmToken()
                    _uiState.value = AuthUiState()
                }
            }
        }
        viewModelScope.launch {
            val saved = repository.registrationData.first()
            if (saved.firstName.isNotEmpty() || saved.phoneNumber.isNotEmpty()) {
                _registrationData.value = saved
            }
        }
    }

    private fun loadMe() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProfileRefreshing = true)
            runCatching { repository.me() }
                .onSuccess { user -> _uiState.value = _uiState.value.copy(user = user, isLoggedIn = true, meLoadFailed = false, isProfileRefreshing = false) }
                .onFailure { _uiState.value = _uiState.value.copy(meLoadFailed = true, isProfileRefreshing = false) }
        }
    }

    private fun registerFcmIfNeeded() {
        viewModelScope.launch { runCatching { repository.registerFcmIfNeeded() } }
    }

    private fun unregisterFcmToken() {
        viewModelScope.launch { runCatching { repository.unregisterFcmToken() } }
    }

    /** Retries fetching the profile after a failed cold-start load (e.g. no network yet). */
    fun retryLoadUser() {
        if (_uiState.value.user != null) return
        loadMe()
    }

    /** Explicit refresh (e.g. pull-to-refresh) — reloads even if a profile is already cached. */
    fun refreshProfile() = loadMe()

    fun saveRegistrationData(data: RegistrationStore.RegistrationData) {
        _registrationData.value = data
        viewModelScope.launch { repository.saveRegistrationData(data) }
    }

    fun login(phone: String, password: String) {
        _uiState.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            runCatching { repository.login(phone.trim(), password) }
                .onSuccess { auth ->
                    _uiState.value = AuthUiState(
                        isLoggedIn = true,
                        user = auth.user,
                    )
                }
                .onFailure { throwable ->
                    val api = throwable as? com.bloodnetwork.bangladesh.data.network.ApiException
                    _uiState.value = if (api?.errorCode == "email_not_verified") {
                        AuthUiState(pendingVerification = PendingVerification(phone.trim(), api.dataString("email").orEmpty()))
                    } else {
                        AuthUiState(error = throwable.toUserMessage())
                    }
                }
        }
    }

    // ---------------------------------------------------------------- email verification

    fun verifyEmail(code: String) {
        val pending = _uiState.value.pendingVerification ?: return
        _uiState.value = _uiState.value.copy(isLoading = true, error = null, info = null)
        viewModelScope.launch {
            runCatching { repository.verifyEmail(pending.phoneNumber, code.trim()) }
                .onSuccess { auth -> _uiState.value = AuthUiState(isLoggedIn = true, user = auth.user) }
                .onFailure { e -> _uiState.value = _uiState.value.copy(isLoading = false, error = e.toUserMessage()) }
        }
    }

    fun resendVerificationCode() {
        val pending = _uiState.value.pendingVerification ?: return
        _uiState.value = _uiState.value.copy(isLoading = true, error = null, info = null)
        viewModelScope.launch {
            runCatching { repository.resendVerification(pending.phoneNumber) }
                .onSuccess { masked ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        pendingVerification = pending.copy(maskedEmail = masked.ifBlank { pending.maskedEmail }),
                        info = "sent",
                    )
                }
                .onFailure { e -> _uiState.value = _uiState.value.copy(isLoading = false, error = e.toUserMessage()) }
        }
    }

    fun cancelVerification() {
        _uiState.value = AuthUiState()
    }

    // ---------------------------------------------------------------- Google

    fun signInWithGoogle(idToken: String) {
        _uiState.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            runCatching { repository.googleSignIn(idToken) }
                .onSuccess { auth -> _uiState.value = AuthUiState(isLoggedIn = true, user = auth.user) }
                .onFailure { e ->
                    val api = e as? com.bloodnetwork.bangladesh.data.network.ApiException
                    _uiState.value = if (api?.errorCode == "phone_required") {
                        AuthUiState(googlePending = GooglePending(idToken, api.dataString("email").orEmpty(), api.dataString("firstName").orEmpty()))
                    } else {
                        AuthUiState(error = e.toUserMessage())
                    }
                }
        }
    }

    fun completeGoogleSignUp(phone: String, role: com.bloodnetwork.bangladesh.data.model.UserRole) {
        val pending = _uiState.value.googlePending ?: return
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            runCatching { repository.googleSignIn(pending.idToken, phone.trim(), role) }
                .onSuccess { auth -> _uiState.value = AuthUiState(isLoggedIn = true, user = auth.user) }
                .onFailure { e -> _uiState.value = _uiState.value.copy(isLoading = false, error = e.toUserMessage()) }
        }
    }

    fun cancelGoogleSignUp() {
        _uiState.value = AuthUiState()
    }

    fun showError(message: String) {
        _uiState.value = _uiState.value.copy(isLoading = false, error = message)
    }

    /** Admin first sign-in: replace the seeded email/password (the website already forces this). */
    fun completeFirstLoginChange(newEmail: String, newPassword: String, currentPassword: String, onDone: () -> Unit) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            runCatching { repository.firstLoginChange(newEmail.trim(), newPassword, currentPassword) }
                .onSuccess { user ->
                    _uiState.value = _uiState.value.copy(isLoading = false, user = user)
                    onDone()
                }
                .onFailure { e -> _uiState.value = _uiState.value.copy(isLoading = false, error = e.toUserMessage()) }
        }
    }

    fun register(firstName: String, lastName: String, phone: String, password: String, email: String, role: com.bloodnetwork.bangladesh.data.model.UserRole = com.bloodnetwork.bangladesh.data.model.UserRole.Requester) {
        _uiState.value = AuthUiState(isLoading = true)
        viewModelScope.launch {
            val request = com.bloodnetwork.bangladesh.data.model.RegisterRequest(
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                phoneNumber = phone.trim(),
                password = password,
                email = email.trim().ifBlank { null },
                role = role,
            )
            runCatching { repository.register(request) }
                .onSuccess { result ->
                    _uiState.value = when (result) {
                        is BloodNetworkRepository.RegisterResult.SignedIn -> AuthUiState(isLoggedIn = true, user = result.auth.user)
                        is BloodNetworkRepository.RegisterResult.NeedsEmailCode ->
                            AuthUiState(pendingVerification = PendingVerification(phone.trim(), result.maskedEmail))
                    }
                }
                .onFailure { throwable ->
                    val msg = throwable.toUserMessage()
                    // If "already exists", account may have been created but response was lost — try login
                    if (msg.contains("already exists", ignoreCase = true)) {
                        runCatching { repository.login(phone.trim(), password) }
                            .onSuccess { auth ->
                                _uiState.value = AuthUiState(isLoggedIn = true, user = auth.user)
                            }
                            .onFailure { e ->
                                val api = e as? com.bloodnetwork.bangladesh.data.network.ApiException
                                _uiState.value = if (api?.errorCode == "email_not_verified") {
                                    AuthUiState(pendingVerification = PendingVerification(phone.trim(), api.dataString("email").orEmpty()))
                                } else {
                                    AuthUiState(error = msg)
                                }
                            }
                    } else {
                        _uiState.value = AuthUiState(error = msg)
                    }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _uiState.value = AuthUiState()
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun updateProfile(
        currentPassword: String,
        newEmail: String?,
        newPhoneNumber: String?,
        newPassword: String?,
        newPhotoUrl: String? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateProfile(
                    com.bloodnetwork.bangladesh.data.model.UpdateProfileRequest(
                        currentPassword = currentPassword,
                        newEmail = newEmail,
                        newPhoneNumber = newPhoneNumber,
                        newPassword = newPassword,
                        newPhotoUrl = newPhotoUrl,
                    )
                )
            }
                .onSuccess { user ->
                    _uiState.value = _uiState.value.copy(user = user)
                    onSuccess()
                }
                .onFailure { e -> onError(e.toDisplayMessage("Update failed")) }
        }
    }

    /** Uploads a (already resized) JPEG as the profile picture, then reloads the user so every avatar updates. */
    fun uploadPhoto(jpeg: ByteArray, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.uploadPhoto(jpeg) }
                .onSuccess { refreshProfile(); onSuccess() }
                .onFailure { e -> onError(e.toDisplayMessage("Couldn't upload the photo. Please try again.")) }
        }
    }

    fun removePhoto(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.removePhoto() }
                .onSuccess { refreshProfile(); onSuccess() }
                .onFailure { e -> onError(e.toDisplayMessage("Couldn't remove the photo. Please try again.")) }
        }
    }

    private fun Throwable.toUserMessage(): String {
        if (this is com.bloodnetwork.bangladesh.data.network.ApiException && code == 401) {
            return "Invalid phone number or password."
        }
        return toDisplayMessage("Something went wrong. Please try again.")
    }
}
