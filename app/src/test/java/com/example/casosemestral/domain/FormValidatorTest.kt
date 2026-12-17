package com.example.casosemestral.domain

import com.example.casosemestral.data.InterestRegistration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormValidatorTest {
    @Test
    fun `interest registration rejects invalid fields`() {
        val errors = FormValidator.validateInterest(
            InterestRegistration(
                fullName = "A",
                email = "correo-invalido",
                phone = "123",
                message = "Corto",
                acceptedContact = false
            )
        )

        assertTrue(errors.hasErrors)
        assertNotNull(errors.fullName)
        assertNotNull(errors.email)
        assertNotNull(errors.phone)
        assertNotNull(errors.message)
        assertNotNull(errors.acceptance)
    }

    @Test
    fun `interest registration accepts valid fields`() {
        val errors = FormValidator.validateInterest(
            InterestRegistration(
                fullName = "Ana Pérez",
                email = "ana@example.com",
                phone = "+56912345678",
                message = "Quiero colaborar con un tratamiento.",
                acceptedContact = true
            )
        )

        assertFalse(errors.hasErrors)
    }

    @Test
    fun `account registration rejects mismatched password and invalid email`() {
        val errors = FormValidator.validateAccount(
            username = "ana",
            email = "ana@",
            password = "segura123",
            confirmation = "otra123",
            name = "Ana Pérez"
        )

        assertTrue(errors.hasErrors)
        assertNotNull(errors.email)
        assertNotNull(errors.confirmation)
    }

    @Test
    fun `account registration accepts valid fields`() {
        val errors = FormValidator.validateAccount(
            username = "ana.perez",
            email = "ana@example.com",
            password = "segura123",
            confirmation = "segura123",
            name = "Ana Pérez"
        )

        assertFalse(errors.hasErrors)
    }
}
