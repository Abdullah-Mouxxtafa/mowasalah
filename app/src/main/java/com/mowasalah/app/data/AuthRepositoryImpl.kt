package com.mowasalah.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mowasalah.app.domain.AppConfig
import com.mowasalah.app.domain.AuthRepository
import com.mowasalah.app.domain.Microbus
import com.mowasalah.app.domain.UserRole
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepositoryImpl(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : AuthRepository {
    override val currentUid: String?
        get() = auth.currentUser?.uid

    override fun currentUserIds(): Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebase ->
            trySend(firebase.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun signUp(
        name: String,
        email: String,
        phone: String,
        password: String,
        role: UserRole,
        vehicleCode: String?,
        plate: String?,
        routeLabel: String?,
    ) {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("missing user")
        val config = readConfig()
        val now = System.currentTimeMillis()
        val profile = hashMapOf<String, Any?>(
            "name" to name.trim(),
            "email" to email.trim(),
            "phone" to phone.trim(),
            "address" to "",
            "role" to role.wire,
            "walletBalance" to if (role == UserRole.PASSENGER) config.initialDemoBalance else 0.0,
            "notificationsEnabled" to true,
            "createdAt" to now,
        )
        if (role == UserRole.DRIVER) {
            profile["approvalStatus"] = "pending"
        }
        try {
            db.collection("users").document(user.uid).set(profile).await()
            if (role == UserRole.DRIVER) {
                db.collection("vehicles").add(
                    mapOf(
                        "code" to vehicleCode.orEmpty().trim(),
                        "plate" to plate.orEmpty().trim(),
                        "routeLabel" to routeLabel.orEmpty().trim(),
                        "driverId" to user.uid,
                        "seatCount" to Microbus.SEAT_COUNT,
                        "activeTripId" to null,
                        "createdAt" to now,
                    ),
                ).await()
            }
        } catch (error: Exception) {
            runCatching { user.delete().await() }
            auth.signOut()
            throw error
        }
    }

    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
    }

    override suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    private suspend fun readConfig(): AppConfig {
        val snap = db.collection("settings").document("app").get().await()
        return if (snap.exists()) snap.toConfig() else AppConfig.fallback()
    }
}
