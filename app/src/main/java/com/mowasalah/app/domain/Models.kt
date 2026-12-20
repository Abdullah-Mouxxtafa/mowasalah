package com.mowasalah.app.domain

enum class UserRole(val wire: String) {
    PASSENGER("passenger"),
    DRIVER("driver");

    companion object {
        fun from(value: String?): UserRole = entries.firstOrNull { it.wire == value } ?: PASSENGER
    }
}

enum class ApprovalStatus(val wire: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected");

    companion object {
        fun from(value: String?): ApprovalStatus? = entries.firstOrNull { it.wire == value }
    }
}

enum class SeatStatus(val wire: String) {
    AVAILABLE("available"),
    PENDING_PAYMENT("pending_payment"),
    OCCUPIED("occupied");

    companion object {
        fun from(value: String?): SeatStatus = entries.firstOrNull { it.wire == value } ?: AVAILABLE
    }
}

enum class SessionStatus(val wire: String) {
    PENDING_PAYMENT("pending_payment"),
    PAID("paid"),
    EXITED("exited"),
    CANCELLED("cancelled");

    companion object {
        fun from(value: String?): SessionStatus =
            entries.firstOrNull { it.wire == value } ?: CANCELLED
    }
}

enum class PaymentStatus(val wire: String) {
    SUCCESS("success"),
    FAILED("failed");

    companion object {
        fun from(value: String?): PaymentStatus = entries.firstOrNull { it.wire == value } ?: FAILED
    }
}

enum class TripStatus(val wire: String) {
    ACTIVE("active"),
    ENDED("ended");

    companion object {
        fun from(value: String?): TripStatus = entries.firstOrNull { it.wire == value } ?: ENDED
    }
}

/**
 * The only in-app copy of the approved fare and demo-wallet defaults.
 * Firestore document settings/app overrides these when it exists.
 * Drivers have no write path to that document.
 */
data class AppConfig(
    val fareAmount: Double,
    val initialDemoBalance: Double,
    val demoRechargeAmount: Double,
    val currencyLabel: String,
    val loadedFromFirebase: Boolean,
) {
    companion object {
        const val DEFAULT_FARE_EGP = 5.0
        const val DEFAULT_INITIAL_DEMO_BALANCE = 150.0
        const val DEFAULT_DEMO_RECHARGE = 50.0

        fun fallback(): AppConfig = AppConfig(
            fareAmount = DEFAULT_FARE_EGP,
            initialDemoBalance = DEFAULT_INITIAL_DEMO_BALANCE,
            demoRechargeAmount = DEFAULT_DEMO_RECHARGE,
            currencyLabel = "ج.م",
            loadedFromFirebase = false,
        )
    }
}

object Microbus {
    const val SEAT_COUNT = 14
    val seatNumbers: List<Int> = (1..SEAT_COUNT).toList()
    val frontSeats: List<Int> = listOf(1, 2)
    val rearRows: List<List<Int>> = listOf(
        listOf(3, 4, 5),
        listOf(6, 7, 8),
        listOf(9, 10, 11),
        listOf(12, 13, 14),
    )
}

data class AppUser(
    val uid: String,
    val name: String,
    val email: String,
    val phone: String,
    val address: String,
    val role: UserRole,
    val approvalStatus: ApprovalStatus?,
    val walletBalance: Double,
    val notificationsEnabled: Boolean,
    val createdAt: Long,
)

data class Vehicle(
    val id: String,
    val code: String,
    val plate: String,
    val routeLabel: String,
    val driverId: String,
    val seatCount: Int,
    val activeTripId: String?,
    val createdAt: Long,
)

data class SeatState(
    val number: Int,
    val status: SeatStatus,
    val sessionId: String?,
    val passengerId: String?,
    val passengerName: String?,
    val updatedAt: Long,
)

data class Trip(
    val id: String,
    val vehicleId: String,
    val driverId: String,
    val vehicleCode: String,
    val plate: String,
    val routeLabel: String,
    val status: TripStatus,
    val startedAt: Long,
    val endedAt: Long?,
    val fareAmount: Double,
    val seats: List<SeatState>,
    val paidCount: Int,
    val cancelledCount: Int,
    val revenue: Double,
)

data class RideSession(
    val id: String,
    val tripId: String,
    val vehicleId: String,
    val driverId: String,
    val seatNumber: Int,
    val passengerId: String,
    val passengerName: String,
    val vehicleCode: String,
    val routeLabel: String,
    val status: SessionStatus,
    val fareAmount: Double,
    val createdAt: Long,
    val paidAt: Long?,
    val exitedAt: Long?,
    val paymentReference: String?,
)

data class PaymentRecord(
    val id: String,
    val sessionId: String,
    val tripId: String,
    val passengerId: String,
    val driverId: String,
    val seatNumber: Int,
    val vehicleCode: String,
    val routeLabel: String,
    val amount: Double,
    val status: PaymentStatus,
    val balanceAfter: Double?,
    val reference: String,
    val createdAt: Long,
)

data class ActiveClaim(
    val uid: String,
    val tripId: String,
    val sessionId: String,
    val seatNumber: Int,
    val vehicleId: String,
)

data class SeatStats(
    val paid: Int,
    val unpaid: Int,
    val available: Int,
) {
    val total: Int = paid + unpaid + available
    val occupancy: Float = if (total == 0) 0f else (paid + unpaid).toFloat() / total.toFloat()
    val paymentRate: Float = if (paid + unpaid == 0) 0f else paid.toFloat() / (paid + unpaid).toFloat()
}

fun statsOf(seats: Collection<SeatState>): SeatStats {
    var paid = 0
    var unpaid = 0
    var available = 0
    seats.forEach { seat ->
        when (seat.status) {
            SeatStatus.OCCUPIED -> paid++
            SeatStatus.PENDING_PAYMENT -> unpaid++
            SeatStatus.AVAILABLE -> available++
        }
    }
    return SeatStats(paid, unpaid, available)
}

enum class RideError {
    NOT_SIGNED_IN,
    NOT_APPROVED,
    NOT_OWNER,
    TRIP_ACTIVE,
    TRIP_INACTIVE,
    INVALID_QR,
    SEAT_BUSY,
    ALREADY_RIDING,
    INSUFFICIENT_BALANCE,
    ALREADY_PAID,
    SESSION_CLOSED,
    NETWORK,
    PERMISSION,
    UNKNOWN,
}

class RideException(val error: RideError, message: String) : Exception(message)

sealed interface ClaimResult {
    data class Ready(val sessionId: String) : ClaimResult
    data class Resume(val sessionId: String) : ClaimResult
    data class Rejected(val message: String) : ClaimResult
}

sealed interface PaymentResult {
    data class Success(val reference: String, val amount: Double, val balanceAfter: Double) : PaymentResult
    data class AlreadyPaid(val reference: String) : PaymentResult
    data class Insufficient(val balance: Double, val fare: Double) : PaymentResult
    data class Failed(val message: String) : PaymentResult
}
