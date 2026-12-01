package com.bloodnetwork.bangladesh.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bloodnetwork.bangladesh.data.BloodNetworkRepository
import com.bloodnetwork.bangladesh.data.model.BloodGroup
import com.bloodnetwork.bangladesh.data.model.DonationRecordDto
import com.bloodnetwork.bangladesh.data.model.PublicBloodRequestDto
import com.bloodnetwork.bangladesh.data.network.toDisplayMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ------------------------------------------------------------------ forgot / reset password

data class PasswordResetState(
    val step: Int = 1, // 1 = ask for phone/email, 2 = enter code + new password, 3 = done
    val identifier: String = "",
    val maskedEmail: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
)

class PasswordResetViewModel(private val repository: BloodNetworkRepository) : ViewModel() {
    private val _state = MutableStateFlow(PasswordResetState())
    val state: StateFlow<PasswordResetState> = _state.asStateFlow()

    fun sendCode(identifier: String) {
        val id = identifier.trim()
        _state.value = _state.value.copy(isLoading = true, error = null, info = null, identifier = id)
        viewModelScope.launch {
            runCatching { repository.forgotPassword(id) }
                .onSuccess { masked -> _state.value = _state.value.copy(isLoading = false, step = 2, maskedEmail = masked, info = "sent") }
                .onFailure { e -> _state.value = _state.value.copy(isLoading = false, error = e.toDisplayMessage("Couldn't send the code")) }
        }
    }

    fun resend() = sendCode(_state.value.identifier)

    fun reset(code: String, newPassword: String) {
        _state.value = _state.value.copy(isLoading = true, error = null, info = null)
        viewModelScope.launch {
            runCatching { repository.resetPassword(_state.value.identifier, code.trim(), newPassword) }
                .onSuccess { _state.value = _state.value.copy(isLoading = false, step = 3) }
                .onFailure { e -> _state.value = _state.value.copy(isLoading = false, error = e.toDisplayMessage("Couldn't reset the password")) }
        }
    }

    fun back() {
        _state.value = _state.value.copy(step = 1, error = null, info = null)
    }
}

// ------------------------------------------------------------------ requests near me

data class NearbyRequestsState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val requests: List<PublicBloodRequestDto> = emptyList(),
    val error: String? = null,
    val volunteeringId: String? = null,
    val volunteeredIds: Set<String> = emptySet(),
    val message: String? = null,
    val bloodGroup: BloodGroup? = null,
    val districtId: String? = null,
)

class NearbyRequestsViewModel(private val repository: BloodNetworkRepository) : ViewModel() {
    private val _state = MutableStateFlow(NearbyRequestsState())
    val state: StateFlow<NearbyRequestsState> = _state.asStateFlow()

    fun load(bloodGroup: BloodGroup? = _state.value.bloodGroup, districtId: String? = _state.value.districtId, refresh: Boolean = false) {
        _state.value = _state.value.copy(isLoading = !refresh, isRefreshing = refresh, error = null, bloodGroup = bloodGroup, districtId = districtId)
        viewModelScope.launch {
            runCatching { repository.openRequests(bloodGroup, districtId, page = 1, pageSize = 50) }
                .onSuccess { page -> _state.value = _state.value.copy(isLoading = false, isRefreshing = false, requests = page.items) }
                .onFailure { e -> _state.value = _state.value.copy(isLoading = false, isRefreshing = false, error = e.toDisplayMessage("Couldn't load requests")) }
        }
    }

    fun volunteer(requestId: String, successMessage: String) {
        _state.value = _state.value.copy(volunteeringId = requestId, message = null)
        viewModelScope.launch {
            runCatching { repository.volunteerForRequest(requestId) }
                .onSuccess {
                    _state.value = _state.value.copy(
                        volunteeringId = null,
                        volunteeredIds = _state.value.volunteeredIds + requestId,
                        message = successMessage,
                    )
                }
                .onFailure { e -> _state.value = _state.value.copy(volunteeringId = null, message = e.toDisplayMessage("Couldn't send your offer")) }
        }
    }

    fun messageShown() {
        _state.value = _state.value.copy(message = null)
    }
}

// ------------------------------------------------------------------ donation history

data class DonationHistoryState(
    val isLoading: Boolean = false,
    val donations: List<DonationRecordDto> = emptyList(),
    val error: String? = null,
)

class DonationHistoryViewModel(private val repository: BloodNetworkRepository) : ViewModel() {
    private val _state = MutableStateFlow(DonationHistoryState())
    val state: StateFlow<DonationHistoryState> = _state.asStateFlow()

    fun load() {
        _state.value = _state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            runCatching { repository.myDonations() }
                .onSuccess { _state.value = DonationHistoryState(donations = it) }
                .onFailure { e -> _state.value = DonationHistoryState(error = e.toDisplayMessage("Couldn't load donations")) }
        }
    }
}
