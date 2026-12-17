package com.example.casosemestral.data

import com.example.casosemestral.data.local.RegistrationDao
import com.example.casosemestral.data.local.RegistrationEntity
import com.example.casosemestral.domain.AppOutcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationRepositoryTest {
    @Test
    fun `replaces and reads cached registrations`() = runBlocking {
        val dao = FakeRegistrationDao()
        val repository = RegistrationRepository(dao)
        val registrations = listOf(
            InterestRegistration(
                id = 7L,
                fullName = "Ana Pérez",
                email = "ana@example.com",
                phone = "912345678",
                organization = "Fundación",
                type = CollaborationType.VOLUNTARIADO_SALUD,
                message = "Quiero apoyar operativos",
                isContacted = false
            )
        )

        repository.replaceCachedRegistrations(registrations)

        assertEquals(registrations, repository.getCachedRegistrations())
    }

    @Test
    fun `deletes a cached registration by id`() = runBlocking {
        val dao = FakeRegistrationDao()
        val repository = RegistrationRepository(dao)
        repository.replaceCachedRegistrations(
            listOf(
                InterestRegistration(id = 1L, fullName = "Ana"),
                InterestRegistration(id = 2L, fullName = "Luis")
            )
        )

        repository.deleteCachedRegistration(1L)

        assertEquals(listOf(2L), repository.getCachedRegistrations().map { it.id })
        assertTrue(dao.rows.none { it.id == 1L })
    }

    @Test
    fun `returns empty outcome when local cache is empty`() = runBlocking {
        val repository = RegistrationRepository(FakeRegistrationDao())

        assertTrue(repository.getCachedOutcome() is AppOutcome.Empty)
    }

    private class FakeRegistrationDao : RegistrationDao {
        val rows = mutableListOf<RegistrationEntity>()

        override suspend fun getAll(): List<RegistrationEntity> = rows.toList()

        override suspend fun replaceAll(registrations: List<RegistrationEntity>) {
            rows.clear()
            rows.addAll(registrations)
        }

        override suspend fun clear() {
            rows.clear()
        }

        override suspend fun deleteById(id: Long) {
            rows.removeAll { it.id == id }
        }
    }
}
