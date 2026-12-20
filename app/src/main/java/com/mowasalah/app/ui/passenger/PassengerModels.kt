package com.mowasalah.app.ui.passenger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowasalah.app.data.arabicMessage
import com.mowasalah.app.di.AppContainer
import com.mowasalah.app.domain.AppConfig
import com.mowasalah.app.domain.AppUser
import com.mowasalah.app.domain.ClaimResult
import com.mowasalah.app.domain.PaymentRecord
import com.mowasalah.app.domain.PaymentResult
import com.mowasalah.app.domain.PaymentStatus
import com.mowasalah.app.domain.RideSession
import com.mowasalah.app.domain.SessionStatus
import com.mowasalah.app.ui.lastSevenDays
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

data class HomeUi(
    val user: AppUser? = null,
    val config: AppConfig = AppConfig.fallback(),
    val monthTrips: Int = 0,
    val weekLabels: List<String> = emptyList(),
    val weekValues: List<Float> = emptyList(),
    val openSeats: List<RideSession> = emptyList(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
)

class PassengerHomeViewModel(container: AppContainer) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    private val profiles = container.profileRepository
    private val rides = container.rideRepository
    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val ui: StateFlow<HomeUi> = combine(
        profiles.observeUser(uid),
        container.catalogRepository.observeConfig(),
        rides.observeSessions(uid),
        combine(busy, message) { isBusy, text -> isBusy to text },
    ) { user, config, sessions, flags ->
        val zone = ZoneId.systemDefault()
        val now = java.time.LocalDate.now(zone)
        val paid = sessions.filter { it.status == SessionStatus.PAID || it.status == SessionStatus.EXITED }
        val monthCount = paid.count {
            val date = Instant.ofEpochMilli(it.paidAt ?: it.createdAt).atZone(zone).toLocalDate()
            date.year == now.year && date.month == now.month
        }
        val week = lastSevenDays(paid.map { (it.paidAt ?: it.createdAt) to it.fareAmount })
        HomeUi(
            user = user,
            config = config,
            monthTrips = monthCount,
            weekLabels = week.map { it.first },
            weekValues = week.map { it.second.toFloat() },
            openSeats = sessions.filter {
                it.status == SessionStatus.PENDING_PAYMENT || it.status == SessionStatus.PAID
            },
            loading = user == null,
            busy = flags.first,
            message = flags.second,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUi())

    fun recharge() {
        viewModelScope.launch {
            busy.value = true
            message.value = null
            try {
                profiles.rechargeDemoWallet(uid)
                message.value = "تمت إضافة رصيد تجريبي"
            } catch (error: Exception) {
                message.value = error.arabicMessage()
            } finally {
                busy.value = false
            }
        }
    }

    fun clearMessage() {
        message.value = null
    }
}

class HistoryViewModel(container: AppContainer) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    val sessions = container.rideRepository.observeSessions(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val config = container.catalogRepository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppConfig.fallback())
}

class ProfileViewModel(container: AppContainer) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    private val profiles = container.profileRepository
    val user = profiles.observeUser(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val sessions = container.rideRepository.observeSessions(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val message = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)

    fun save(name: String, phone: String, address: String) {
        viewModelScope.launch {
            busy.value = true
            try {
                profiles.updateProfile(uid, name, phone, address)
                message.value = "تم حفظ البيانات"
            } catch (error: Exception) {
                message.value = error.arabicMessage()
            } finally {
                busy.value = false
            }
        }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch {
            try {
                profiles.setNotifications(uid, enabled)
            } catch (error: Exception) {
                message.value = error.arabicMessage()
            }
        }
    }
}

class ScanViewModel(container: AppContainer) : ViewModel() {
    private val rides = container.rideRepository
    val config = container.catalogRepository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppConfig.fallback())
    val message = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)
    val generation = MutableStateFlow(0)

    fun onCode(raw: String, openPayment: (String) -> Unit) {
        if (busy.value) return
        viewModelScope.launch {
            busy.value = true
            message.value = null
            when (val result = rides.claim(raw)) {
                is ClaimResult.Ready -> openPayment(result.sessionId)
                is ClaimResult.Resume -> openPayment(result.sessionId)
                is ClaimResult.Rejected -> {
                    message.value = result.message
                    generation.value += 1
                }
            }
            busy.value = false
        }
    }
}

data class PaymentUi(
    val session: RideSession? = null,
    val payment: PaymentRecord? = null,
    val balance: Double = 0.0,
    val currency: String = "ج.م",
    val fare: Double = AppConfig.DEFAULT_FARE_EGP,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
)

class PaymentViewModel(container: AppContainer, private val sessionId: String) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    private val rides = container.rideRepository
    private val profiles = container.profileRepository
    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val ui: StateFlow<PaymentUi> = combine(
        rides.observeSession(sessionId),
        rides.observePayment(sessionId),
        profiles.observeUser(uid),
        container.catalogRepository.observeConfig(),
        combine(busy, message) { isBusy, text -> isBusy to text },
    ) { session, payment, user, config, flags ->
        PaymentUi(
            session = session,
            payment = payment,
            balance = user?.walletBalance ?: 0.0,
            currency = config.currencyLabel,
            fare = if (payment?.status == PaymentStatus.SUCCESS) payment.amount else config.fareAmount,
            loading = session == null,
            busy = flags.first,
            message = flags.second,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaymentUi())

    fun pay() {
        viewModelScope.launch {
            busy.value = true
            message.value = null
            when (val result = rides.pay(sessionId)) {
                is PaymentResult.Success -> Unit
                is PaymentResult.AlreadyPaid -> Unit
                is PaymentResult.Insufficient ->
                    message.value = "الرصيد التجريبي لا يكفي. الأجرة ${result.fare} والمتاح ${result.balance}"
                is PaymentResult.Failed -> message.value = result.message
            }
            busy.value = false
        }
    }

    fun recharge() {
        viewModelScope.launch {
            busy.value = true
            try {
                profiles.rechargeDemoWallet(uid)
                message.value = "تمت إضافة رصيد تجريبي. يمكنك إعادة محاولة الدفع"
            } catch (error: Exception) {
                message.value = error.arabicMessage()
            } finally {
                busy.value = false
            }
        }
    }
}
