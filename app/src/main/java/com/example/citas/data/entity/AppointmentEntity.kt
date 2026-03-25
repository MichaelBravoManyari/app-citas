package com.example.citas.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing the "appointments" table in SQLite.
 * Design decisions:
 * - Index on dateTimeMs: speeds up upcoming/past appointment filtering.
 */
@Entity(
    tableName = "appointments",
    indices = [
        Index(value = ["date_time_ms"])
    ]
)
data class AppointmentEntity(

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    /** Appointment title or name. Required — NOT NULL guaranteed in the Mapper. */
    @ColumnInfo(name = "title")
    val title: String,

    /**
     * Date and time stored as milliseconds since UTC epoch.
     * Long is used for maximum compatibility with SQLite and range queries.
     */
    @ColumnInfo(name = "date_time_ms")
    val dateTimeMs: Long,

    /** Latitude WGS-84 [-90, 90]. */
    @ColumnInfo(name = "latitude")
    val latitude: Double,

    /** Longitude WGS-84 [-180, 180]. */
    @ColumnInfo(name = "longitude")
    val longitude: Double,

    /** Human-readable address obtained via Google Maps API. Required. */
    @ColumnInfo(name = "address")
    val address: String
)
