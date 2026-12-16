package com.example.casosemestral

import com.example.casosemestral.data.AccessProfile
import com.example.casosemestral.data.CollaborationType
import com.example.casosemestral.data.InterestRegistration
import com.example.casosemestral.data.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifica que cada rol tenga privilegios distintos. */
class AccessProfileTest {

    private val solicitudes = CollaborationType.entries.map { InterestRegistration(type = it) }

    @Test
    fun cadaRolRecibeSuPropioPerfil() {
        UserRole.entries.forEach { role -> assertEquals(role, AccessProfile.forRole(role).role) }
        assertEquals(5, UserRole.entries.map { AccessProfile.forRole(it).headerLabel }.toSet().size)
    }

    @Test
    fun soloDonanteYAdminPuedenProponerAlianzas() {
        val roles = UserRole.entries.filter {
            CollaborationType.ALIANZA_EMPRESA_SALUD in AccessProfile.forRole(it).allowedTypes
        }
        assertEquals(listOf(UserRole.DONOR, UserRole.ADMIN_TEAM), roles)
    }

    @Test
    fun invitadoYDonanteNoVenSolicitudes() {
        listOf(UserRole.GUEST, UserRole.DONOR).forEach { role ->
            val access = AccessProfile.forRole(role)
            assertFalse(access.canOpenManagement)
            assertTrue(access.filterRequests(solicitudes).isEmpty())
        }
    }

    @Test
    fun voluntarioSoloConsulta() {
        val access = AccessProfile.forRole(UserRole.VOLUNTEER)
        assertEquals(CollaborationType.VOLUNTARIADO_SALUD, access.filterRequests(solicitudes).single().type)
        assertFalse(access.canSeeContactData)
        assertFalse(access.canMarkAsContacted)
        assertFalse(access.canDeleteRequests)
    }

    @Test
    fun medicoAtiendePeroNoElimina() {
        val access = AccessProfile.forRole(UserRole.MEDICAL_PROFESSIONAL)
        assertEquals(3, access.filterRequests(solicitudes).size)
        assertTrue(access.canSeeContactData)
        assertTrue(access.canMarkAsContacted)
        assertFalse(access.canDeleteRequests)
    }

    @Test
    fun adminTieneControlTotal() {
        val access = AccessProfile.forRole(UserRole.ADMIN_TEAM)
        assertEquals(solicitudes, access.filterRequests(solicitudes))
        assertTrue(access.canDeleteRequests)
    }

    @Test
    fun rolDesconocidoDelServidorQuedaComoDonante() {
        assertEquals(UserRole.DONOR, UserRole.fromApi("OTRO"))
        assertEquals(UserRole.DONOR, UserRole.fromApi(null))
    }
}
