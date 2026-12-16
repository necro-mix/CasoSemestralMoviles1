package com.example.casosemestral.repository

import com.example.casosemestral.data.UserAccount
import com.example.casosemestral.data.UserRole
import com.example.casosemestral.network.ActualizarPerfilRequest
import com.example.casosemestral.network.AuthTokenRequest
import com.example.casosemestral.network.DjangoApiService
import com.example.casosemestral.network.PasswordResetRequest
import com.example.casosemestral.network.RegistroRequest
import com.example.casosemestral.network.UsuarioDto
import okhttp3.MultipartBody

/** Cuenta del usuario: inicio de sesión, registro, recuperación de clave y perfil. */
class AuthRepository(
    private val api: DjangoApiService,
    onError: (Throwable, String) -> Unit
) : BaseRepository(onError) {

    override val name = "AuthRepository"

    /** Entrega el token de la sesión. */
    suspend fun login(username: String, password: String): ApiResult<String> =
        request("login", { api.obtenerToken(AuthTokenRequest(username, password)) }) { it.token }

    /** Crea la cuenta y entrega el token junto con los datos del usuario. */
    suspend fun register(
        username: String,
        email: String,
        password: String,
        firstName: String
    ): ApiResult<Pair<String, UserAccount>> {
        val body = RegistroRequest(username = username, email = email, password = password, firstName = firstName)
        return request("registro", { api.registrarCuenta(body) }) { it.token to toModel(it.usuario) }
    }

    suspend fun recoverPassword(email: String): ApiResult<Unit> =
        requestWithoutBody("recuperarClave") { api.solicitarRecuperacionClave(PasswordResetRequest(email)) }

    suspend fun getProfile(): ApiResult<UserAccount> =
        request("perfil", { api.getPerfilAutenticado() }) { toModel(it) }

    suspend fun updateProfile(firstName: String, lastName: String, email: String): ApiResult<UserAccount> =
        request("actualizarPerfil", { api.actualizarPerfil(ActualizarPerfilRequest(firstName, lastName, email)) }) {
            toModel(it)
        }

    suspend fun updatePhoto(photo: MultipartBody.Part): ApiResult<UserAccount> =
        request("actualizarFoto", { api.actualizarFotoPerfil(photo) }) { toModel(it) }

    private fun toModel(dto: UsuarioDto): UserAccount {
        val role = UserRole.fromApi(dto.rol)
        val defaultPhoto = if (role == UserRole.ADMIN_TEAM) "https://picsum.photos/201" else "https://picsum.photos/200"
        return UserAccount(
            username = dto.username,
            firstName = dto.firstName.orEmpty(),
            lastName = dto.lastName.orEmpty(),
            email = dto.email.orEmpty(),
            role = role,
            photoUrl = dto.fotoPerfilUrl ?: defaultPhoto
        )
    }
}
