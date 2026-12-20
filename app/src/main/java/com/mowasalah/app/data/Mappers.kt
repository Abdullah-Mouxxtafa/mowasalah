package com.mowasalah.app.data

import com.google.firebase.firestore.DocumentSnapshot
import com.mowasalah.app.domain.ActiveClaim
import com.mowasalah.app.domain.AppConfig
import com.mowasalah.app.domain.AppUser
import com.mowasalah.app.domain.ApprovalStatus
import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.PaymentRecord
import com.mowasalah.app.domain.PaymentStatus
import com.mowasalah.app.domain.RideSession
import com.mowasalah.app.domain.SeatState
import com.mowasalah.app.domain.SeatStatus
import com.mowasalah.app.domain.SessionStatus
import com.mowasalah.app.domain.Trip
import com.mowasalah.app.domain.TripStatus
import com.mowasalah.app.domain.UserRole
import com.mowasalah.app.domain.Vehicle

fun DocumentSnapshot.money(field: String, fallback: Double = 0.0): Double = when (val value = get(field)) {
    is Double -> value
    is Float -> value.toDouble()
    is Long -> value.toDouble()
    is Int -> value.toDouble()
    else -> fallback
}

fun DocumentSnapshot.millis(field: String): Long = when (val value = get(field)) {
    is Long -> value
    is Int -> value.toLong()
    is Double -> value.toLong()
    else -> 0L
}

fun DocumentSnapshot.toAppUser(): AppUser = AppUser(
    uid = id,
    name = getString("name").orEmpty(),
    email = getString("email").orEmpty(),
    phone = getString("phone").orEmpty(),
    address = getString("address").orEmpty(),
    role = UserRole.from(getString("role")),
    approvalStatus = ApprovalStatus.from(getString("approvalStatus")),
    walletBalance = money("walletBalance"),
    notificationsEnabled = getBoolean("notificationsEnabled") ?: true,
    createdAt = millis("createdAt"),
)

fun DocumentSnapshot.toConfig(): AppConfig {
    val fallback = AppConfig.fallback()
    return AppConfig(
        fareAmount = money("fareAmount", fallback.fareAmount),
        initialDemoBalance = money("initialDemoBalance", fallback.initialDemoBalance),
        demoRechargeAmount = money("demoRechargeAmount", fallback.demoRechargeAmount),
        currencyLabel = getString("currencyLabel") ?: fallback.currencyLabel,
        loadedFromFirebase = true,
    )
}

fun DocumentSnapshot.toVehicle(): Vehicle = Vehicle(
    id = id,
    code = getString("code").orEmpty(),
    plate = getString("plate").orEmpty(),
    routeLabel = getString("routeLabel").orEmpty(),
    driverId = getString("driverId").orEmpty(),
    seatCount = (getLong("seatCount") ?: Microbus.SEAT_COUNT.toLong()).toInt(),
    activeTripId = getString("activeTripId"),
    createdAt = millis("createdAt"),
)

fun DocumentSnapshot.toTrip(): Trip {
    val rawSeats = get("seats") as? Map<*, *> ?: emptyMap<Any, Any>()
    val seats = Microbus.seatNumbers.map { number ->
        val entry = rawSeats[number.toString()] as? Map<*, *>
        SeatState(
            number = number,
            status = SeatStatus.from(entry?.get("status") as? String),
            sessionId = entry?.get("sessionId") as? String,
            passengerId = entry?.get("passengerId") as? String,
            passengerName = entry?.get("passengerName") as? String,
            updatedAt = when (val updated = entry?.get("updatedAt")) {
                is Long -> updated
                is Int -> updated.toLong()
                is Double -> updated.toLong()
                else -> 0L
            },
        )
    }
    return Trip(
        id = id,
        vehicleId = getString("vehicleId").orEmpty(),
        driverId = getString("driverId").orEmpty(),
        vehicleCode = getString("vehicleCode").orEmpty(),
        plate = getString("plate").orEmpty(),
        routeLabel = getString("routeLabel").orEmpty(),
        status = TripStatus.from(getString("status")),
        startedAt = millis("startedAt"),
        endedAt = getLong("endedAt"),
        fareAmount = money("fareAmount", AppConfig.DEFAULT_FARE_EGP),
        seats = seats,
        paidCount = (getLong("paidCount") ?: 0L).toInt(),
        cancelledCount = (getLong("cancelledCount") ?: 0L).toInt(),
        revenue = money("revenue"),
    )
}

fun SeatState.toFirestore(): Map<String, Any?> = mapOf(
    "status" to status.wire,
    "sessionId" to sessionId,
    "passengerId" to passengerId,
    "passengerName" to passengerName,
    "updatedAt" to updatedAt,
)

fun availableSeat(now: Long): Map<String, Any?> = mapOf(
    "status" to SeatStatus.AVAILABLE.wire,
    "sessionId" to null,
    "passengerId" to null,
    "passengerName" to null,
    "updatedAt" to now,
)

fun DocumentSnapshot.toSession(): RideSession = RideSession(
    id = id,
    tripId = getString("tripId").orEmpty(),
    vehicleId = getString("vehicleId").orEmpty(),
    driverId = getString("driverId").orEmpty(),
    seatNumber = (getLong("seatNumber") ?: 0L).toInt(),
    passengerId = getString("passengerId").orEmpty(),
    passengerName = getString("passengerName").orEmpty(),
    vehicleCode = getString("vehicleCode").orEmpty(),
    routeLabel = getString("routeLabel").orEmpty(),
    status = SessionStatus.from(getString("status")),
    fareAmount = money("fareAmount"),
    createdAt = millis("createdAt"),
    paidAt = getLong("paidAt"),
    exitedAt = getLong("exitedAt"),
    paymentReference = getString("paymentReference"),
)

fun DocumentSnapshot.toPayment(): PaymentRecord = PaymentRecord(
    id = id,
    sessionId = getString("sessionId") ?: id,
    tripId = getString("tripId").orEmpty(),
    passengerId = getString("passengerId").orEmpty(),
    driverId = getString("driverId").orEmpty(),
    seatNumber = (getLong("seatNumber") ?: 0L).toInt(),
    vehicleCode = getString("vehicleCode").orEmpty(),
    routeLabel = getString("routeLabel").orEmpty(),
    amount = money("amount"),
    status = PaymentStatus.from(getString("status")),
    balanceAfter = if (get("balanceAfter") == null) null else money("balanceAfter"),
    reference = getString("reference").orEmpty(),
    createdAt = millis("createdAt"),
)

fun DocumentSnapshot.toClaim(): ActiveClaim = ActiveClaim(
    uid = id,
    tripId = getString("tripId").orEmpty(),
    sessionId = getString("sessionId").orEmpty(),
    seatNumber = (getLong("seatNumber") ?: 0L).toInt(),
    vehicleId = getString("vehicleId").orEmpty(),
)
