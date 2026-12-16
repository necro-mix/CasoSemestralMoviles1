package com.example.casosemestral

import android.app.Application
import com.example.casosemestral.data.CollaborationType
import com.example.casosemestral.data.CatalogoLocal
import com.example.casosemestral.data.LocalDraftStore
import com.example.casosemestral.data.UserRole
import com.example.casosemestral.network.AuthTokenResponse
import com.example.casosemestral.network.DjangoApiService
import com.example.casosemestral.network.HistoriaExitoDto
import com.example.casosemestral.network.ProgramaDto
import com.example.casosemestral.network.PublicApiService
import com.example.casosemestral.network.ProductoDto
import com.example.casosemestral.network.RegistroInteresDto
import com.example.casosemestral.network.RegistroResponse
import com.example.casosemestral.network.RetrofitClient
import com.example.casosemestral.network.SessionManager
import com.example.casosemestral.network.TasasCambioDto
import com.example.casosemestral.network.UsuarioDto
import com.example.casosemestral.ui.CorpalivViewModel
import com.example.casosemestral.util.CrashLogger
import com.example.casosemestral.util.SessionData
import com.example.casosemestral.util.SessionPreferences
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas unitarias de CorpalivViewModel.
 *
 * - MockK reemplaza la API de Django (RetrofitClient.apiService), las preferencias de sesión
 *   y el CrashLogger, así que las pruebas no necesitan backend, internet ni emulador.
 * - kotlinx-coroutines-test reemplaza Dispatchers.Main para controlar las corrutinas
 *   que lanza viewModelScope.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CorpalivViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var api: DjangoApiService
    private lateinit var publicApi: PublicApiService
    private lateinit var viewModel: CorpalivViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // API falsa: por defecto el catálogo responde vacío (el ViewModel mantiene los datos locales)
        api = mockk()
        coEvery { api.getProductos() } returns Response.success(emptyList())
        coEvery { api.getProgramas() } returns Response.success(emptyList())
        coEvery { api.getHistoriasExito() } returns Response.success(emptyList())
        publicApi = mockk()
        coEvery { publicApi.getTasasCambio() } returns Response.success(TasasCambioDto("error"))

        mockkObject(RetrofitClient)
        every { RetrofitClient.apiService } returns api
        every { RetrofitClient.publicApiService } returns publicApi

        // Sin sesión guardada al iniciar
        mockkObject(SessionPreferences)
        every { SessionPreferences.restoreSession(any()) } returns null
        every { SessionPreferences.saveSession(any(), any(), any(), any(), any()) } returns Unit
        every { SessionPreferences.clearSession(any()) } returns Unit
        SessionManager.authToken = null

        // DataStore trabaja en Dispatchers.IO: sin este reemplazo termina después de resetMain()
        // y hace fallar a la prueba siguiente (UncaughtExceptionsBeforeTest)
        mockkObject(LocalDraftStore)
        coEvery { LocalDraftStore.saveInterestDraft(any(), any()) } returns Unit
        coEvery { LocalDraftStore.getDraftCount(any()) } returns 0
        coEvery { LocalDraftStore.getLastDraftName(any()) } returns null

        // Evita escribir archivos de log en disco
        mockkObject(CrashLogger)
        every { CrashLogger.saveCrashLog(any(), any(), any()) } returns null

        viewModel = CorpalivViewModel(mockk<Application>(relaxed = true))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    // ---------- Formulario de registro de interés ----------

    @Test
    fun submit_conNombreYCorreoVacios_muestraErrorYNoLlamaALaApi() = runTest(testDispatcher) {
        viewModel.submitInterestRegistration()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Por favor completa tu nombre y correo electrónico.", state.formErrorMessage)
        assertFalse(state.isFormSubmitting)
        coVerify(exactly = 0) { api.crearRegistroInteres(any()) }
    }

    @Test
    fun submit_conRespuestaExitosa_marcaFormularioComoEnviado() = runTest(testDispatcher) {
        val dtoEnviado = slot<RegistroInteresDto>()
        coEvery { api.crearRegistroInteres(capture(dtoEnviado)) } answers {
            Response.success(dtoEnviado.captured.copy(id = 1L))
        }

        viewModel.updateFormName("Ana Pérez")
        viewModel.updateFormEmail("ana@example.com")
        viewModel.updateFormType(CollaborationType.VOLUNTARIADO_SALUD)
        viewModel.submitInterestRegistration()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isFormSubmittedSuccessfully)
        assertFalse(state.isFormSubmitting)
        assertNull(state.formErrorMessage)

        // Verifica que el DTO enviado al backend tenga los datos correctos
        assertEquals("Ana Pérez", dtoEnviado.captured.nombreCompleto)
        assertEquals("ana@example.com", dtoEnviado.captured.email)
        assertEquals("VOLUNTARIADO_SALUD", dtoEnviado.captured.tipoColaboracion)
        assertNull(dtoEnviado.captured.telefono) // campo vacío se envía como null
    }

    @Test
    fun submit_conErrorDelServidor_muestraMensajeConElCodigo() = runTest(testDispatcher) {
        coEvery { api.crearRegistroInteres(any()) } returns
            Response.error(500, "".toResponseBody())

        viewModel.updateFormName("Ana Pérez")
        viewModel.updateFormEmail("ana@example.com")
        viewModel.submitInterestRegistration()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isFormSubmittedSuccessfully)
        assertFalse(state.isFormSubmitting)
        assertEquals("Error al enviar la solicitud a la API (500).", state.formErrorMessage)
    }

    @Test
    fun submit_sinConexion_muestraErrorYRegistraElFallo() = runTest(testDispatcher) {
        coEvery { api.crearRegistroInteres(any()) } throws IOException("timeout")

        viewModel.updateFormName("Ana Pérez")
        viewModel.updateFormEmail("ana@example.com")
        viewModel.submitInterestRegistration()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isFormSubmitting)
        assertTrue(state.formErrorMessage!!.startsWith("No se pudo conectar con el servidor"))
        verify { CrashLogger.saveCrashLog(any(), any(), "RegistrationRepository_crear") }
    }

    // ---------- Carga del catálogo desde la API ----------

    @Test
    fun cargarProductos_conRespuestaDeLaApi_reemplazaElCatalogoLocal() = runTest(testDispatcher) {
        coEvery { api.getProductos() } returns Response.success(
            listOf(
                ProductoDto(
                    id = "1",
                    nombre = "Kit de curaciones",
                    precio = 10000,
                    categoria = "Salud",
                    descripcion = "Kit básico",
                    notaImpacto = "Apoya tratamientos",
                    esPopular = true
                )
            )
        )

        viewModel.cargarProductosAPI()
        advanceUntilIdle()

        val productos = viewModel.uiState.value.products
        assertEquals(1, productos.size)
        assertEquals("Kit de curaciones", productos[0].name)
        assertEquals(10000, productos[0].price)
        assertTrue(productos[0].isPopular)
    }

    @Test
    fun cargarProductos_siLaApiFalla_mantieneLosDatosLocales() = runTest(testDispatcher) {
        coEvery { api.getProductos() } throws IOException("sin red")

        viewModel.cargarProductosAPI()
        advanceUntilIdle()

        assertEquals(CatalogoLocal.products, viewModel.uiState.value.products)
    }

    // ---------- Navegación y estado de la interfaz ----------

    @Test
    fun initiateProductInquiry_llevaAlFormularioConLaDonacionPrellenada() = runTest(testDispatcher) {
        val producto = CatalogoLocal.products.first()

        viewModel.initiateProductInquiry(producto)

        val state = viewModel.uiState.value
        assertEquals(3, state.selectedTab)
        assertEquals(producto, state.selectedProductForInquiry)
        assertEquals(CollaborationType.DONACION_EQUIPAMIENTO, state.formState.type)
        assertTrue(state.formState.message.contains(producto.name))
    }

    // ---------- Validación por campo ----------

    @Test
    fun submit_conCorreoYTelefonoInvalidos_marcaCadaCampo() = runTest(testDispatcher) {
        viewModel.updateFormName("Ana Pérez")
        viewModel.updateFormEmail("ana@sinpunto")
        viewModel.updateFormPhone("123")
        viewModel.submitInterestRegistration()
        advanceUntilIdle()

        val errors = viewModel.uiState.value.formFieldErrors
        assertNull(errors.nameError)
        assertEquals("Ingresa un correo electrónico válido.", errors.emailError)
        assertEquals("El teléfono debe tener entre 8 y 15 dígitos.", errors.phoneError)

        // Al corregir un campo, solo desaparece su error
        viewModel.updateFormEmail("ana@example.com")
        assertNull(viewModel.uiState.value.formFieldErrors.emailError)
        assertEquals("El teléfono debe tener entre 8 y 15 dígitos.", viewModel.uiState.value.formFieldErrors.phoneError)
    }

    @Test
    fun resetFormSubmission_limpiaElFormulario() = runTest(testDispatcher) {
        viewModel.updateFormName("Ana")
        viewModel.updateFormOrganization("Duoc")
        viewModel.updateFormMessage("Hola")
        assertEquals("Duoc", viewModel.uiState.value.formState.organization)
        assertEquals("Hola", viewModel.uiState.value.formState.message)

        viewModel.resetFormSubmission()

        assertEquals("", viewModel.uiState.value.formState.fullName)
        assertFalse(viewModel.uiState.value.isFormSubmittedSuccessfully)
    }

    // ---------- Persistencia local y sesión ----------

    @Test
    fun alIniciar_recuperaSesionYRegistrosGuardadosEnElDispositivo() = runTest(testDispatcher) {
        every { SessionPreferences.restoreSession(any()) } returns
            SessionData("token", UserRole.VOLUNTEER, "Ana", null)
        coEvery { LocalDraftStore.getDraftCount(any()) } returns 2
        coEvery { LocalDraftStore.getLastDraftName(any()) } returns "Ana Pérez"

        val nuevo = CorpalivViewModel(mockk<Application>(relaxed = true))
        advanceUntilIdle()

        assertTrue(nuevo.uiState.value.isLoggedIn)
        assertEquals(UserRole.VOLUNTEER, nuevo.uiState.value.currentUserRole)
        assertEquals(2, nuevo.uiState.value.localDraftCount)
        assertEquals("Ana Pérez", nuevo.uiState.value.lastLocalDraftName)
    }

    // ---------- API externa ----------

    @Test
    fun cargarTasas_conRespuestaValida_calculaLaEquivalencia() = runTest(testDispatcher) {
        coEvery { publicApi.getTasasCambio() } returns Response.success(
            TasasCambioDto("success", "hoy", mapOf("USD" to 0.001, "EUR" to 0.0009))
        )

        viewModel.cargarTasasCambio()
        advanceUntilIdle()

        val tasas = viewModel.uiState.value.exchangeRates!!
        assertEquals(10.0, tasas.toUsd(10000), 0.0001)
        assertEquals(9.0, tasas.toEur(10000), 0.0001)
    }

    @Test
    fun cargarTasas_siLaApiFalla_noAfectaElCatalogo() = runTest(testDispatcher) {
        coEvery { publicApi.getTasasCambio() } throws IOException("sin red")

        viewModel.cargarTasasCambio()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.exchangeRates)
        assertEquals(CatalogoLocal.products, viewModel.uiState.value.products)
    }

    // ---------- Programas e historias ----------

    @Test
    fun cargarDatos_reemplazaProgramasEHistorias() = runTest(testDispatcher) {
        coEvery { api.getProgramas() } returns Response.success(
            listOf(ProgramaDto("1", "Programa API", "Salud", "Descripción"))
        )
        coEvery { api.getHistoriasExito() } returns Response.success(
            listOf(HistoriaExitoDto("1", "Historia API", "Ana", "Cita"))
        )

        viewModel.cargarDatosDesdeAPI()
        advanceUntilIdle()

        assertEquals("Programa API", viewModel.uiState.value.programs.single().title)
        assertEquals("Historia API", viewModel.uiState.value.successStories.single().title)
        coVerify(exactly = 0) { api.getRegistrosInteres() } // un invitado no pide los registros
    }

    @Test
    fun initiateProgramInquiry_prellenaElFormulario() = runTest(testDispatcher) {
        val programa = CatalogoLocal.programs.first()

        viewModel.initiateProgramInquiry(programa)
        viewModel.setCatalogCategory("Equipamiento")

        assertEquals(3, viewModel.uiState.value.selectedTab)
        assertTrue(viewModel.uiState.value.formState.message.contains(programa.title))
        assertEquals("Equipamiento", viewModel.uiState.value.selectedCatalogCategory)
    }

    // ---------- Inicio de sesión ----------

    private fun usuario(rol: String) =
        UsuarioDto(id = 1L, username = "ana", email = "ana@example.com", firstName = "Ana", lastName = "Pérez", rol = rol)

    private fun prepararLogin(rol: String) {
        coEvery { api.obtenerToken(any()) } returns Response.success(AuthTokenResponse("token"))
        coEvery { api.getPerfilAutenticado() } returns Response.success(usuario(rol))
        coEvery { api.getRegistrosInteres() } returns Response.success(
            listOf(
                RegistroInteresDto(
                    id = 7L,
                    nombreCompleto = "Luis",
                    email = "luis@example.com",
                    tipoColaboracion = "VOLUNTARIADO_SALUD"
                )
            )
        )
    }

    @Test
    fun login_conCamposVacios_noLlamaALaApi() = runTest(testDispatcher) {
        assertFalse(viewModel.autenticarUsuario("", ""))
        advanceUntilIdle()

        assertEquals("Ingresa usuario y contraseña.", viewModel.uiState.value.authErrorMessage)
        coVerify(exactly = 0) { api.obtenerToken(any()) }
    }

    @Test
    fun login_comoAdmin_abreGestionYCargaLosRegistros() = runTest(testDispatcher) {
        prepararLogin("ADMIN_TEAM")

        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isLoggedIn)
        assertEquals(UserRole.ADMIN_TEAM, state.currentUserRole)
        assertEquals("Ana Pérez", state.userProfileName)
        assertEquals(4, state.selectedTab)
        assertEquals(CollaborationType.VOLUNTARIADO_SALUD, state.receivedRegistrations.single().type)
    }

    @Test
    fun login_comoDonante_noAccedeAGestion() = runTest(testDispatcher) {
        prepararLogin("DONOR")

        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        assertEquals(UserRole.DONOR, viewModel.uiState.value.currentUserRole)
        assertFalse(viewModel.uiState.value.access.canOpenManagement)
        assertEquals(0, viewModel.uiState.value.selectedTab)
        coVerify(exactly = 0) { api.getRegistrosInteres() }
    }

    @Test
    fun login_conClaveIncorrecta_muestraError() = runTest(testDispatcher) {
        coEvery { api.obtenerToken(any()) } returns
            Response.error(400, "{\"non_field_errors\":[\"Unable to log in\"]}".toResponseBody())

        viewModel.autenticarUsuario("ana", "mala")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoggedIn)
        assertEquals("Usuario o contraseña incorrectos.", viewModel.uiState.value.authErrorMessage)
    }

    @Test
    fun login_siElPerfilNoCarga_avisaYDescartaElToken() = runTest(testDispatcher) {
        coEvery { api.obtenerToken(any()) } returns Response.success(AuthTokenResponse("token"))
        coEvery { api.getPerfilAutenticado() } returns Response.error(500, "".toResponseBody())

        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        assertEquals("No fue posible cargar tu perfil. El servidor devolvió un error (500).", viewModel.uiState.value.authErrorMessage)
        assertNull(SessionManager.authToken)
    }

    @Test
    fun login_sinConexion_muestraError() = runTest(testDispatcher) {
        coEvery { api.obtenerToken(any()) } throws IOException("timeout")

        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.authErrorMessage!!.startsWith("No se pudo conectar con el servidor"))
    }

    @Test
    fun logout_vuelveAInvitado() = runTest(testDispatcher) {
        prepararLogin("VOLUNTARIO")
        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        viewModel.logout()

        assertFalse(viewModel.uiState.value.isLoggedIn)
        assertEquals(UserRole.GUEST, viewModel.uiState.value.currentUserRole)
        verify { SessionPreferences.clearSession(any()) }
    }

    // ---------- Gestión de registros (admin) ----------

    @Test
    fun admin_marcaYEliminaRegistros() = runTest(testDispatcher) {
        prepararLogin("ADMIN_TEAM")
        coEvery { api.actualizarRegistroInteres(7L, any()) } returns Response.error(500, "".toResponseBody())
        coEvery { api.eliminarRegistroInteres(7L) } returns Response.success(Unit)
        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        viewModel.markAsContacted(7L)
        viewModel.eliminarRegistroInteres(7L)
        advanceUntilIdle()

        coVerify(exactly = 1) { api.actualizarRegistroInteres(7L, any()) }
        coVerify(exactly = 1) { api.eliminarRegistroInteres(7L) }
        coVerify(exactly = 2) { api.getRegistrosInteres() } // al iniciar sesión y tras la acción exitosa
    }

    // ---------- Registro de cuenta ----------

    @Test
    fun registro_conDatosInvalidos_marcaCadaCampoYNoLlamaALaApi() = runTest(testDispatcher) {
        assertFalse(viewModel.registrarNuevoUsuario("", "correo", "123", confirmacion = "456"))
        advanceUntilIdle()

        val errors = viewModel.uiState.value.registrationFieldErrors
        assertEquals("El nombre de usuario es obligatorio.", errors.usernameError)
        assertEquals("Ingresa un correo electrónico válido (ej: persona@dominio.com).", errors.emailError)
        assertEquals("La contraseña debe tener al menos 8 caracteres.", errors.passwordError)
        assertEquals("Las contraseñas no coinciden.", errors.confirmPasswordError)
        coVerify(exactly = 0) { api.registrarCuenta(any()) }

        viewModel.clearAuthErrorMessage()
        assertNull(viewModel.uiState.value.registrationFieldErrors.usernameError)
    }

    @Test
    fun registro_exitoso_iniciaSesion() = runTest(testDispatcher) {
        coEvery { api.registrarCuenta(any()) } returns
            Response.success(RegistroResponse("token", usuario("VOLUNTEER")))

        assertTrue(viewModel.registrarNuevoUsuario("ana", "ana@example.com", "Clave-123", "Ana"))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoggedIn)
        assertEquals(UserRole.VOLUNTEER, viewModel.uiState.value.currentUserRole)
        assertEquals("token", SessionManager.authToken)
    }

    @Test
    fun registro_conUsuarioRepetido_traduceElErrorDelServidor() = runTest(testDispatcher) {
        coEvery { api.registrarCuenta(any()) } returns Response.error(
            400,
            "{\"username\":[\"A user with that username already exists.\"]}".toResponseBody()
        )

        viewModel.registrarNuevoUsuario("ana", "ana@example.com", "Clave-123")
        advanceUntilIdle()

        assertEquals(
            "Ya existe un usuario registrado con este nombre de usuario.",
            viewModel.uiState.value.registrationFieldErrors.usernameError
        )
    }

    @Test
    fun registro_sinConexion_muestraErrorGeneral() = runTest(testDispatcher) {
        coEvery { api.registrarCuenta(any()) } throws IOException("timeout")

        viewModel.registrarNuevoUsuario("ana", "ana@example.com", "Clave-123")
        advanceUntilIdle()

        assertTrue(
            viewModel.uiState.value.registrationFieldErrors.generalError!!
                .startsWith("No se pudo conectar con el servidor")
        )
    }

    // ---------- Recuperación de contraseña ----------

    @Test
    fun recuperacion_conCorreoInvalido_noLlamaALaApi() = runTest(testDispatcher) {
        viewModel.solicitarRecuperacionClave("ana")
        advanceUntilIdle()

        assertEquals(
            "Ingresa un correo válido para recuperar la contraseña.",
            viewModel.uiState.value.authErrorMessage
        )
        coVerify(exactly = 0) { api.solicitarRecuperacionClave(any()) }
    }

    @Test
    fun recuperacion_exitosa_muestraMensajeInformativo() = runTest(testDispatcher) {
        coEvery { api.solicitarRecuperacionClave(any()) } returns Response.success(Unit)

        viewModel.solicitarRecuperacionClave("ana@example.com")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.authErrorMessage)
        assertTrue(viewModel.uiState.value.authInfoMessage!!.startsWith("Si el correo existe"))
    }

    @Test
    fun recuperacion_conErrorDelServidor_muestraElCodigo() = runTest(testDispatcher) {
        coEvery { api.solicitarRecuperacionClave(any()) } returns Response.error(404, "".toResponseBody())

        viewModel.solicitarRecuperacionClave("ana@example.com")
        advanceUntilIdle()

        assertEquals("No fue posible solicitar la recuperación (404).", viewModel.uiState.value.authErrorMessage)
    }

    // ---------- Privilegios por rol ----------

    @Test
    fun invitado_noPuedeElegirAlianzaDeEmpresa() = runTest(testDispatcher) {
        viewModel.updateFormType(CollaborationType.ALIANZA_EMPRESA_SALUD)

        assertEquals(CollaborationType.DONACION_TRATAMIENTO, viewModel.uiState.value.formState.type)
    }

    @Test
    fun medico_atiendeSolicitudesPeroNoLasElimina() = runTest(testDispatcher) {
        prepararLogin("MEDICO")
        coEvery { api.actualizarRegistroInteres(7L, any()) } returns
            Response.success(RegistroInteresDto(id = 7L, nombreCompleto = "Luis", email = "l@x.cl", tipoColaboracion = "VOLUNTARIADO_SALUD"))
        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        viewModel.markAsContacted(7L)
        viewModel.eliminarRegistroInteres(7L)
        advanceUntilIdle()

        coVerify(exactly = 1) { api.actualizarRegistroInteres(7L, any()) }
        coVerify(exactly = 0) { api.eliminarRegistroInteres(7L) }
    }

    @Test
    fun voluntario_soloVeLasPostulacionesDeVoluntariado() = runTest(testDispatcher) {
        prepararLogin("VOLUNTARIO")
        coEvery { api.getRegistrosInteres() } returns Response.success(
            listOf(
                RegistroInteresDto(id = 1L, nombreCompleto = "A", email = "a@x.cl", tipoColaboracion = "VOLUNTARIADO_SALUD"),
                RegistroInteresDto(id = 2L, nombreCompleto = "B", email = "b@x.cl", tipoColaboracion = "ALIANZA_EMPRESA_SALUD")
            )
        )
        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        viewModel.markAsContacted(1L)
        advanceUntilIdle()

        assertEquals(1L, viewModel.uiState.value.receivedRegistrations.single().id)
        coVerify(exactly = 0) { api.actualizarRegistroInteres(1L, any()) }
    }

    @Test
    fun gestion_siElServidorNiegaElPermiso_loExplica() = runTest(testDispatcher) {
        prepararLogin("MEDICO")
        coEvery { api.getRegistrosInteres() } returns Response.error(403, "".toResponseBody())

        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        assertEquals(
            "Tu cuenta no tiene permiso en el servidor para esta acción.",
            viewModel.uiState.value.managementMessage
        )
    }

    // ---------- Sesión guardada ----------

    @Test
    fun alAbrirConSesion_actualizaElRolDesdeElServidor() = runTest(testDispatcher) {
        prepararLogin("ADMIN")
        SessionManager.authToken = "token"

        viewModel.cargarDatosDesdeAPI()
        advanceUntilIdle()

        assertEquals(UserRole.ADMIN_TEAM, viewModel.uiState.value.currentUserRole)
        assertEquals("ana@example.com", viewModel.uiState.value.account!!.email)
        assertEquals(1, viewModel.uiState.value.receivedRegistrations.size)
    }

    @Test
    fun alAbrirConSesionVencida_cierraLaSesion() = runTest(testDispatcher) {
        SessionManager.authToken = "vencido"
        coEvery { api.getPerfilAutenticado() } returns Response.error(401, "".toResponseBody())

        viewModel.cargarDatosDesdeAPI()
        advanceUntilIdle()

        verify { SessionPreferences.clearSession(any()) }
        assertFalse(viewModel.uiState.value.isLoggedIn)
    }

    // ---------- Edición de perfil ----------

    @Test
    fun actualizarPerfil_conDatosInvalidos_noLlamaALaApi() = runTest(testDispatcher) {
        viewModel.actualizarPerfil("", "Pérez", "correo")
        advanceUntilIdle()

        val errors = viewModel.uiState.value.profileFieldErrors
        assertEquals("El nombre es obligatorio.", errors.firstNameError)
        assertEquals("Ingresa un correo electrónico válido.", errors.emailError)
        coVerify(exactly = 0) { api.actualizarPerfil(any()) }
    }

    @Test
    fun actualizarPerfil_exitoso_muestraLosDatosNuevos() = runTest(testDispatcher) {
        coEvery { api.actualizarPerfil(any()) } returns
            Response.success(usuario("DONOR").copy(firstName = "Anita", email = "anita@example.com"))

        viewModel.actualizarPerfil("Anita", "Pérez", "anita@example.com")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Anita Pérez", state.userProfileName)
        assertEquals("anita@example.com", state.account!!.email)
        assertEquals("Perfil actualizado.", state.profileInfoMessage)
        assertFalse(state.isSavingProfile)
    }

    @Test
    fun actualizarPerfil_conCorreoRechazado_marcaElCampo() = runTest(testDispatcher) {
        coEvery { api.actualizarPerfil(any()) } returns
            Response.error(400, "{\"email\":[\"Enter a valid email address.\"]}".toResponseBody())

        viewModel.actualizarPerfil("Ana", "", "ana@example.com")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.profileFieldErrors.emailError!!.startsWith("Ingresa una dirección"))
        assertNull(viewModel.uiState.value.profileFieldErrors.generalError)
    }

    @Test
    fun actualizarPerfil_sinConexion_muestraErrorGeneral() = runTest(testDispatcher) {
        coEvery { api.actualizarPerfil(any()) } throws IOException("timeout")

        viewModel.actualizarPerfil("Ana", "", "ana@example.com")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.profileFieldErrors.generalError!!.startsWith("No se pudo conectar"))
        assertFalse(viewModel.uiState.value.isSavingProfile)
    }

    @Test
    fun cambiarFoto_siNoSePuedeLeer_vuelveALaAnterior() = runTest(testDispatcher) {
        val app = mockk<Application>(relaxed = true)
        every { app.contentResolver } throws SecurityException("sin acceso a la foto")
        val nuevo = CorpalivViewModel(app)

        nuevo.updateProfileImage("content://foto/1")
        advanceUntilIdle()

        assertNull(nuevo.uiState.value.userProfileUrl)
        assertEquals("No se pudo leer la imagen.", nuevo.uiState.value.profileFieldErrors.generalError)
    }

    // ---------- Respuestas inesperadas del servidor ----------

    @Test
    fun login_conServidorCaido_noCulpaALaClave() = runTest(testDispatcher) {
        coEvery { api.obtenerToken(any()) } returns Response.error(500, "".toResponseBody())

        viewModel.autenticarUsuario("ana", "Clave-123")
        advanceUntilIdle()

        assertEquals("El servidor devolvió un error (500).", viewModel.uiState.value.authErrorMessage)
    }

    @Test
    fun registro_conErrorQueNoEsJson_muestraErrorGeneral() = runTest(testDispatcher) {
        coEvery { api.registrarCuenta(any()) } returns Response.error(400, "<html>".toResponseBody())

        viewModel.registrarNuevoUsuario("ana", "ana@example.com", "Clave-123")
        advanceUntilIdle()

        assertEquals(
            "Error al procesar la respuesta del servidor.",
            viewModel.uiState.value.registrationFieldErrors.generalError
        )
    }

    @Test
    fun registro_conErrorDelServidor_muestraElCodigo() = runTest(testDispatcher) {
        coEvery { api.registrarCuenta(any()) } returns Response.error(503, "".toResponseBody())

        viewModel.registrarNuevoUsuario("ana", "ana@example.com", "Clave-123")
        advanceUntilIdle()

        assertEquals(
            "El servidor devolvió un error (Código 503).",
            viewModel.uiState.value.registrationFieldErrors.generalError
        )
    }

    @Test
    fun recuperacion_sinConexion_muestraError() = runTest(testDispatcher) {
        coEvery { api.solicitarRecuperacionClave(any()) } throws IOException("timeout")

        viewModel.solicitarRecuperacionClave("ana@example.com")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.authErrorMessage!!.startsWith("No se pudo conectar"))
    }
}
