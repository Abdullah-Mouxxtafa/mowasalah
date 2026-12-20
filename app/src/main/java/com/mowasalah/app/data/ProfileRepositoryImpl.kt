package com.mowasalah.app.data

import com.google.firebase.firestore.FirebaseFirestore
import com.mowasalah.app.domain.AppConfig
import com.mowasalah.app.domain.AppUser
import com.mowasalah.app.domain.CatalogRepository
import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.ProfileRepository
import com.mowasalah.app.domain.RideException
import com.mowasalah.app.domain.RideError
import com.mowasalah.app.domain.UserRole
import com.mowasalah.app.domain.Vehicle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class ProfileRepositoryImpl(
    private val db: FirebaseFirestore,
) : ProfileRepository {
    override fun observeUser(uid: String): Flow<AppUser?> = callbackFlow {
        val registration = db.collection("users").document(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            trySend(if (snap != null && snap.exists()) runCatching { snap.toAppUser() }.getOrNull() else null)
        }
        awaitClose { registration.remove() }
    }

    override suspend fun updateProfile(uid: String, name: String, phone: String, address: String) {
        db.collection("users").document(uid).update(
            mapOf(
                "name" to name.trim(),
                "phone" to phone.trim(),
                "address" to address.trim(),
            ),
        ).await()
    }

    override suspend fun setNotifications(uid: String, enabled: Boolean) {
        db.collection("users").document(uid).update("notificationsEnabled", enabled).await()
    }

    override suspend fun rechargeDemoWallet(uid: String): Double {
        val userRef = db.collection("users").document(uid)
        val settingsRef = db.collection("settings").document("app")
        return db.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            val user = userSnap.toAppUser()
            if (user.role != UserRole.PASSENGER) {
                throw RideException(RideError.PERMISSION, "الشحن التجريبي متاح للراكب فقط")
            }
            val settings = tx.get(settingsRef)
            val recharge = if (settings.exists()) settings.toConfig().demoRechargeAmount else AppConfig.DEFAULT_DEMO_RECHARGE
            val updated = user.walletBalance + recharge
            tx.update(userRef, "walletBalance", updated)
            updated
        }.await()
    }

    override suspend fun updateVehicle(vehicle: Vehicle, code: String, plate: String, routeLabel: String) {
        db.collection("vehicles").document(vehicle.id).update(
            mapOf(
                "code" to code.trim(),
                "plate" to plate.trim(),
                "routeLabel" to routeLabel.trim(),
            ),
        ).await()
    }
}

class CatalogRepositoryImpl(
    private val db: FirebaseFirestore,
) : CatalogRepository {
    override fun observeConfig(): Flow<AppConfig> = callbackFlow {
        val registration = db.collection("settings").document("app").addSnapshotListener { snap, error ->
            if (error != null) {
                trySend(AppConfig.fallback())
                return@addSnapshotListener
            }
            trySend(if (snap != null && snap.exists()) snap.toConfig() else AppConfig.fallback())
        }
        awaitClose { registration.remove() }
    }

    override suspend fun currentConfig(): AppConfig {
        val snap = db.collection("settings").document("app").get().await()
        return if (snap.exists()) snap.toConfig() else AppConfig.fallback()
    }

    override fun observeVehicles(driverId: String): Flow<List<Vehicle>> = callbackFlow {
        val registration = db.collection("vehicles")
            .whereEqualTo("driverId", driverId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val vehicles = snap?.documents?.mapNotNull { runCatching { it.toVehicle() }.getOrNull() }.orEmpty()
                    .sortedBy { it.createdAt }
                trySend(vehicles)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun registerVehicle(
        driverId: String,
        code: String,
        plate: String,
        routeLabel: String,
    ): String {
        val ref = db.collection("vehicles").add(
            mapOf(
                "code" to code.trim(),
                "plate" to plate.trim(),
                "routeLabel" to routeLabel.trim(),
                "driverId" to driverId,
                "seatCount" to Microbus.SEAT_COUNT,
                "activeTripId" to null,
                "createdAt" to System.currentTimeMillis(),
            ),
        ).await()
        return ref.id
    }
}
