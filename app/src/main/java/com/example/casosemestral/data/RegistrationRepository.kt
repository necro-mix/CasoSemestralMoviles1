package com.example.casosemestral.data

import com.example.casosemestral.data.local.RegistrationDao
import com.example.casosemestral.data.local.RegistrationEntity
import com.example.casosemestral.domain.AppOutcome
import android.database.sqlite.SQLiteException

class RegistrationRepository(private val dao: RegistrationDao) {
    suspend fun getCachedRegistrations(): List<InterestRegistration> {
        return dao.getAll().map(::toDomain)
    }

    suspend fun getCachedOutcome(): AppOutcome<List<InterestRegistration>> {
        return try {
            val registrations = getCachedRegistrations()
            if (registrations.isEmpty()) {
                AppOutcome.Empty
            } else {
                AppOutcome.Success(registrations)
            }
        } catch (error: SQLiteException) {
            AppOutcome.Error("No se pudo leer la persistencia local.", error)
        }
    }

    suspend fun replaceCachedRegistrations(registrations: List<InterestRegistration>) {
        dao.replaceAll(registrations.map(::toEntity))
    }

    suspend fun deleteCachedRegistration(id: Long) {
        dao.deleteById(id)
    }

    private fun toEntity(registration: InterestRegistration): RegistrationEntity {
        return RegistrationEntity(
            id = registration.id,
            fullName = registration.fullName,
            email = registration.email,
            phone = registration.phone,
            organization = registration.organization,
            type = registration.type.name,
            message = registration.message,
            isContacted = registration.isContacted
        )
    }

    private fun toDomain(entity: RegistrationEntity): InterestRegistration {
        val type = runCatching { CollaborationType.valueOf(entity.type) }
            .getOrDefault(CollaborationType.DONACION_TRATAMIENTO)
        return InterestRegistration(
            id = entity.id,
            fullName = entity.fullName,
            email = entity.email,
            phone = entity.phone,
            organization = entity.organization,
            type = type,
            message = entity.message,
            isContacted = entity.isContacted
        )
    }
}
