package com.example.casosemestral.data

/**
 * Privilegios de un rol. Cada rol es una subclase que redefine solo lo que lo hace distinto,
 * así las pantallas preguntan "¿puede hacer esto?" en vez de comparar roles (polimorfismo).
 */
abstract class AccessProfile(val role: UserRole) {

    /** Texto que aparece bajo el título de la app. */
    abstract val headerLabel: String

    /** Tipos de colaboración que el rol puede enviar desde el formulario. */
    open val allowedTypes: List<CollaborationType> = listOf(
        CollaborationType.DONACION_TRATAMIENTO,
        CollaborationType.DONACION_EQUIPAMIENTO,
        CollaborationType.VOLUNTARIADO_SALUD
    )

    /** Tipos de solicitudes que el rol puede ver en Gestión. Vacío = sin acceso a esa pestaña. */
    open val visibleRequestTypes: List<CollaborationType> = emptyList()

    open val canSeeContactData: Boolean = false
    open val canMarkAsContacted: Boolean = false
    open val canDeleteRequests: Boolean = false

    val canOpenManagement: Boolean
        get() = visibleRequestTypes.isNotEmpty()

    fun filterRequests(requests: List<InterestRegistration>): List<InterestRegistration> =
        requests.filter { it.type in visibleRequestTypes }

    companion object {
        fun forRole(role: UserRole): AccessProfile = when (role) {
            UserRole.GUEST -> GuestAccess
            UserRole.DONOR -> DonorAccess
            UserRole.VOLUNTEER -> VolunteerAccess
            UserRole.MEDICAL_PROFESSIONAL -> MedicalAccess
            UserRole.ADMIN_TEAM -> AdminAccess
        }
    }
}

/** Invitado: puede donar o postular como voluntario, sin cuenta. */
object GuestAccess : AccessProfile(UserRole.GUEST) {
    override val headerLabel = "Donaciones Médicas & Ayuda Social"
}

/** Donante / empresa: además puede proponer alianzas corporativas. */
object DonorAccess : AccessProfile(UserRole.DONOR) {
    override val headerLabel = "Espacio Donantes y Empresas"
    override val allowedTypes = CollaborationType.entries.toList()
}

/** Voluntario: consulta las postulaciones de voluntariado, sin datos de contacto ni acciones. */
object VolunteerAccess : AccessProfile(UserRole.VOLUNTEER) {
    override val headerLabel = "Espacio Voluntariado"
    override val visibleRequestTypes = listOf(CollaborationType.VOLUNTARIADO_SALUD)
}

/** Profesional médico: atiende las solicitudes de salud, pero no puede eliminarlas. */
object MedicalAccess : AccessProfile(UserRole.MEDICAL_PROFESSIONAL) {
    override val headerLabel = "Espacio Profesional Médico"
    override val visibleRequestTypes = listOf(
        CollaborationType.DONACION_TRATAMIENTO,
        CollaborationType.DONACION_EQUIPAMIENTO,
        CollaborationType.VOLUNTARIADO_SALUD
    )
    override val canSeeContactData = true
    override val canMarkAsContacted = true
}

/** Equipo de vinculación: control total, incluidas las alianzas y la eliminación. */
object AdminAccess : AccessProfile(UserRole.ADMIN_TEAM) {
    override val headerLabel = "Modo Admin: Equipo de Vinculación"
    override val allowedTypes = CollaborationType.entries.toList()
    override val visibleRequestTypes = CollaborationType.entries.toList()
    override val canSeeContactData = true
    override val canMarkAsContacted = true
    override val canDeleteRequests = true
}
