package com.example.casosemestral.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "interest_registrations")
data class RegistrationEntity(
    @PrimaryKey val id: Long,
    val fullName: String,
    val email: String,
    val phone: String,
    val organization: String,
    val type: String,
    val message: String,
    val isContacted: Boolean
)
