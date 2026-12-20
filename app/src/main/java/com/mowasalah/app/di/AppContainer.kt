package com.mowasalah.app.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.mowasalah.app.data.AuthRepositoryImpl
import com.mowasalah.app.data.CatalogRepositoryImpl
import com.mowasalah.app.data.LocalPreferences
import com.mowasalah.app.data.ProfileRepositoryImpl
import com.mowasalah.app.data.RideRepositoryImpl
import com.mowasalah.app.domain.AuthRepository
import com.mowasalah.app.domain.CatalogRepository
import com.mowasalah.app.domain.ProfileRepository
import com.mowasalah.app.domain.RideRepository

class AppContainer(context: Context) {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    val preferences = LocalPreferences(context)
    val authRepository: AuthRepository = AuthRepositoryImpl(auth, db)
    val profileRepository: ProfileRepository = ProfileRepositoryImpl(db)
    val catalogRepository: CatalogRepository = CatalogRepositoryImpl(db)
    val rideRepository: RideRepository = RideRepositoryImpl(auth, db)
}
