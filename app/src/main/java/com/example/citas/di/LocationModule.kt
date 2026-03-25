package com.example.citas.di

import android.content.Context
import com.example.citas.data.repository.LocationRepositoryImpl
import com.example.citas.domain.repository.LocationRepository
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.net.PlacesClient
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// ─────────────────────────────────────────────────────────────────────────────
// LocationModule — wires the Places SDK and the Location repository
// ─────────────────────────────────────────────────────────────────────────────

@Module
@InstallIn(SingletonComponent::class)
object PlacesModule {

    /**
     * Provides the singleton [PlacesClient].
     * Places.initializeWithNewPlacesApiEnabled() must be called before this — handled in
     * [com.example.citas.AppointmentsApplication.onCreate] (see below).
     */
    @Provides
    @Singleton
    fun providePlacesClient(@ApplicationContext context: Context): PlacesClient =
        Places.createClient(context)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class LocationModule {

    @Binds
    @Singleton
    abstract fun bindLocationRepository(
        impl: LocationRepositoryImpl
    ): LocationRepository
}
