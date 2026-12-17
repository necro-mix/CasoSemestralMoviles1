package com.example.casosemestral.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RegistrationDao {
    @Query("SELECT * FROM interest_registrations ORDER BY id DESC")
    suspend fun getAll(): List<RegistrationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replaceAll(registrations: List<RegistrationEntity>)

    @Query("DELETE FROM interest_registrations")
    suspend fun clear()

    @Query("DELETE FROM interest_registrations WHERE id = :id")
    suspend fun deleteById(id: Long)
}
