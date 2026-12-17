package com.example.casosemestral.domain

import com.example.casosemestral.data.UserRole

object UserRoleMapper {
    fun fromApi(role: String?): UserRole {
        return when (role?.uppercase()) {
            "ADMIN", "ADMIN_TEAM", "STAFF" -> UserRole.ADMIN_TEAM
            "VOLUNTARIO", "VOLUNTEER" -> UserRole.VOLUNTEER
            "DONANTE", "DONOR" -> UserRole.DONOR
            else -> UserRole.DONOR
        }
    }
}
