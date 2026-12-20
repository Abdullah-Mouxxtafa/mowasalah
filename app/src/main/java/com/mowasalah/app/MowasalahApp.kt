package com.mowasalah.app

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import com.google.firebase.FirebaseApp
import com.mowasalah.app.di.AppContainer
import java.util.Locale

class MowasalahApp : Application() {
    lateinit var container: AppContainer
        private set
    var firebaseReady: Boolean = false
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(arabic(base))
    }

    override fun onCreate() {
        super.onCreate()
        firebaseReady = try {
            FirebaseApp.initializeApp(this) != null
        } catch (_: Exception) {
            false
        }
        if (firebaseReady) {
            container = AppContainer(this)
        }
    }
}

fun arabic(base: Context): Context {
    val locale = Locale.forLanguageTag("ar")
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
}
