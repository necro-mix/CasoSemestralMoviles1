package com.example.casosemestral

import com.example.casosemestral.network.DjangoApiService
import com.example.casosemestral.network.HistoriaExitoDto
import com.example.casosemestral.network.ProductoDto
import com.example.casosemestral.network.ProgramaDto
import com.example.casosemestral.network.PublicApiService
import com.example.casosemestral.network.TasasCambioDto
import com.example.casosemestral.network.UsuarioDto
import com.example.casosemestral.repository.ApiResult
import com.example.casosemestral.repository.AuthRepository
import com.example.casosemestral.repository.CatalogRepository
import com.example.casosemestral.repository.ExchangeRateRepository
import com.example.casosemestral.repository.ProductRepository
import com.example.casosemestral.repository.ProgramRepository
import com.example.casosemestral.repository.RegistrationRepository
import com.example.casosemestral.repository.StoryRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/** Los repositorios reciben la API por constructor, así que se prueban sin ViewModel. */
class RepositoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private val api: DjangoApiService = mockk()
    private val errores = mutableListOf<String>()
    private val onError: (Throwable, String) -> Unit = { _, origen -> errores.add(origen) }

    @Test
    fun catalogos_seUsanPorSuClaseBaseYCadaUnoConvierteSusDatos() = runTest(testDispatcher) {
        coEvery { api.getProductos() } returns Response.success(listOf(ProductoDto("1", "Silla", 100, "Equipo", "d")))
        coEvery { api.getProgramas() } returns Response.success(listOf(ProgramaDto("2", "Fondo", "Salud", "d")))
        coEvery { api.getHistoriasExito() } returns Response.success(listOf(HistoriaExitoDto("3", "Logro", "Ana", "c")))

        // Polimorfismo: la misma llamada load() funciona con cualquier subclase
        val repositorios: List<CatalogRepository<*, *>> = listOf(
            ProductRepository(api, onError),
            ProgramRepository(api, onError),
            StoryRepository(api, onError)
        )
        val cantidades = repositorios.map { (it.load() as ApiResult.Success).data.size }

        assertEquals(listOf(1, 1, 1), cantidades)
    }

    @Test
    fun sinInternet_devuelveNoConnectionYRegistraElError() = runTest(testDispatcher) {
        coEvery { api.getProductos() } throws IOException("sin red")

        assertEquals(ApiResult.NoConnection, ProductRepository(api, onError).load())
        assertEquals(listOf("ProductRepository_cargar"), errores)
    }

    @Test
    fun errorHttp_conservaElCodigoYExplicaLaCausa() = runTest(testDispatcher) {
        val mensajes = listOf(401, 403, 404, 500).map { codigo ->
            coEvery { api.eliminarRegistroInteres(1L) } returns Response.error(codigo, "".toResponseBody())
            (RegistrationRepository(api, onError).delete(1L) as ApiResult.HttpError).message
        }

        assertTrue(mensajes[0].contains("sesión expiró"))
        assertTrue(mensajes[1].contains("no tiene permiso"))
        assertTrue(mensajes[2].contains("404"))
        assertTrue(mensajes[3].contains("500"))
    }

    @Test
    fun jsonInvalido_noCierraLaApp() = runTest(testDispatcher) {
        coEvery { api.getProductos() } throws IllegalStateException("JSON inesperado")

        val result = ProductRepository(api, onError).load()

        assertEquals(ApiResult.InvalidResponse, result)
        assertTrue((result as ApiResult.Failure).message.isNotBlank())
    }

    @Test
    fun tasas_siFaltaUnaMoneda_laRespuestaEsInvalida() = runTest(testDispatcher) {
        val publicApi: PublicApiService = mockk()
        coEvery { publicApi.getTasasCambio() } returns
            Response.success(TasasCambioDto("success", null, mapOf("USD" to 0.001)))

        assertEquals(ApiResult.InvalidResponse, ExchangeRateRepository(publicApi, onError).load())
    }

    @Test
    fun actualizarFoto_devuelveLaCuentaConLaFotoNueva() = runTest(testDispatcher) {
        coEvery { api.actualizarFotoPerfil(any()) } returns
            Response.success(UsuarioDto(id = 1L, username = "ana", fotoPerfilUrl = "http://servidor/foto.jpg"))

        val result = AuthRepository(api, onError).updatePhoto(MultipartBody.Part.createFormData("foto_perfil", "x"))

        val cuenta = (result as ApiResult.Success).data
        assertEquals("http://servidor/foto.jpg", cuenta.photoUrl)
        assertEquals("ana", cuenta.displayName) // sin nombre, se muestra el usuario
    }
}
