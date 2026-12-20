package com.mowasalah.app.domain

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUid: String?
    fun currentUserIds(): Flow<String?>
    suspend fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        vehicleCode: String?,
        plate: String?,
        routeLabel: String?,
    )

    suspend fun signIn(email: String, password: String)
    suspend fun sendPasswordReset(email: String)
    suspend fun signOut()
}

interface ProfileRepository {
    fun observeUser(uid: String): Flow<AppUser?>
    suspend fun updateProfile(uid: String, name: String, phone: String, address: String)
    suspend fun setNotifications(uid: String, enabled: Boolean)
    suspend fun rechargeDemoWallet(uid: String): Double
    suspend fun updateVehicle(vehicle: Vehicle, code: String, plate: String, routeLabel: String)
}

interface CatalogRepository {
    fun observeConfig(): Flow<AppConfig>
    suspend fun currentConfig(): AppConfig
    fun observeVehicles(driverId: String): Flow<List<Vehicle>>
    suspend fun registerVehicle(driverId: String, code: String, plate: String, routeLabel: String): String
}

interface RideRepository {
    fun observeActiveTrip(driverId: String): Flow<Trip?>
    fun observeTrips(driverId: String): Flow<List<Trip>>
    fun observeTrip(tripId: String): Flow<Trip?>
    fun observeSessions(passengerId: String): Flow<List<RideSession>>
    fun observeSession(sessionId: String): Flow<RideSession?>
    fun observeClaim(uid: String): Flow<ActiveClaim?>
    fun observePayments(driverId: String): Flow<List<PaymentRecord>>
    fun observePayment(sessionId: String): Flow<PaymentRecord?>
    suspend fun startTrip(vehicleId: String): String
    suspend fun claim(rawQr: String): ClaimResult
    suspend fun pay(sessionId: String): PaymentResult
    suspend fun cancelUnpaid(sessionId: String)
    suspend fun registerExit(sessionId: String)
    suspend fun endTrip(tripId: String): String
}
