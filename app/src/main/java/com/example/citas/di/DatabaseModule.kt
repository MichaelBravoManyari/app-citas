package com.example.citas.di

import android.content.Context
import androidx.room.Room
import com.example.citas.data.dao.AppointmentDao
import com.example.citas.data.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun providesAppointmentDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase =
        Room
            .databaseBuilder(
                context,
                AppDatabase::class.java,
                AppDatabase.DATABASE_NAME,
            ).build()
}

@Module
@InstallIn(SingletonComponent::class)
object DaoModule {
    @Provides
    fun providesAppointmentDao(database: AppDatabase): AppointmentDao = database.appointmentDao()
}
