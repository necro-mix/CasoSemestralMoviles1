package com.example.casosemestral.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import com.example.casosemestral.data.CollaborationType
import com.example.casosemestral.data.CorpalivRepository
import com.example.casosemestral.data.InterestRegistration
import com.example.casosemestral.data.Product
import com.example.casosemestral.data.Program
import com.example.casosemestral.data.SuccessStory
import com.example.casosemestral.data.UserRole
import com.example.casosemestral.network.ActualizarContactadoRequest
import com.example.casosemestral.network.AuthTokenRequest
import com.example.casosemestral.network.RegistroInteresDto
import com.example.casosemestral.network.RegistroRequest
import com.example.casosemestral.network.RetrofitClient
import com.example.casosemestral.network.SessionManager
import com.example.casosemestral.util.CrashLogger
import com.example.casosemestral.util.SessionPreferences
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistrationFieldErrors(
    val usernameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val generalError: String? = null
)

data class CorpalivUiState(
    val selectedTab: Int = 0,
    val selectedCatalogCategory: String = "Todos",
    val formState: InterestRegistration = InterestRegistration(),
    val isFormSubmitting: Boolean = false,
    val isFormSubmittedSuccessfully: Boolean = false,
    val formErrorMessage: String? = null,
    val selectedProductForInquiry: Product? = null,
    val selectedProgramForInquiry: Program? = null,
    val isLoggedIn: Boolean = false,
    val currentUserRole: UserRole = UserRole.GUEST,
    val userProfileName: String = "Invitado",
    val userProfileUrl: String? = null,
    val receivedRegistrations: List<InterestRegistration> = emptyList(),
    val products: List<Product> = CorpalivRepository.products,
    val programs: List<Program> = CorpalivRepository.programs,
    val successStories: List<SuccessStory> = CorpalivRepository.successStories,
    val authErrorMessage: String? = null,
    val registrationFieldErrors: RegistrationFieldErrors = RegistrationFieldErrors()
)

class CorpalivViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CorpalivUiState())
    val uiState: StateFlow<CorpalivUiState> = _uiState.asStateFlow()

    init {
        val savedSession = SessionPreferences.restoreSession(getApplication())
        if (savedSession != null) {
            _uiState.update {
                it.copy(
                    isLoggedIn = true,
                    currentUserRole = savedSession.role,
                    userProfileName = savedSession.name,
                    userProfileUrl = savedSession.url
                )
            }
        }
        cargarDatosDesdeAPI()
    }

    fun cargarDatosDesdeAPI() {
        cargarProductosAPI()
        cargarProgramasAPI()
        cargarHistoriasAPI()
        if (SessionManager.authToken != null && _uiState.value.currentUserRole == UserRole.ADMIN_TEAM) {
            cargarRegistros()
        }
    }

    fun cargarProductosAPI() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.getProductos()
                if (response.isSuccessful && response.body() != null) {
                    val apiProducts = response.body()!!.map { dto ->
                        Product(
                            id = dto.id,
                            name = dto.nombre,
                            price = dto.precio,
                            category = dto.categoria,
                            description = dto.descripcion,
                            impactNote = dto.notaImpacto,
                            isPopular = dto.esPopular
                        )
                    }
                    if (apiProducts.isNotEmpty()) {
                        _uiState.update { it.copy(products = apiProducts) }
                    }
                }
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_cargarProductosAPI")
            }
        }
    }

    fun cargarProgramasAPI() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.getProgramas()
                if (response.isSuccessful && response.body() != null) {
                    val apiPrograms = response.body()!!.map { dto ->
                        Program(
                            id = dto.id,
                            title = dto.titulo,
                            category = dto.categoria,
                            description = dto.descripcion,
                            targetAudience = dto.publicoObjetivo,
                            duration = dto.duracion,
                            badge = dto.insignia
                        )
                    }
                    if (apiPrograms.isNotEmpty()) {
                        _uiState.update { it.copy(programs = apiPrograms) }
                    }
                }
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_cargarProgramasAPI")
            }
        }
    }

    fun cargarHistoriasAPI() {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.getHistoriasExito()
                if (response.isSuccessful && response.body() != null) {
                    val apiStories = response.body()!!.map { dto ->
                        SuccessStory(
                            id = dto.id,
                            title = dto.titulo,
                            protagonist = dto.protagonista,
                            quote = dto.cita,
                            storyText = dto.textoHistoria,
                            impactBadge = dto.insigniaImpacto,
                            year = dto.anio
                        )
                    }
                    if (apiStories.isNotEmpty()) {
                        _uiState.update { it.copy(successStories = apiStories) }
                    }
                }
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_cargarHistoriasAPI")
            }
        }
    }

    fun cargarRegistros() {
        if (SessionManager.authToken.isNullOrBlank() || _uiState.value.currentUserRole != UserRole.ADMIN_TEAM) {
            return
        }
        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.getRegistrosInteres()
                if (response.isSuccessful && response.body() != null) {
                    val apiList = response.body()!!.map { dto ->
                        val tipoEnum = try {
                            CollaborationType.valueOf(dto.tipoColaboracion)
                        } catch (_: Throwable) {
                            CollaborationType.DONACION_TRATAMIENTO
                        }
                        InterestRegistration(
                            id = dto.id ?: 0L,
                            fullName = dto.nombreCompleto,
                            email = dto.email,
                            phone = dto.telefono ?: "",
                            organization = dto.organizacion ?: "",
                            type = tipoEnum,
                            message = dto.mensaje ?: "",
                            isContacted = dto.contactado
                        )
                    }
                    _uiState.update { it.copy(receivedRegistrations = apiList) }
                }
            } catch (_: Throwable) {
                // Petición no autorizada o error de red silencioso para no generar excepciones en consola
            }
        }
    }

    fun selectTab(tabIndex: Int) {
        try {
            _uiState.update { it.copy(selectedTab = tabIndex) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_selectTab")
        }
    }

    fun setCatalogCategory(category: String) {
        try {
            _uiState.update { it.copy(selectedCatalogCategory = category) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_setCatalogCategory")
        }
    }

    fun updateFormName(name: String) {
        try {
            _uiState.update { it.copy(formState = it.formState.copy(fullName = name)) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_updateFormName")
        }
    }

    fun updateFormEmail(email: String) {
        try {
            _uiState.update { it.copy(formState = it.formState.copy(email = email)) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_updateFormEmail")
        }
    }

    fun updateFormPhone(phone: String) {
        try {
            _uiState.update { it.copy(formState = it.formState.copy(phone = phone)) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_updateFormPhone")
        }
    }

    fun updateFormOrganization(org: String) {
        try {
            _uiState.update { it.copy(formState = it.formState.copy(organization = org)) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_updateFormOrganization")
        }
    }

    fun updateFormType(type: CollaborationType) {
        try {
            _uiState.update { it.copy(formState = it.formState.copy(type = type)) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_updateFormType")
        }
    }

    fun updateFormMessage(msg: String) {
        try {
            _uiState.update { it.copy(formState = it.formState.copy(message = msg)) }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_updateFormMessage")
        }
    }

    fun initiateProductInquiry(product: Product) {
        try {
            _uiState.update {
                it.copy(
                    selectedProductForInquiry = product,
                    formState = it.formState.copy(
                        type = CollaborationType.DONACION_EQUIPAMIENTO,
                        message = "Hola, deseo aportar / apadrinar la donación médica '${product.name}'."
                    ),
                    selectedTab = 3
                )
            }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_initiateProductInquiry")
        }
    }

    fun initiateProgramInquiry(program: Program) {
        try {
            _uiState.update {
                it.copy(
                    selectedProgramForInquiry = program,
                    formState = it.formState.copy(
                        type = CollaborationType.DONACION_TRATAMIENTO,
                        message = "Deseo recibir información para colaborar con el '${program.title}'."
                    ),
                    selectedTab = 3
                )
            }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_initiateProgramInquiry")
        }
    }

    fun submitInterestRegistration() {
        val state = _uiState.value.formState
        if (state.fullName.isBlank() || state.email.isBlank()) {
            _uiState.update { it.copy(formErrorMessage = "Por favor completa tu nombre y correo electrónico.") }
            return
        }

        _uiState.update { it.copy(isFormSubmitting = true, formErrorMessage = null) }

        // Enviar públicamente a la API REST (POST /api/v1/registros-interes/)
        viewModelScope.launch {
            try {
                val dto = RegistroInteresDto(
                    nombreCompleto = state.fullName,
                    email = state.email,
                    telefono = state.phone.ifBlank { null },
                    organizacion = state.organization.ifBlank { null },
                    tipoColaboracion = state.type.name,
                    mensaje = state.message.ifBlank { null }
                )
                val response = RetrofitClient.apiService.crearRegistroInteres(dto)
                if (response.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isFormSubmitting = false,
                            isFormSubmittedSuccessfully = true,
                            formErrorMessage = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isFormSubmitting = false,
                            formErrorMessage = "Error al enviar la solicitud a la API (${response.code()})."
                        )
                    }
                }
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_submitInterestRegistration_API")
                _uiState.update {
                    it.copy(
                        isFormSubmitting = false,
                        formErrorMessage = "No se pudo conectar con el servidor: ${t.localizedMessage}"
                    )
                }
            } finally {
                if (_uiState.value.currentUserRole == UserRole.ADMIN_TEAM) {
                    cargarRegistros()
                }
            }
        }
    }

    fun resetFormSubmission() {
        try {
            _uiState.update {
                it.copy(
                    isFormSubmittedSuccessfully = false,
                    formState = InterestRegistration(),
                    selectedProductForInquiry = null,
                    selectedProgramForInquiry = null
                )
            }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_resetFormSubmission")
        }
    }

    fun markAsContacted(registrationId: Long) {
        viewModelScope.launch {
            try {
                RetrofitClient.apiService.actualizarRegistroInteres(
                    id = registrationId,
                    request = ActualizarContactadoRequest(contactado = true)
                )
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_markAsContacted_API")
            } finally {
                cargarRegistros()
            }
        }
    }

    fun eliminarRegistroInteres(registrationId: Long) {
        viewModelScope.launch {
            try {
                RetrofitClient.apiService.eliminarRegistroInteres(registrationId)
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_eliminarRegistroInteres_API")
            } finally {
                cargarRegistros()
            }
        }
    }

    private fun parseRegistrationErrors(errorBodyString: String?): RegistrationFieldErrors {
        if (errorBodyString.isNullOrBlank()) {
            return RegistrationFieldErrors(generalError = "Error al procesar el registro en el servidor.")
        }
        return try {
            val gson = Gson()
            val map = gson.fromJson(errorBodyString, Map::class.java) as? Map<*, *>
            if (map != null) {
                fun getMsg(key: String): String? {
                    val raw = map[key] ?: return null
                    val str = if (raw is List<*>) raw.joinToString(", ") else raw.toString()
                    return str
                        .replace("A user with that username already exists.", "Ya existe un usuario registrado con este nombre de usuario.")
                        .replace("Enter a valid email address.", "Ingresa una dirección de correo válida (ej: persona@dominio.com).")
                        .replace("This password is too short. It must contain at least 8 characters.", "La contraseña debe tener al menos 8 caracteres.")
                        .replace("This password is too short.", "La contraseña debe tener al menos 8 caracteres.")
                        .replace("This password is too common.", "La contraseña es demasiado común, elige una más segura.")
                        .replace("The password is too similar to the username.", "La contraseña es muy parecida al nombre de usuario.")
                        .replace("This field is required.", "Este campo es obligatorio.")
                }

                RegistrationFieldErrors(
                    usernameError = getMsg("username"),
                    emailError = getMsg("email"),
                    passwordError = getMsg("password"),
                    generalError = getMsg("non_field_errors") ?: getMsg("detail")
                )
            } else {
                RegistrationFieldErrors(generalError = "Respuesta del servidor no válida.")
            }
        } catch (_: Throwable) {
            RegistrationFieldErrors(generalError = "Error al interpretar la respuesta del servidor.")
        }
    }

    fun registrarNuevoUsuario(
        username: String,
        email: String,
        clave: String,
        nombre: String = ""
    ): Boolean {
        // Limpiar errores previos
        _uiState.update { it.copy(registrationFieldErrors = RegistrationFieldErrors(), authErrorMessage = null) }

        var usernameErr: String? = null
        var emailErr: String? = null
        var passwordErr: String? = null

        if (username.isBlank()) {
            usernameErr = "El nombre de usuario es obligatorio."
        }
        if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailErr = "Ingresa un correo electrónico válido (ej: persona@dominio.com)."
        }
        if (clave.length < 8) {
            passwordErr = "La contraseña debe tener al menos 8 caracteres."
        }

        if (usernameErr != null || emailErr != null || passwordErr != null) {
            _uiState.update {
                it.copy(
                    registrationFieldErrors = RegistrationFieldErrors(
                        usernameError = usernameErr,
                        emailError = emailErr,
                        passwordError = passwordErr
                    )
                )
            }
            return false
        }

        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.registrarCuenta(
                    RegistroRequest(
                        username = username.trim(),
                        email = email.trim(),
                        password = clave.trim(),
                        firstName = nombre.trim(),
                        lastName = ""
                    )
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    SessionManager.authToken = body.token
                    val usuario = body.usuario
                    val userRole = if (usuario.rol == "ADMIN_TEAM" || usuario.rol == "ADMIN" || usuario.rol == "STAFF") UserRole.ADMIN_TEAM else UserRole.DONOR
                    val nombreMostrar = "${usuario.firstName ?: ""} ${usuario.lastName ?: ""}".trim().ifBlank { usuario.username }
                    val profileUrl = usuario.fotoPerfilUrl ?: if (userRole == UserRole.ADMIN_TEAM) "https://picsum.photos/201" else "https://picsum.photos/200"

                    SessionPreferences.saveSession(getApplication(), body.token, userRole, nombreMostrar, profileUrl)

                    _uiState.update {
                        it.copy(
                            isLoggedIn = true,
                            currentUserRole = userRole,
                            userProfileName = nombreMostrar,
                            userProfileUrl = profileUrl,
                            authErrorMessage = null,
                            registrationFieldErrors = RegistrationFieldErrors()
                        )
                    }
                    if (userRole == UserRole.ADMIN_TEAM) {
                        cargarRegistros()
                    }
                } else if (response.code() == 400) {
                    val errBody = response.errorBody()?.string()
                    val fieldErrors = parseRegistrationErrors(errBody)
                    _uiState.update {
                        it.copy(
                            registrationFieldErrors = fieldErrors,
                            authErrorMessage = fieldErrors.generalError
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            registrationFieldErrors = RegistrationFieldErrors(
                                generalError = "El servidor devolvió un error (Código ${response.code()})."
                            )
                        )
                    }
                }
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_registrarNuevoUsuario_API")
                _uiState.update {
                    it.copy(
                        registrationFieldErrors = RegistrationFieldErrors(
                            generalError = "No se pudo conectar con el servidor (http://192.168.1.94:8000/api/v1/)."
                        )
                    )
                }
            }
        }
        return true
    }

    fun autenticarUsuario(emailOrUsername: String, clave: String): Boolean {
        if (emailOrUsername.isBlank() || clave.isBlank()) {
            _uiState.update { it.copy(authErrorMessage = "Ingresa usuario y contraseña.") }
            return false
        }

        viewModelScope.launch {
            try {
                // 1. POST /api/v1/auth/token/
                val tokenResponse = RetrofitClient.apiService.obtenerToken(
                    AuthTokenRequest(username = emailOrUsername.trim(), password = clave.trim())
                )

                if (tokenResponse.isSuccessful && tokenResponse.body() != null) {
                    val token = tokenResponse.body()!!.token
                    SessionManager.authToken = token

                    // 2. GET /api/v1/auth/yo/
                    val perfilResponse = RetrofitClient.apiService.getPerfilAutenticado()
                    if (perfilResponse.isSuccessful && perfilResponse.body() != null) {
                        val usuario = perfilResponse.body()!!
                        val userRole = if (usuario.rol == "ADMIN_TEAM" || usuario.rol == "ADMIN" || usuario.rol == "STAFF") UserRole.ADMIN_TEAM else UserRole.DONOR
                        val nombreCompleto = "${usuario.firstName ?: ""} ${usuario.lastName ?: ""}".trim().ifBlank { usuario.username }
                        val profileUrl = usuario.fotoPerfilUrl ?: if (userRole == UserRole.ADMIN_TEAM) "https://picsum.photos/201" else "https://picsum.photos/200"

                        SessionPreferences.saveSession(getApplication(), token, userRole, nombreCompleto, profileUrl)

                        _uiState.update {
                            it.copy(
                                isLoggedIn = true,
                                currentUserRole = userRole,
                                userProfileName = nombreCompleto,
                                userProfileUrl = profileUrl,
                                authErrorMessage = null,
                                registrationFieldErrors = RegistrationFieldErrors()
                            )
                        }
                        if (userRole == UserRole.ADMIN_TEAM) {
                            cargarRegistros()
                        }
                    }
                } else {
                    val errBody = tokenResponse.errorBody()?.string() ?: ""
                    val mensajeError = when {
                        errBody.contains("non_field_errors") || errBody.contains("Unable to log in") -> "Usuario o contraseña incorrectos."
                        errBody.contains("username") -> "Nombre de usuario requerido."
                        else -> "Credenciales incorrectas o usuario no encontrado."
                    }
                    _uiState.update { it.copy(authErrorMessage = mensajeError) }
                }
            } catch (t: Throwable) {
                CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_autenticarUsuario_API")
                _uiState.update { it.copy(authErrorMessage = "Error de conexión con el servidor (192.168.1.94:8000).") }
            }
        }
        return true
    }

    fun clearAuthErrorMessage() {
        try {
            _uiState.update {
                it.copy(
                    authErrorMessage = null,
                    registrationFieldErrors = RegistrationFieldErrors()
                )
            }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_clearAuthErrorMessage")
        }
    }

    fun updateProfileImage(newUrlOrUri: String) {
        try {
            _uiState.update { it.copy(userProfileUrl = newUrlOrUri) }

            if (newUrlOrUri.startsWith("file://") || newUrlOrUri.startsWith("content://") || newUrlOrUri.contains("/")) {
                viewModelScope.launch {
                    try {
                        val part = uriToMultipartPart(getApplication(), newUrlOrUri, "foto_perfil")
                        if (part != null) {
                            val response = RetrofitClient.apiService.actualizarFotoPerfil(part)
                            if (response.isSuccessful && response.body() != null) {
                                val usuario = response.body()!!
                                val updatedUrl = usuario.fotoPerfilUrl ?: newUrlOrUri
                                _uiState.update { it.copy(userProfileUrl = updatedUrl) }
                                SessionPreferences.saveSession(
                                    getApplication(),
                                    SessionManager.authToken ?: "",
                                    _uiState.value.currentUserRole,
                                    _uiState.value.userProfileName,
                                    updatedUrl
                                )
                            }
                        }
                    } catch (t: Throwable) {
                        CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_actualizarFotoPerfil_API")
                    }
                }
            }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_updateProfileImage")
        }
    }

    private fun uriToMultipartPart(context: Context, uriString: String, paramName: String = "foto_perfil"): MultipartBody.Part? {
        return try {
            val uri = Uri.parse(uriString)
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val file = File(context.cacheDir, "upload_profile_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { output ->
                inputStream.copyTo(output)
            }
            val requestBody = file.asRequestBody("image/*".toMediaTypeOrNull())
            MultipartBody.Part.createFormData(paramName, file.name, requestBody)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun logout() {
        try {
            SessionPreferences.clearSession(getApplication())
            _uiState.update {
                it.copy(
                    isLoggedIn = false,
                    currentUserRole = UserRole.GUEST,
                    userProfileName = "Invitado",
                    userProfileUrl = null,
                    authErrorMessage = null,
                    registrationFieldErrors = RegistrationFieldErrors(),
                    receivedRegistrations = emptyList()
                )
            }
        } catch (t: Throwable) {
            CrashLogger.saveCrashLog(getApplication(), t, "ViewModel_logout")
        }
    }
}
