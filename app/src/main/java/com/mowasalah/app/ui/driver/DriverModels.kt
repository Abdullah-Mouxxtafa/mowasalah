package com.mowasalah.app.ui.driver

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mowasalah.app.data.arabicMessage
import com.mowasalah.app.data.seatQrBitmap
import com.mowasalah.app.di.AppContainer
import com.mowasalah.app.domain.AppConfig
import com.mowasalah.app.domain.AppUser
import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.PaymentRecord
import com.mowasalah.app.domain.PaymentStatus
import com.mowasalah.app.domain.Trip
import com.mowasalah.app.domain.TripStatus
import com.mowasalah.app.domain.Vehicle
import com.mowasalah.app.domain.statsOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DriverHomeUi(
    val user: AppUser? = null,
    val config: AppConfig = AppConfig.fallback(),
    val vehicles: List<Vehicle> = emptyList(),
    val trip: Trip? = null,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
)

class DriverHomeViewModel(container: AppContainer) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    private val rides = container.rideRepository
    private val catalog = container.catalogRepository
    private val profiles = container.profileRepository
    private val busy = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    val ui: StateFlow<DriverHomeUi> = combine(
        profiles.observeUser(uid),
        catalog.observeConfig(),
        catalog.observeVehicles(uid),
        rides.observeActiveTrip(uid),
        combine(busy, message) { isBusy, text -> isBusy to text },
    ) { user, config, vehicles, trip, flags ->
        DriverHomeUi(user, config, vehicles, trip, user == null, flags.first, flags.second)
    }.catch { emit(DriverHomeUi(loading = false, message = it.arabicMessage())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DriverHomeUi())

    fun start(vehicleId: String, onStarted: () -> Unit) {
        launch {
            rides.startTrip(vehicleId)
            onStarted()
        }
    }

    fun end(onEnded: (String) -> Unit) {
        val tripId = ui.value.trip?.id ?: return
        launch {
            val id = rides.endTrip(tripId)
            onEnded(id)
        }
    }

    fun register(code: String, plate: String, route: String) {
        launch { catalog.registerVehicle(uid, code, plate, route) }
    }

    fun updateVehicle(vehicle: Vehicle, code: String, plate: String, route: String) {
        launch { profiles.updateVehicle(vehicle, code, plate, route) }
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            busy.value = true
            message.value = null
            try {
                block()
            } catch (error: Exception) {
                message.value = error.arabicMessage()
            } finally {
                busy.value = false
            }
        }
    }
}

class SeatMapViewModel(container: AppContainer) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    private val rides = container.rideRepository
    val trip = rides.observeActiveTrip(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val message = MutableStateFlow<String?>(null)
    val busy = MutableStateFlow(false)

    fun cancel(sessionId: String) = act { rides.cancelUnpaid(sessionId) }
    fun exit(sessionId: String) = act { rides.registerExit(sessionId) }

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch {
            busy.value = true
            message.value = null
            try {
                block()
            } catch (error: Exception) {
                message.value = error.arabicMessage()
            } finally {
                busy.value = false
            }
        }
    }
}

data class ReportUi(
    val payments: List<PaymentRecord> = emptyList(),
    val trips: List<Trip> = emptyList(),
    val currency: String = "ج.م",
)

class ReportsViewModel(container: AppContainer) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    val ui = combine(
        container.rideRepository.observePayments(uid),
        container.rideRepository.observeTrips(uid),
        container.catalogRepository.observeConfig(),
    ) { payments, trips, config ->
        ReportUi(payments, trips, config.currencyLabel)
    }.catch { emit(ReportUi()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportUi())
}

data class QrSeat(val number: Int, val bitmap: Bitmap)

class QrBoardViewModel(container: AppContainer) : ViewModel() {
    private val uid = container.authRepository.currentUid.orEmpty()
    val vehicles = container.catalogRepository.observeVehicles(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val codes = MutableStateFlow<List<QrSeat>>(emptyList())
    val selected = MutableStateFlow<String?>(null)

    fun select(vehicleId: String) {
        selected.value = vehicleId
        viewModelScope.launch {
            val bitmaps = withContext(Dispatchers.Default) {
                Microbus.seatNumbers.map { number -> QrSeat(number, seatQrBitmap(vehicleId, number, 420)) }
            }
            codes.value = bitmaps
        }
    }
}

class SummaryViewModel(container: AppContainer, tripId: String) : ViewModel() {
    val trip = container.rideRepository.observeTrip(tripId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val config = container.catalogRepository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppConfig.fallback())
}

fun Trip.liveStats() = statsOf(seats)

fun Trip.isActive() = status == TripStatus.ACTIVE

fun List<PaymentRecord>.successful() = filter { it.status == PaymentStatus.SUCCESS }
