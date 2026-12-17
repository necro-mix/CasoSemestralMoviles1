package com.example.casosemestral.domain

import com.example.casosemestral.data.InterestRegistration

private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

data class InterestFormErrors(
    val fullName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val message: String? = null,
    val acceptance: String? = null
) {
    val hasErrors: Boolean
        get() = fullName != null || email != null || phone != null ||
            message != null || acceptance != null
}

data class AccountFormErrors(
    val username: String? = null,
    val email: String? = null,
    val password: String? = null,
    val confirmation: String? = null,
    val name: String? = null
) {
    val hasErrors: Boolean
        get() = username != null || email != null || password != null ||
            confirmation != null || name != null
}

object FormValidator {
    fun validateInterest(registration: InterestRegistration): InterestFormErrors {
        val phone = registration.phone.trim()
        return InterestFormErrors(
            fullName = "Ingresa tu nombre completo.".takeIf {
                registration.fullName.trim().length < 3
            },
            email = "Ingresa un correo válido.".takeIf {
                !emailRegex.matches(registration.email.trim())
            },
            phone = "El teléfono debe tener entre 8 y 15 dígitos.".takeIf {
                phone.isNotEmpty() && phone.length !in 8..15
            },
            message = "Describe tu colaboración en al menos 10 caracteres.".takeIf {
                registration.message.trim().length < 10
            },
            acceptance = "Autoriza el contacto para continuar.".takeIf {
                !registration.acceptedContact
            }
        )
    }

    fun validateAccount(
        username: String,
        email: String,
        password: String,
        confirmation: String,
        name: String
    ): AccountFormErrors {
        val normalizedUsername = username.trim()
        val normalizedEmail = email.trim()
        return AccountFormErrors(
            username = "El usuario debe tener al menos 3 caracteres.".takeIf {
                normalizedUsername.length < 3
            },
            email = "Ingresa un correo válido.".takeIf {
                !emailRegex.matches(normalizedEmail)
            },
            password = "La contraseña debe tener al menos 8 caracteres.".takeIf {
                password.length < 8
            },
            confirmation = "Las contraseñas no coinciden.".takeIf {
                password != confirmation
            },
            name = "Ingresa tu nombre completo.".takeIf {
                name.trim().length < 3
            }
        )
    }
}
