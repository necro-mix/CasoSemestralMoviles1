package com.example.casosemestral.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.casosemestral.data.AccessProfile
import com.example.casosemestral.data.CatalogoLocal
import com.example.casosemestral.data.CollaborationType
import com.example.casosemestral.data.ExchangeRates
import com.example.casosemestral.data.InterestRegistration
import com.example.casosemestral.data.LocalDraftStore
import com.example.casosemestral.data.Product
import com.example.casosemestral.data.Program
import com.example.casosemestral.data.SuccessStory
import com.example.casosemestral.data.UserAccount
import com.example.casosemestral.data.UserRole
import com.example.casosemestral.network.RetrofitClient
import com.example.casosemestral.network.SessionManager
import com.example.casosemestral.repository.ApiResult
import com.example.casosemestral.repository.AuthRepository
import com.example.casosemestral.repository.CatalogRepository
import com.example.casosemestral.repository.ExchangeRateRepository
import com.example.casosemestral.repository.ProductRepository
import com.example.casosemestral.repository.ProgramRepository
import com.example.casosemestral.repository.RegistrationRepository
import com.example.casosemestral.repository.StoryRepository
import com.example.casosemestral.util.CrashLogger
import com.example.casosemestral.util.SessionPreferences
import com.google.gson.Gson
import com.google.gson.JsonParseException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File

data class RegistrationFieldErrors(
    val usernameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val generalError: String? = null
)

/** Errores por campo del formulario de registro de interés. */
data class InterestFieldErrors(
    val nameError: String? = null,
    val emailError: String? = null,
    val phoneError: String? = null
)

/** Errores por campo del formulario de edición de perfil. */
data class ProfileFieldErrors(
    val firstNameError: String? = null,
    val emailError: String? = null,
    val generalError: String? = null
)

data class CorpalivUiState(
    val selectedTab: Int = 0,
    val selectedCatalogCategory: String = "Todos",
    val formState: InterestRegistration = InterestRegistration(),
    val isFormSubmitting: Boolean = false,
    val isFormSubmittedSuccessfully: Boolean = false,
    val formErrorMessage: String? = null,
    val formFieldErrors: InterestFieldErrors = InterestFieldErrors(),
    val selectedProductForInquiry: Product? = null,
    val selectedProgramForInquiry: Program? = null,
    val isLoggedIn: Boolean = false,
    val currentUserRole: UserRole = UserRole.GUEST,
    val userProfileName: String = "Invitado",
    val userProfileUrl: String? = null,
    /** Datos completos de la cuenta; null mientras no se hayan leído del servidor. */
    val account: UserAccount? = null,
    val isSavingProfile: Boolean = false,
    val profileInfoMessage: String? = null,
    val profileFieldErrors: ProfileFieldErrors = ProfileFieldErrors(),
    val receivedRegistrations: List<InterestRegistration> = emptyList(),
    val managementMessage: String? = null,
    val products: List<Product> = CatalogoLocal.products,
    val programs: List<Program> = CatalogoLocal.programs,
    val successStories: List<SuccessStory> = CatalogoLocal.successStories,
    val authErrorMessage: String? = null,
    val authInfoMessage: String? = null,
    val registrationFieldErrors: RegistrationFieldErrors = RegistrationFieldErrors(),
    val exchangeRates: ExchangeRates? = null,
    val localDraftCount: Int = 0,
    val lastLocalDraftName: String? = null
) {
    /** Privilegios del rol actual. */
    val access: AccessProfile
        get() = AccessProfile.forRole(currentUserRole)
}

class CorpalivViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CorpalivUiState())
    val uiState: StateFlow<CorpalivUiState> = _uiState.asStateFlow()

    private val logError: (Throwable, String) -> Unit = { error, origin ->
        CrashLogger.saveCrashLog(getApplication(), error, origin)
    }

    private val productRepository = ProductRepository(RetrofitClient.apiService, logError)
    private val programRepository = ProgramRepository(RetrofitClient.apiService, logError)
    private val storyRepository = StoryRepository(RetrofitClient.apiService, logError)
    private val registrationRepository = RegistrationRepository(RetrofitClient.apiService, logError)
    private val authRepository = AuthRepository(RetrofitClient.apiService, logError)
    private val exchangeRateRepository = ExchangeRateRepository(RetrofitClient.publicApiService, logError)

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
        cargarRegistroLocal()
    }

    /** Recupera desde DataStore lo guardado en este dispositivo, también después de cerrar la app. */
    private fun cargarRegistroLocal() {
        viewModelScope.launch {
            val count = LocalDraftStore.getDraftCount(getApplication())
            val name = LocalDraftStore.getLastDraftName(getApplication())
            _uiState.update { it.copy(localDraftCount = count, lastLocalDraftName = name) }
        }
    }

    // ---------- Carga de datos ----------

    fun cargarDatosDesdeAPI() {
        cargarProductosAPI()
        cargarProgramasAPI()
        cargarHistoriasAPI()
        if (!SessionManager.authToken.isNullOrBlank()) {
            actualizarSesion()
        }
    }

    fun cargarProductosAPI() = cargarCatalogo(productRepository) { copy(products = it) }

    fun cargarProgramasAPI() = cargarCatalogo(programRepository) { copy(programs = it) }

    fun cargarHistoriasAPI() = cargarCatalogo(storyRepository) { copy(successStories = it) }

    /** Sirve para cualquier catálogo. Si falla o viene vacío, se mantiene lo que ya se mostraba. */
    private fun <M> cargarCatalogo(
        repository: CatalogRepository<*, M>,
        applyItems: CorpalivUiState.(List<M>) -> CorpalivUiState
    ) {
        viewModelScope.launch {
            val result = repository.load()
            if (result is ApiResult.Success && result.data.isNotEmpty()) {
                _uiState.update { it.applyItems(result.data) }
            }
        }
    }

    fun cargarTasasCambio() {
        viewModelScope.launch {
            val result = exchangeRateRepository.load()
            if (result is ApiResult.Success) {
                _uiState.update { it.copy(exchangeRates = result.data) }
            }
        }
    }

    /** Al abrir la app con sesión guardada: confirma con el servidor el rol y los datos de la cuenta. */
    private fun actualizarSesion() {
        viewModelScope.launch {
            val result = authRepository.getProfile()
            if (result is ApiResult.Success) {
                aplicarCuenta(result.data)
            } else if (result is ApiResult.HttpError && result.code == 401) {
                logout()
            }
            cargarRegistros()
        }
    }

    // ---------- Gestión de solicitudes ----------

    fun cargarRegistros() {
        val access = _uiState.value.access
        if (SessionManager.authToken.isNullOrBlank() || !access.canOpenManagement) return

        viewModelScope.launch {
            when (val result = registrationRepository.getAll()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(receivedRegistrations = access.filterRequests(result.data), managementMessage = null)
                }
                is ApiResult.Failure -> _uiState.update { it.copy(managementMessage = result.message) }
            }
        }
    }

    fun markAsContacted(registrationId: Long) {
        if (!_uiState.value.access.canMarkAsContacted) return
        viewModelScope.launch { mostrarResultado(registrationRepository.markAsContacted(registrationId)) }
    }

    fun eliminarRegistroInteres(registrationId: Long) {
        if (!_uiState.value.access.canDeleteRequests) return
        viewModelScope.launch { mostrarResultado(registrationRepository.delete(registrationId)) }
    }

    private fun mostrarResultado(result: ApiResult<Unit>) {
        when (result) {
            is ApiResult.Success -> cargarRegistros()
            is ApiResult.Failure -> _uiState.update { it.copy(managementMessage = result.message) }
        }
    }

    // ---------- Navegación ----------

    fun selectTab(tabIndex: Int) {
        _uiState.update { it.copy(selectedTab = tabIndex) }
    }

    fun setCatalogCategory(category: String) {
        _uiState.update { it.copy(selectedCatalogCategory = category) }
    }

    // ---------- Formulario de registro de interés ----------

    fun updateFormName(name: String) {
        _uiState.update {
            it.copy(formState = it.formState.copy(fullName = name), formFieldErrors = it.formFieldErrors.copy(nameError = null))
        }
    }

    fun updateFormEmail(email: String) {
        _uiState.update {
            it.copy(formState = it.formState.copy(email = email), formFieldErrors = it.formFieldErrors.copy(emailError = null))
        }
    }

    fun updateFormPhone(phone: String) {
        _uiState.update {
            it.copy(formState = it.formState.copy(phone = phone), formFieldErrors = it.formFieldErrors.copy(phoneError = null))
        }
    }

    fun updateFormOrganization(org: String) {
        _uiState.update { it.copy(formState = it.formState.copy(organization = org)) }
    }

    /** Solo acepta los tipos de colaboración permitidos para el rol actual. */
    fun updateFormType(type: CollaborationType) {
        if (type !in _uiState.value.access.allowedTypes) return
        _uiState.update { it.copy(formState = it.formState.copy(type = type)) }
    }

    fun updateFormMessage(msg: String) {
        _uiState.update { it.copy(formState = it.formState.copy(message = msg)) }
    }

    fun initiateProductInquiry(product: Product) {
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
    }

    fun initiateProgramInquiry(program: Program) {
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
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") &&
            email.indexOf("@") > 0 &&
            email.indexOf("@") < email.length - 1 &&
            email.substring(email.indexOf("@") + 1).contains(".")
    }

    /** Reglas del formulario: viven aquí y no en la pantalla, por eso se pueden probar sin interfaz. */
    private fun validateInterestForm(form: InterestRegistration) = InterestFieldErrors(
        nameError = if (form.fullName.isBlank()) "El nombre es obligatorio." else null,
        emailError = when {
            form.email.isBlank() -> "El correo es obligatorio."
            !isValidEmail(form.email.trim()) -> "Ingresa un correo electrónico válido."
            else -> null
        },
        phoneError = if (form.phone.isNotBlank() && form.phone.length !in 8..15) {
            "El teléfono debe tener entre 8 y 15 dígitos."
        } else null
    )

    fun submitInterestRegistration() {
        val form = _uiState.value.formState
        val errors = validateInterestForm(form)
        if (errors != InterestFieldErrors()) {
            val message = if (form.fullName.isBlank() || form.email.isBlank()) {
                "Por favor completa tu nombre y correo electrónico."
            } else {
                "Revisa los campos marcados en rojo."
            }
            _uiState.update { it.copy(formFieldErrors = errors, formErrorMessage = message) }
            return
        }

        _uiState.update {
            it.copy(isFormSubmitting = true, formErrorMessage = null, formFieldErrors = InterestFieldErrors())
        }

        viewModelScope.launch {
            when (val result = registrationRepository.create(form)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isFormSubmitting = false, isFormSubmittedSuccessfully = true) }
                    LocalDraftStore.saveInterestDraft(getApplication(), form)
                    cargarRegistroLocal()
                    cargarRegistros()
                }
                is ApiResult.HttpError -> _uiState.update {
                    it.copy(
                        isFormSubmitting = false,
                        formErrorMessage = "Error al enviar la solicitud a la API (${result.code})."
                    )
                }
                is ApiResult.Failure -> _uiState.update {
                    it.copy(isFormSubmitting = false, formErrorMessage = result.message)
                }
            }
        }
    }

    fun resetFormSubmission() {
        _uiState.update {
            it.copy(
                isFormSubmittedSuccessfully = false,
                formState = InterestRegistration(),
                formFieldErrors = InterestFieldErrors(),
                selectedProductForInquiry = null,
                selectedProgramForInquiry = null
            )
        }
    }

    // ---------- Cuenta: registro e inicio de sesión ----------

    fun registrarNuevoUsuario(
        username: String,
        email: String,
        clave: String,
        nombre: String = "",
        confirmacion: String = clave
    ): Boolean {
        val errors = RegistrationFieldErrors(
            usernameError = if (username.isBlank()) "El nombre de usuario es obligatorio." else null,
            emailError = if (!isValidEmail(email.trim())) {
                "Ingresa un correo electrónico válido (ej: persona@dominio.com)."
            } else null,
            passwordError = if (clave.length < 8) "La contraseña debe tener al menos 8 caracteres." else null,
            confirmPasswordError = if (clave != confirmacion) "Las contraseñas no coinciden." else null
        )
        _uiState.update { it.copy(registrationFieldErrors = errors, authErrorMessage = null, authInfoMessage = null) }
        if (errors != RegistrationFieldErrors()) return false

        viewModelScope.launch {
            val result = authRepository.register(username.trim(), email.trim(), clave.trim(), nombre.trim())
            when (result) {
                is ApiResult.Success -> {
                    val (token, account) = result.data
                    SessionManager.authToken = token
                    aplicarCuenta(account)
                    cargarRegistros()
                }
                is ApiResult.HttpError -> {
                    val fieldErrors = if (result.code == 400) {
                        parseRegistrationErrors(result.body)
                    } else {
                        RegistrationFieldErrors(generalError = "El servidor devolvió un error (Código ${result.code}).")
                    }
                    _uiState.update {
                        it.copy(registrationFieldErrors = fieldErrors, authErrorMessage = fieldErrors.generalError)
                    }
                }
                is ApiResult.Failure -> _uiState.update {
                    it.copy(registrationFieldErrors = RegistrationFieldErrors(generalError = result.message))
                }
            }
        }
        return true
    }

    /** Traduce el JSON de errores de Django a un mensaje por campo. */
    private fun parseRegistrationErrors(errorBody: String): RegistrationFieldErrors {
        val errors = try {
            Gson().fromJson(errorBody, Map::class.java)
        } catch (e: JsonParseException) {
            logError(e, "ViewModel_parseRegistrationErrors")
            null
        } ?: return RegistrationFieldErrors(generalError = "Error al procesar la respuesta del servidor.")

        fun messageFor(key: String): String? {
            val raw = errors[key] ?: return null
            val text = if (raw is List<*>) raw.joinToString(", ") else raw.toString()
            return DJANGO_MESSAGES.fold(text) { message, (english, spanish) -> message.replace(english, spanish) }
        }

        return RegistrationFieldErrors(
            usernameError = messageFor("username"),
            emailError = messageFor("email"),
            passwordError = messageFor("password"),
            generalError = messageFor("non_field_errors") ?: messageFor("detail")
        )
    }

    fun autenticarUsuario(emailOrUsername: String, clave: String): Boolean {
        if (emailOrUsername.isBlank() || clave.isBlank()) {
            _uiState.update { it.copy(authErrorMessage = "Ingresa usuario y contraseña.") }
            return false
        }

        viewModelScope.launch {
            when (val result = authRepository.login(emailOrUsername.trim(), clave.trim())) {
                is ApiResult.Success -> {
                    SessionManager.authToken = result.data
                    cargarCuentaTrasLogin()
                }
                is ApiResult.HttpError -> {
                    val message = when {
                        result.code >= 500 -> result.message
                        result.body.contains("non_field_errors") || result.body.contains("Unable to log in") ->
                            "Usuario o contraseña incorrectos."
                        else -> "Credenciales incorrectas o usuario no encontrado."
                    }
                    _uiState.update { it.copy(authErrorMessage = message) }
                }
                is ApiResult.Failure -> _uiState.update { it.copy(authErrorMessage = result.message) }
            }
        }
        return true
    }

    private suspend fun cargarCuentaTrasLogin() {
        when (val result = authRepository.getProfile()) {
            is ApiResult.Success -> {
                aplicarCuenta(result.data)
                cargarRegistros()
                if (result.data.role == UserRole.ADMIN_TEAM) selectTab(4)
            }
            is ApiResult.Failure -> {
                SessionManager.authToken = null
                _uiState.update { it.copy(authErrorMessage = "No fue posible cargar tu perfil. ${result.message}") }
            }
        }
    }

    /** Guarda la sesión en el dispositivo y muestra los datos de la cuenta. */
    private fun aplicarCuenta(account: UserAccount) {
        SessionPreferences.saveSession(
            getApplication(),
            SessionManager.authToken.orEmpty(),
            account.role,
            account.displayName,
            account.photoUrl
        )
        _uiState.update {
            it.copy(
                isLoggedIn = true,
                currentUserRole = account.role,
                userProfileName = account.displayName,
                userProfileUrl = account.photoUrl,
                account = account,
                authErrorMessage = null,
                registrationFieldErrors = RegistrationFieldErrors()
            )
        }
    }

    fun solicitarRecuperacionClave(email: String) {
        _uiState.update { it.copy(authErrorMessage = null, authInfoMessage = null) }
        if (!isValidEmail(email.trim())) {
            _uiState.update { it.copy(authErrorMessage = "Ingresa un correo válido para recuperar la contraseña.") }
            return
        }
        viewModelScope.launch {
            when (val result = authRepository.recoverPassword(email.trim())) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(authInfoMessage = "Si el correo existe, recibirás instrucciones para restablecer la contraseña.")
                }
                is ApiResult.HttpError -> _uiState.update {
                    it.copy(authErrorMessage = "No fue posible solicitar la recuperación (${result.code}).")
                }
                is ApiResult.Failure -> _uiState.update { it.copy(authErrorMessage = result.message) }
            }
        }
    }

    fun clearAuthErrorMessage() {
        _uiState.update {
            it.copy(
                authErrorMessage = null,
                authInfoMessage = null,
                registrationFieldErrors = RegistrationFieldErrors(),
                profileInfoMessage = null,
                profileFieldErrors = ProfileFieldErrors()
            )
        }
    }

    // ---------- Perfil ----------

    fun actualizarPerfil(firstName: String, lastName: String, email: String) {
        val errors = ProfileFieldErrors(
            firstNameError = if (firstName.isBlank()) "El nombre es obligatorio." else null,
            emailError = if (!isValidEmail(email.trim())) "Ingresa un correo electrónico válido." else null
        )
        _uiState.update { it.copy(profileFieldErrors = errors, profileInfoMessage = null) }
        if (errors != ProfileFieldErrors()) return

        _uiState.update { it.copy(isSavingProfile = true) }
        viewModelScope.launch {
            when (val result = authRepository.updateProfile(firstName.trim(), lastName.trim(), email.trim())) {
                is ApiResult.Success -> {
                    aplicarCuenta(result.data)
                    _uiState.update { it.copy(profileInfoMessage = "Perfil actualizado.") }
                }
                is ApiResult.Failure -> {
                    val emailError = if (result is ApiResult.HttpError && result.code == 400) {
                        parseRegistrationErrors(result.body).emailError
                    } else null
                    _uiState.update {
                        it.copy(
                            profileFieldErrors = ProfileFieldErrors(
                                emailError = emailError,
                                generalError = if (emailError == null) result.message else null
                            )
                        )
                    }
                }
            }
            _uiState.update { it.copy(isSavingProfile = false) }
        }
    }

    fun updateProfileImage(newUri: String) {
        val previousUrl = _uiState.value.userProfileUrl
        _uiState.update {
            it.copy(userProfileUrl = newUri, profileFieldErrors = ProfileFieldErrors(), profileInfoMessage = null)
        }
        viewModelScope.launch {
            val photo = uriToMultipartPart(getApplication(), newUri)
            val result = if (photo != null) authRepository.updatePhoto(photo) else null
            if (result is ApiResult.Success) {
                aplicarCuenta(result.data)
                _uiState.update { it.copy(profileInfoMessage = "Foto actualizada.") }
            } else {
                // No se guardó en el servidor: se vuelve a la foto anterior para no mostrar algo falso
                val reason = (result as? ApiResult.Failure)?.message ?: "No se pudo leer la imagen."
                _uiState.update {
                    it.copy(userProfileUrl = previousUrl, profileFieldErrors = ProfileFieldErrors(generalError = reason))
                }
            }
        }
    }

    private fun uriToMultipartPart(context: Context, uriString: String): MultipartBody.Part? {
        return try {
            val inputStream = context.contentResolver.openInputStream(Uri.parse(uriString)) ?: return null
            val file = File(context.cacheDir, "upload_profile_${System.currentTimeMillis()}.jpg")
            inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
            MultipartBody.Part.createFormData("foto_perfil", file.name, file.asRequestBody("image/*".toMediaTypeOrNull()))
        } catch (e: Exception) {
            logError(e, "ViewModel_uriToMultipartPart")
            null
        }
    }

    fun logout() {
        SessionPreferences.clearSession(getApplication())
        _uiState.update {
            it.copy(
                selectedTab = 0,
                isLoggedIn = false,
                currentUserRole = UserRole.GUEST,
                userProfileName = "Invitado",
                userProfileUrl = null,
                account = null,
                formState = InterestRegistration(),
                authErrorMessage = null,
                registrationFieldErrors = RegistrationFieldErrors(),
                profileInfoMessage = null,
                profileFieldErrors = ProfileFieldErrors(),
                receivedRegistrations = emptyList(),
                managementMessage = null
            )
        }
    }

    private companion object {
        val DJANGO_MESSAGES = listOf(
            "A user with that username already exists." to "Ya existe un usuario registrado con este nombre de usuario.",
            "Enter a valid email address." to "Ingresa una dirección de correo válida (ej: persona@dominio.com).",
            "This password is too short. It must contain at least 8 characters." to "La contraseña debe tener al menos 8 caracteres.",
            "This password is too short." to "La contraseña debe tener al menos 8 caracteres.",
            "This password is too common." to "La contraseña es demasiado común, elige una más segura.",
            "The password is too similar to the username." to "La contraseña es muy parecida al nombre de usuario.",
            "This field is required." to "Este campo es obligatorio."
        )
    }
}
