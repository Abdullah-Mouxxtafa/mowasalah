package com.mowasalah.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowasalah.app.data.arabicMessage
import com.mowasalah.app.di.AppContainer
import com.mowasalah.app.domain.AppUser
import com.mowasalah.app.domain.ApprovalStatus
import com.mowasalah.app.domain.UserRole
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Gate {
    data object Loading : Gate
    data object SignedOut : Gate
    data class MissingProfile(val uid: String) : Gate
    data class Passenger(val user: AppUser) : Gate
    data class Driver(val user: AppUser) : Gate
    data class DriverPending(val user: AppUser) : Gate
    data class DriverRejected(val user: AppUser) : Gate
}

private sealed interface Loaded {
    data object Waiting : Loaded
    data object Out : Loaded
    data class In(val uid: String, val user: AppUser?) : Loaded
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModel(container: AppContainer) : ViewModel() {
    private val auth = container.authRepository
    private val profiles = container.profileRepository
    private val preferences = container.preferences
    private val splashDone = MutableStateFlow(false)
    private val _busy = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)
    val busy: StateFlow<Boolean> = _busy
    val message: StateFlow<String?> = _message
    val unlocked = MutableStateFlow(false)
    val biometricEnabled = preferences.biometricLock.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val loaded = auth.currentUserIds().flatMapLatest { uid ->
        if (uid == null) {
            flowOf(Loaded.Out)
        } else {
            profiles.observeUser(uid)
                .map<AppUser?, Loaded> { Loaded.In(uid, it) }
                .onStart { emit(Loaded.Waiting) }
        }
    }

    val gate: StateFlow<Gate> = combine(splashDone, loaded) { ready, state ->
        if (!ready || state is Loaded.Waiting) {
            Gate.Loading
        } else {
            when (state) {
                Loaded.Out -> Gate.SignedOut
                Loaded.Waiting -> Gate.Loading
                is Loaded.In -> when (val user = state.user) {
                    null -> Gate.MissingProfile(state.uid)
                    else -> when (user.role) {
                        UserRole.PASSENGER -> Gate.Passenger(user)
                        UserRole.DRIVER -> when (user.approvalStatus) {
                            ApprovalStatus.APPROVED -> Gate.Driver(user)
                            ApprovalStatus.REJECTED -> Gate.DriverRejected(user)
                            else -> Gate.DriverPending(user)
                        }
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Gate.Loading)

    init {
        viewModelScope.launch {
            delay(1600)
            splashDone.value = true
        }
        viewModelScope.launch {
            gate.collect { if (it is Gate.SignedOut) unlocked.value = false }
        }
    }

    fun signIn(email: String, password: String) = launchAuth { auth.signIn(email, password) }

    fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        vehicleCode: String?,
        plate: String?,
        routeLabel: String?,
    ) = launchAuth {
        auth.signUp(name, email, phone, password, role, vehicleCode, plate, routeLabel)
    }

    fun sendReset(email: String, onSent: () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            _message.value = null
            try {
                auth.sendPasswordReset(email)
                onSent()
            } catch (error: Exception) {
                _message.value = error.arabicMessage()
            } finally {
                _busy.value = false
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            unlocked.value = false
            auth.signOut()
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun unlock() {
        unlocked.value = true
    }

    fun setBiometric(enabled: Boolean) {
        viewModelScope.launch { preferences.setBiometricLock(enabled) }
    }

    private fun launchAuth(block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            _message.value = null
            try {
                block()
            } catch (error: Exception) {
                _message.value = error.arabicMessage()
            } finally {
                _busy.value = false
            }
        }
    }
}
