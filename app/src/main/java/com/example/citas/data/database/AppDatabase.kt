package com.example.citas.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.citas.data.dao.AppointmentDao
import com.example.citas.data.entity.AppointmentEntity

/**
 * Main Room database class.
 */
@Database(
    entities = [AppointmentEntity::class],
    version = 1,
    exportSchema = true // generates JSON schema in /schemas/ for CI
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun appointmentDao(): AppointmentDao

    companion object {
        const val DATABASE_NAME = "appointments_database"
    }
}