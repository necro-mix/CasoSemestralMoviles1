package com.example.casosemestral.repository

import com.example.casosemestral.data.CollaborationType
import com.example.casosemestral.data.InterestRegistration
import com.example.casosemestral.network.ActualizarContactadoRequest
import com.example.casosemestral.network.DjangoApiService
import com.example.casosemestral.network.RegistroInteresDto

/** CRUD de los registros de interés (donaciones, voluntariado y alianzas). */
class RegistrationRepository(
    private val api: DjangoApiService,
    onError: (Throwable, String) -> Unit
) : BaseRepository(onError) {

    override val name = "RegistrationRepository"

    suspend fun create(registration: InterestRegistration): ApiResult<Unit> =
        requestWithoutBody("crear") { api.crearRegistroInteres(toDto(registration)) }

    suspend fun getAll(): ApiResult<List<InterestRegistration>> =
        request("listar", { api.getRegistrosInteres() }) { items -> items.map { toModel(it) } }

    suspend fun markAsContacted(id: Long): ApiResult<Unit> =
        requestWithoutBody("marcarContactado") {
            api.actualizarRegistroInteres(id, ActualizarContactadoRequest(contactado = true))
        }

    suspend fun delete(id: Long): ApiResult<Unit> =
        requestWithoutBody("eliminar") { api.eliminarRegistroInteres(id) }

    private fun toDto(registration: InterestRegistration) = RegistroInteresDto(
        nombreCompleto = registration.fullName,
        email = registration.email.trim(),
        telefono = registration.phone.ifBlank { null },
        organizacion = registration.organization.ifBlank { null },
        tipoColaboracion = registration.type.name,
        mensaje = registration.message.ifBlank { null }
    )

    private fun toModel(dto: RegistroInteresDto) = InterestRegistration(
        id = dto.id ?: 0L,
        fullName = dto.nombreCompleto,
        email = dto.email,
        phone = dto.telefono.orEmpty(),
        organization = dto.organizacion.orEmpty(),
        type = CollaborationType.entries.find { it.name == dto.tipoColaboracion }
            ?: CollaborationType.DONACION_TRATAMIENTO,
        message = dto.mensaje.orEmpty(),
        isContacted = dto.contactado
    )
}
