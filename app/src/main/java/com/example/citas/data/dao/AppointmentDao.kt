package com.example.citas.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.citas.data.entity.AppointmentEntity
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO (Data Access Object) for the Appointment entity.
 */
@Dao
interface AppointmentDao {

    // ── Writes ────────────────────────────────────────────────────────────

    /**
     * Inserts a new appointment.
     * @return inserted row ID.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(appointment: AppointmentEntity): Long

    // ── Reads ─────────────────────────────────────────────────────────────

    /**
     * Emits the full appointments list ordered by date ascending.
     * Room automatically re-emits whenever the table changes.
     */
    @Query("SELECT * FROM appointments ORDER BY date_time_ms ASC")
    fun observeAll(): Flow<List<AppointmentEntity>>

    // ── Deletes ───────────────────────────────────────────────────────────

    /**
     * Deletes the appointment with the given [id].
     * Returns the number of rows affected (0 if the id was not found).
     */
    @Query("DELETE FROM appointments WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}