package com.example.citas

import android.app.Application
import com.google.android.libraries.places.api.Places
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class.
 * Initializes the Google Places SDK before any Activity is created.
 *
 * MAPS_API_KEY is injected by the secrets-gradle-plugin from local.properties.
 */
@HiltAndroidApp
class AppointmentsApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        if (!Places.isInitialized()) {
            Places.initializeWithNewPlacesApiEnabled(applicationContext, BuildConfig.MAPS_API_KEY)
        }
    }
}