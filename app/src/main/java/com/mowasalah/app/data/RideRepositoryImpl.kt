package com.mowasalah.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction
import com.mowasalah.app.domain.ActiveClaim
import com.mowasalah.app.domain.AppConfig
import com.mowasalah.app.domain.ApprovalStatus
import com.mowasalah.app.domain.ClaimResult
import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.PaymentRecord
import com.mowasalah.app.domain.PaymentResult
import com.mowasalah.app.domain.PaymentStatus
import com.mowasalah.app.domain.QrCodec
import com.mowasalah.app.domain.RideError
import com.mowasalah.app.domain.RideException
import com.mowasalah.app.domain.RideRepository
import com.mowasalah.app.domain.RideSession
import com.mowasalah.app.domain.SeatState
import com.mowasalah.app.domain.SeatStatus
import com.mowasalah.app.domain.SessionStatus
import com.mowasalah.app.domain.Trip
import com.mowasalah.app.domain.TripStatus
import com.mowasalah.app.domain.UserRole
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class RideRepositoryImpl(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : RideRepository {

    override fun observeActiveTrip(driverId: String): Flow<Trip?> = callbackFlow {
        val registration = db.collection("trips")
            .whereEqualTo("driverId", driverId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val trip = snap?.documents
                    ?.mapNotNull { runCatching { it.toTrip() }.getOrNull() }
                    ?.firstOrNull { it.status == TripStatus.ACTIVE && it.driverId == driverId }
                trySend(trip)
            }
        awaitClose { registration.remove() }
    }

    override fun observeTrips(driverId: String): Flow<List<Trip>> = callbackFlow {
        val registration = db.collection("trips")
            .whereEqualTo("driverId", driverId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val trips = snap?.documents?.mapNotNull { runCatching { it.toTrip() }.getOrNull() }.orEmpty()
                    .sortedByDescending { it.startedAt }
                trySend(trips)
            }
        awaitClose { registration.remove() }
    }

    override fun observeTrip(tripId: String): Flow<Trip?> = callbackFlow {
        val registration = db.collection("trips").document(tripId).addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            trySend(if (snap != null && snap.exists()) runCatching { snap.toTrip() }.getOrNull() else null)
        }
        awaitClose { registration.remove() }
    }

    override fun observeSessions(passengerId: String): Flow<List<RideSession>> = callbackFlow {
        val registration = db.collection("rideSessions")
            .whereEqualTo("passengerId", passengerId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val sessions = snap?.documents?.mapNotNull { runCatching { it.toSession() }.getOrNull() }.orEmpty()
                    .sortedByDescending { it.createdAt }
                trySend(sessions)
            }
        awaitClose { registration.remove() }
    }

    override fun observeSession(sessionId: String): Flow<RideSession?> = callbackFlow {
        val registration = db.collection("rideSessions").document(sessionId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(if (snap != null && snap.exists()) runCatching { snap.toSession() }.getOrNull() else null)
            }
        awaitClose { registration.remove() }
    }

    override fun observeClaim(uid: String): Flow<ActiveClaim?> = callbackFlow {
        val registration = db.collection("activeClaims").document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(if (snap != null && snap.exists()) runCatching { snap.toClaim() }.getOrNull() else null)
            }
        awaitClose { registration.remove() }
    }

    override fun observePayments(driverId: String): Flow<List<PaymentRecord>> = callbackFlow {
        val registration = db.collection("payments")
            .whereEqualTo("driverId", driverId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val records = snap?.documents?.mapNotNull { runCatching { it.toPayment() }.getOrNull() }.orEmpty()
                    .sortedByDescending { it.createdAt }
                trySend(records)
            }
        awaitClose { registration.remove() }
    }

    override fun observePayment(sessionId: String): Flow<PaymentRecord?> = callbackFlow {
        val registration = db.collection("payments").document(sessionId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                trySend(if (snap != null && snap.exists()) runCatching { snap.toPayment() }.getOrNull() else null)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun startTrip(vehicleId: String): String {
        val uid = uid()
        val tripRef = db.collection("trips").document()
        return try {
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef(uid))
                val user = userSnap.toAppUser()
                if (user.role != UserRole.DRIVER || user.approvalStatus != ApprovalStatus.APPROVED) {
                    fail(RideError.NOT_APPROVED, "لا يمكنك بدء رحلة قبل موافقة المسؤول")
                }
                val vehicleSnap = tx.get(vehicleRef(vehicleId))
                if (!vehicleSnap.exists()) fail(RideError.UNKNOWN, "الميكروباص غير مسجل")
                val vehicle = vehicleSnap.toVehicle()
                if (vehicle.driverId != uid) fail(RideError.NOT_OWNER, "هذه المركبة مسجلة لسائق آخر")
                val openTripIds = listOfNotNull(userSnap.getString("activeTripId"), vehicle.activeTripId)
                    .filter { it.isNotBlank() }
                    .distinct()
                val blocked = openTripIds.any { id ->
                    val existing = tx.get(tripRef(id))
                    existing.exists() && existing.getString("status") == TripStatus.ACTIVE.wire
                }
                if (blocked) {
                    fail(RideError.TRIP_ACTIVE, "أنهِ الرحلة الحالية قبل بدء رحلة جديدة")
                }
                val config = config(tx)
                val now = System.currentTimeMillis()
                val seats = Microbus.seatNumbers.associate { number ->
                    number.toString() to availableSeat(now)
                }
                tx.update(userRef(uid), "activeTripId", tripRef.id)
                tx.set(
                    tripRef,
                    mapOf(
                        "vehicleId" to vehicle.id,
                        "driverId" to uid,
                        "vehicleCode" to vehicle.code,
                        "plate" to vehicle.plate,
                        "routeLabel" to vehicle.routeLabel,
                        "status" to TripStatus.ACTIVE.wire,
                        "startedAt" to now,
                        "endedAt" to null,
                        "fareAmount" to config.fareAmount,
                        "activeKey" to "${uid}_active",
                        "seats" to seats,
                        "paidCount" to 0,
                        "cancelledCount" to 0,
                        "revenue" to 0.0,
                    ),
                )
                tx.update(vehicleRef(vehicle.id), "activeTripId", tripRef.id)
                tripRef.id
            }.await()
        } catch (error: RideException) {
            throw error
        } catch (error: Exception) {
            throw RideException(RideError.UNKNOWN, error.arabicMessage())
        }
    }

    override suspend fun claim(rawQr: String): ClaimResult {
        val uid = auth.currentUser?.uid
            ?: return ClaimResult.Rejected("سجّل الدخول أولاً")
        val parsed = QrCodec.decode(rawQr)
            ?: return ClaimResult.Rejected("هذا الرمز ليس مقعداً في مواصلة")
        val (vehicleId, seatNumber) = parsed
        return try {
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef(uid))
                if (!userSnap.exists()) fail(RideError.NOT_SIGNED_IN, "تعذر تحميل الحساب")
                val user = userSnap.toAppUser()
                if (user.role != UserRole.PASSENGER) {
                    fail(RideError.PERMISSION, "مسح المقعد متاح لحساب الراكب")
                }
                val vehicleSnap = tx.get(vehicleRef(vehicleId))
                if (!vehicleSnap.exists()) fail(RideError.INVALID_QR, "هذه المركبة غير مسجلة")
                val vehicle = vehicleSnap.toVehicle()
                val tripId = vehicle.activeTripId
                if (tripId.isNullOrBlank()) {
                    fail(RideError.TRIP_INACTIVE, "لا توجد رحلة نشطة على هذه المركبة")
                }
                val tripSnap = tx.get(tripRef(tripId))
                if (!tripSnap.exists() || tripSnap.getString("status") != TripStatus.ACTIVE.wire) {
                    fail(RideError.TRIP_INACTIVE, "الرحلة غير نشطة")
                }
                val trip = tripSnap.toTrip()
                val seat = trip.seats.first { it.number == seatNumber }
                if (seat.status != SeatStatus.AVAILABLE) {
                    if (seat.passengerId == uid && !seat.sessionId.isNullOrBlank()) {
                        if (seat.status == SeatStatus.PENDING_PAYMENT) {
                            return@runTransaction ClaimResult.Resume(seat.sessionId)
                        }
                        fail(RideError.ALREADY_RIDING, "هذا المقعد محجوز لك بالفعل")
                    }
                    fail(RideError.SEAT_BUSY, "المقعد $seatNumber مشغول الآن")
                }
                val session = sessionRef()
                val now = System.currentTimeMillis()
                tx.set(
                    session,
                    mapOf(
                        "tripId" to trip.id,
                        "vehicleId" to vehicle.id,
                        "driverId" to trip.driverId,
                        "seatNumber" to seatNumber,
                        "passengerId" to uid,
                        "passengerName" to user.name,
                        "vehicleCode" to trip.vehicleCode,
                        "routeLabel" to trip.routeLabel,
                        "status" to SessionStatus.PENDING_PAYMENT.wire,
                        "fareAmount" to 0.0,
                        "createdAt" to now,
                        "paidAt" to null,
                        "exitedAt" to null,
                        "paymentReference" to null,
                    ),
                )
                writeSeat(
                    tx = tx,
                    tripSnap = tripSnap,
                    seat = seat.copy(
                        status = SeatStatus.PENDING_PAYMENT,
                        sessionId = session.id,
                        passengerId = uid,
                        passengerName = user.name,
                        updatedAt = now,
                    ),
                )
                tx.set(
                    claimRef(uid),
                    mapOf(
                        "tripId" to trip.id,
                        "sessionId" to session.id,
                        "seatNumber" to seatNumber,
                        "vehicleId" to vehicle.id,
                    ),
                )
                ClaimResult.Ready(session.id)
            }.await()
        } catch (error: RideException) {
            ClaimResult.Rejected(error.message ?: "تعذر حجز المقعد")
        } catch (error: Exception) {
            ClaimResult.Rejected(error.arabicMessage())
        }
    }

    override suspend fun pay(sessionId: String): PaymentResult {
        val uid = auth.currentUser?.uid
            ?: return PaymentResult.Failed("سجّل الدخول أولاً")
        val charged = try {
            chargeWallet(uid, sessionId)
        } catch (error: RideException) {
            PaymentResult.Failed(error.message ?: "تعذر الدفع")
        } catch (error: Exception) {
            PaymentResult.Failed(error.arabicMessage())
        }
        if (charged is PaymentResult.Insufficient) {
            recordFailedPayment(uid, sessionId, charged.fare)
            return charged
        }
        if (charged !is PaymentResult.Success) return charged
        return try {
            markSeatPaid(uid, sessionId, charged)
        } catch (error: RideException) {
            PaymentResult.Failed(error.message ?: "تعذر تأكيد المقعد")
        } catch (error: Exception) {
            PaymentResult.Failed(error.arabicMessage())
        }
    }

    private suspend fun chargeWallet(uid: String, sessionId: String): PaymentResult {
        return db.runTransaction { tx ->
            val sessionSnap = tx.get(sessionRef(sessionId))
            if (!sessionSnap.exists()) fail(RideError.SESSION_CLOSED, "الحجز غير موجود")
            val session = sessionSnap.toSession()
            if (session.passengerId != uid) fail(RideError.PERMISSION, "هذا الحجز ليس لك")
            val tripSnap = tx.get(tripRef(session.tripId))
            if (!tripSnap.exists() || tripSnap.getString("status") != TripStatus.ACTIVE.wire) {
                fail(RideError.TRIP_INACTIVE, "الرحلة انتهت")
            }
            val trip = tripSnap.toTrip()
            val seat = trip.seats.firstOrNull { it.number == session.seatNumber }
                ?: fail(RideError.UNKNOWN, "المقعد غير موجود")
            if (session.status == SessionStatus.PAID && seat.status == SeatStatus.OCCUPIED) {
                return@runTransaction PaymentResult.AlreadyPaid(session.paymentReference.orEmpty())
            }
            if (session.status != SessionStatus.PENDING_PAYMENT ||
                seat.status != SeatStatus.PENDING_PAYMENT ||
                seat.sessionId != sessionId
            ) {
                fail(RideError.SESSION_CLOSED, "هذا الحجز لم يعد متاحاً للدفع")
            }
            val userSnap = tx.get(userRef(uid))
            val settingsSnap = tx.get(db.collection("settings").document("app"))
            val fareValue = storedFare(settingsSnap)
            val fare = fareValue.toDouble()
            val reference = "TRX" + sessionId.take(8).uppercase()
            if (userSnap.getString("chargedSessionId") == sessionId) {
                return@runTransaction PaymentResult.Success(reference, fare, userSnap.toAppUser().walletBalance)
            }
            val balanceAfter = subtractFare(userSnap.get("walletBalance"), fareValue)
                ?: fail(RideError.UNKNOWN, "تعذر قراءة الرصيد")
            if (balanceAfter.toDouble() < 0.0) {
                return@runTransaction PaymentResult.Insufficient(userSnap.toAppUser().walletBalance, fare)
            }
            val now = System.currentTimeMillis()
            tx.update(
                userRef(uid),
                mapOf(
                    "walletBalance" to balanceAfter,
                    "chargedSessionId" to sessionId,
                ),
            )
            tx.set(
                paymentRef(sessionId),
                mapOf(
                    "sessionId" to sessionId,
                    "tripId" to session.tripId,
                    "vehicleId" to session.vehicleId,
                    "driverId" to session.driverId,
                    "passengerId" to uid,
                    "seatNumber" to session.seatNumber,
                    "vehicleCode" to session.vehicleCode,
                    "routeLabel" to session.routeLabel,
                    "amount" to fareValue,
                    "status" to PaymentStatus.SUCCESS.wire,
                    "method" to "demo_wallet",
                    "balanceAfter" to balanceAfter,
                    "reference" to reference,
                    "createdAt" to now,
                ),
            )
            PaymentResult.Success(reference, fare, balanceAfter.toDouble())
        }.await()
    }

    private suspend fun markSeatPaid(uid: String, sessionId: String, charged: PaymentResult.Success): PaymentResult {
        db.runTransaction { tx ->
            val sessionSnap = tx.get(sessionRef(sessionId))
            if (!sessionSnap.exists()) fail(RideError.SESSION_CLOSED, "الحجز غير موجود")
            val session = sessionSnap.toSession()
            if (session.passengerId != uid) fail(RideError.PERMISSION, "هذا الحجز ليس لك")
            val tripSnap = tx.get(tripRef(session.tripId))
            if (!tripSnap.exists() || tripSnap.getString("status") != TripStatus.ACTIVE.wire) {
                fail(RideError.TRIP_INACTIVE, "الرحلة انتهت")
            }
            val trip = tripSnap.toTrip()
            val seat = trip.seats.firstOrNull { it.number == session.seatNumber }
                ?: fail(RideError.UNKNOWN, "المقعد غير موجود")
            if (session.status == SessionStatus.PAID && seat.status == SeatStatus.OCCUPIED) {
                return@runTransaction
            }
            if (seat.sessionId != sessionId) fail(RideError.SESSION_CLOSED, "المقعد مرتبط بحجز آخر")
            val now = System.currentTimeMillis()
            if (session.status != SessionStatus.PAID) {
                tx.update(
                    sessionRef(sessionId),
                    mapOf(
                        "status" to SessionStatus.PAID.wire,
                        "fareAmount" to charged.amount,
                        "paidAt" to now,
                        "paymentReference" to charged.reference,
                    ),
                )
            }
            if (seat.status != SeatStatus.OCCUPIED) {
                val key = seat.number.toString()
                tx.update(
                    tripSnap.reference,
                    mapOf(
                        "seats.$key.status" to SeatStatus.OCCUPIED.wire,
                        "seats.$key.updatedAt" to now,
                    ),
                )
            }
        }.await()
        return charged
    }

    override suspend fun cancelUnpaid(sessionId: String) {
        closeSession(sessionId, SessionStatus.CANCELLED, requirePaid = false)
    }

    override suspend fun registerExit(sessionId: String) {
        closeSession(sessionId, SessionStatus.EXITED, requirePaid = true)
    }

    override suspend fun endTrip(tripId: String): String {
        val uid = uid()
        return try {
            db.runTransaction { tx ->
                val tripSnap = tx.get(tripRef(tripId))
                if (!tripSnap.exists()) fail(RideError.UNKNOWN, "الرحلة غير موجودة")
                val trip = tripSnap.toTrip()
                if (trip.driverId != uid) fail(RideError.NOT_OWNER, "هذه الرحلة لسائق آخر")
                if (trip.status != TripStatus.ACTIVE) fail(RideError.TRIP_INACTIVE, "الرحلة منتهية")
                val user = tx.get(userRef(uid)).toAppUser()
                if (user.approvalStatus != ApprovalStatus.APPROVED) {
                    fail(RideError.NOT_APPROVED, "الحساب غير مصرح له بإنهاء الرحلة")
                }
                var paid = 0
                var cancelled = 0
                var revenue = 0.0
                val now = System.currentTimeMillis()
                val sessionSnaps = mutableListOf<Pair<SeatState, DocumentSnapshot?>>()
                trip.seats.forEach { seat ->
                    val sessionId = seat.sessionId
                    if (sessionId.isNullOrBlank()) {
                        sessionSnaps += seat to null
                    } else {
                        sessionSnaps += seat to tx.get(sessionRef(sessionId))
                    }
                }
                val claimSnaps = sessionSnaps.mapNotNull { (seat, session) ->
                    val passengerId = session?.getString("passengerId") ?: seat.passengerId
                    if (passengerId.isNullOrBlank()) null else passengerId to tx.get(claimRef(passengerId))
                }.toMap()
                val updatedSeats = trip.seats.associate { it.number.toString() to it.toFirestore() }.toMutableMap()
                sessionSnaps.forEach { (seat, sessionSnap) ->
                    val sessionId = seat.sessionId
                    if (sessionSnap != null && sessionSnap.exists() && !sessionId.isNullOrBlank()) {
                        val status = sessionSnap.getString("status")
                        val passengerId = sessionSnap.getString("passengerId")
                        when (status) {
                            SessionStatus.PAID.wire -> {
                                paid++
                                revenue += sessionSnap.money("fareAmount")
                                tx.update(
                                    sessionRef(sessionId),
                                    mapOf(
                                        "status" to SessionStatus.EXITED.wire,
                                        "exitedAt" to now,
                                    ),
                                )
                            }
                            SessionStatus.PENDING_PAYMENT.wire -> {
                                cancelled++
                                tx.update(
                                    sessionRef(sessionId),
                                    mapOf(
                                        "status" to SessionStatus.CANCELLED.wire,
                                        "exitedAt" to now,
                                    ),
                                )
                            }
                        }
                        val claim = passengerId?.let { claimSnaps[it] }
                        if (claim != null && claim.exists() && claim.getString("sessionId") == sessionId) {
                            tx.delete(claimRef(passengerId))
                        }
                    }
                    updatedSeats[seat.number.toString()] = availableSeat(now)
                }
                tx.update(
                    tripRef(tripId),
                    mapOf(
                        "status" to TripStatus.ENDED.wire,
                        "endedAt" to now,
                        "activeKey" to null,
                        "seats" to updatedSeats,
                        "paidCount" to paid,
                        "cancelledCount" to cancelled,
                        "revenue" to revenue,
                    ),
                )
                tx.update(vehicleRef(trip.vehicleId), "activeTripId", null)
                tx.update(userRef(uid), "activeTripId", null)
                tripId
            }.await()
        } catch (error: RideException) {
            throw error
        } catch (error: Exception) {
            throw RideException(RideError.UNKNOWN, error.arabicMessage())
        }
    }

    private suspend fun closeSession(sessionId: String, target: SessionStatus, requirePaid: Boolean) {
        val uid = uid()
        try {
            db.runTransaction { tx ->
                val sessionSnap = tx.get(sessionRef(sessionId))
                if (!sessionSnap.exists()) fail(RideError.SESSION_CLOSED, "الحجز غير موجود")
                val session = sessionSnap.toSession()
                val tripSnap = tx.get(tripRef(session.tripId))
                if (!tripSnap.exists()) fail(RideError.UNKNOWN, "الرحلة غير موجودة")
                val trip = tripSnap.toTrip()
                if (trip.driverId != uid) fail(RideError.NOT_OWNER, "فقط سائق الرحلة يستطيع هذا الإجراء")
                if (trip.status != TripStatus.ACTIVE) fail(RideError.TRIP_INACTIVE, "الرحلة منتهية")
                val expected = if (requirePaid) SessionStatus.PAID else SessionStatus.PENDING_PAYMENT
                if (session.status != expected) {
                    val message = if (requirePaid) {
                        "لا يمكن تسجيل النزول قبل اكتمال الدفع"
                    } else {
                        "هذا الحجز ليس بانتظار الدفع"
                    }
                    fail(RideError.SESSION_CLOSED, message)
                }
                val seat = trip.seats.first { it.number == session.seatNumber }
                if (seat.sessionId != sessionId) fail(RideError.SESSION_CLOSED, "المقعد مرتبط بحجز آخر")
                val claim = tx.get(claimRef(session.passengerId))
                val now = System.currentTimeMillis()
                tx.update(
                    sessionRef(sessionId),
                    mapOf(
                        "status" to target.wire,
                        "exitedAt" to now,
                    ),
                )
                writeSeat(tx, tripSnap, seat.copy(
                    status = SeatStatus.AVAILABLE,
                    sessionId = null,
                    passengerId = null,
                    passengerName = null,
                    updatedAt = now,
                ))
                if (claim.exists() && claim.getString("sessionId") == sessionId) {
                    tx.delete(claimRef(session.passengerId))
                }
            }.await()
        } catch (error: RideException) {
            throw error
        } catch (error: Exception) {
            throw RideException(RideError.UNKNOWN, error.arabicMessage())
        }
    }

    private suspend fun recordFailedPayment(uid: String, sessionId: String, fare: Double) {
        runCatching {
            db.runTransaction { tx ->
                val session = tx.get(sessionRef(sessionId))
                val payment = tx.get(paymentRef(sessionId))
                if (!session.exists() || session.getString("status") != SessionStatus.PENDING_PAYMENT.wire) {
                    return@runTransaction
                }
                if (payment.exists() && payment.getString("status") == PaymentStatus.SUCCESS.wire) {
                    return@runTransaction
                }
                tx.set(
                    paymentRef(sessionId),
                    mapOf(
                        "sessionId" to sessionId,
                        "tripId" to session.getString("tripId"),
                        "vehicleId" to session.getString("vehicleId"),
                        "driverId" to session.getString("driverId"),
                        "passengerId" to uid,
                        "seatNumber" to session.getLong("seatNumber"),
                        "vehicleCode" to session.getString("vehicleCode"),
                        "routeLabel" to session.getString("routeLabel"),
                        "amount" to fare,
                        "status" to PaymentStatus.FAILED.wire,
                        "method" to "demo_wallet",
                        "balanceAfter" to null,
                        "reference" to "",
                        "createdAt" to System.currentTimeMillis(),
                    ),
                )
            }.await()
        }
    }

    private fun writeSeat(tx: Transaction, tripSnap: DocumentSnapshot, seat: SeatState) {
        val trip = tripSnap.toTrip()
        val seats = trip.seats.associate { current ->
            val value = if (current.number == seat.number) seat else current
            value.number.toString() to value.toFirestore()
        }
        tx.update(tripSnap.reference, "seats", seats)
    }

    private fun config(tx: Transaction): AppConfig {
        val snap = tx.get(db.collection("settings").document("app"))
        return if (snap.exists()) snap.toConfig() else AppConfig.fallback()
    }

    private fun storedFare(settings: DocumentSnapshot): Number {
        if (!settings.exists()) return 5L
        return when (val value = settings.get("fareAmount")) {
            is Long -> value
            is Int -> value.toLong()
            is Double -> value
            is Float -> value.toDouble()
            else -> 5L
        }
    }

    private fun subtractFare(balance: Any?, fare: Number): Number? {
        val balanceIsWhole = balance is Long || balance is Int
        val fareIsWhole = fare is Long || fare is Int
        return when (balance) {
            is Long, is Int, is Double, is Float -> {
                val current = (balance as Number).toDouble()
                val next = current - fare.toDouble()
                if (next < 0.0) next
                else if (balanceIsWhole && fareIsWhole) next.toLong() else next
            }
            else -> null
        }
    }

    private fun uid(): String = auth.currentUser?.uid
        ?: throw RideException(RideError.NOT_SIGNED_IN, "سجّل الدخول أولاً")

    private fun fail(error: RideError, message: String): Nothing = throw RideException(error, message)

    private fun userRef(uid: String): DocumentReference = db.collection("users").document(uid)
    private fun vehicleRef(id: String): DocumentReference = db.collection("vehicles").document(id)
    private fun tripRef(id: String): DocumentReference = db.collection("trips").document(id)
    private fun sessionRef(id: String): DocumentReference = db.collection("rideSessions").document(id)
    private fun sessionRef(): DocumentReference = db.collection("rideSessions").document()
    private fun paymentRef(id: String): DocumentReference = db.collection("payments").document(id)
    private fun claimRef(uid: String): DocumentReference = db.collection("activeClaims").document(uid)
}
