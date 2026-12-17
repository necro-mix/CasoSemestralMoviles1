package com.example.casosemestral.network

import com.google.gson.annotations.SerializedName
import com.google.gson.JsonElement
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.casosemestral.BuildConfig
import okhttp3.Interceptor
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path

// --- CONFIGURACIÓN CENTRALIZADA ---

object ApiConfig {
    val baseUrl: String = BuildConfig.DJANGO_BASE_URL
}

object SessionManager {
    var authToken: String? = null
}

// --- DTOs (Data Transfer Objects) SEGUNDO CONTRATO API REST ---

// Auth
data class AuthTokenRequest(
    val username: String,
    val password: String
)

data class AuthTokenResponse(
    val token: String
)

data class RegistroRequest(
    val username: String,
    val email: String,
    val password: String,
    @SerializedName("first_name") val firstName: String = "",
    @SerializedName("last_name") val lastName: String = "",
    val rol: String = "DONOR"
)

data class ProfileUpdateRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String = ""
)

data class PasswordResetRequest(
    val email: String
)

data class UsuarioDto(
    val id: Long,
    val username: String,
    val email: String,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    val rol: String? = null,
    @SerializedName("foto_perfil_url") val fotoPerfilUrl: String? = null
)

data class RegistroResponse(
    val token: String,
    val usuario: UsuarioDto
)

// Productos
data class ProductoDto(
    val id: String,
    val nombre: String,
    val precio: Int,
    val categoria: String,
    val descripcion: String,
    @SerializedName("nota_impacto") val notaImpacto: String = "",
    @SerializedName("es_popular") val esPopular: Boolean = false,
    @SerializedName("imagen_url") val imagenUrl: String? = null
)

// Programas
data class ProgramaDto(
    val id: String,
    val titulo: String,
    val categoria: String,
    val descripcion: String,
    @SerializedName("publico_objetivo") val publicoObjetivo: String = "",
    val duracion: String = "",
    val insignia: String = ""
)

// Historias de Éxito
data class HistoriaExitoDto(
    val id: String,
    val titulo: String,
    val protagonista: String,
    val cita: String,
    @SerializedName("texto_historia") val textoHistoria: String = "",
    @SerializedName("insignia_impacto") val insigniaImpacto: String = "",
    val anio: String = ""
)

// Registros de Interés
data class RegistroInteresDto(
    val id: Long? = null,
    @SerializedName("nombre_completo") val nombreCompleto: String,
    val email: String,
    val telefono: String? = null,
    val organizacion: String? = null,
    @SerializedName("tipo_colaboracion") val tipoColaboracion: String,
    val mensaje: String? = null,
    val contactado: Boolean = false,
    @SerializedName("fecha_creacion") val fechaCreacion: String? = null
)

data class ActualizarContactadoRequest(
    val contactado: Boolean = true
)

inline fun <reified T> parseFlexibleList(jsonElement: JsonElement?): List<T> {
    if (jsonElement == null || jsonElement.isJsonNull) return emptyList()
    val gson = Gson()
    return try {
        if (jsonElement.isJsonArray) {
            val type = object : TypeToken<List<T>>() {}.type
            gson.fromJson<List<T>>(jsonElement, type) ?: emptyList()
        } else if (jsonElement.isJsonObject) {
            val obj = jsonElement.asJsonObject
            if (obj.has("results") && obj.get("results").isJsonArray) {
                val type = object : TypeToken<List<T>>() {}.type
                gson.fromJson<List<T>>(obj.get("results"), type) ?: emptyList()
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }
    } catch (e: Exception) {
        emptyList()
    }
}

// --- INTERFAZ ---

interface DjangoApiService {

    // --- PRODUCTOS ---
    @GET("productos/")
    suspend fun getProductos(): Response<JsonElement>

    @GET("productos/{id}/")
    suspend fun getProductoDetalle(@Path("id") id: String): Response<ProductoDto>

    // --- PROGRAMAS ---
    @GET("programas/")
    suspend fun getProgramas(): Response<JsonElement>

    @GET("programas/{id}/")
    suspend fun getProgramaDetalle(@Path("id") id: String): Response<ProgramaDto>

    // --- HISTORIAS DE ÉXITO ---
    @GET("historias-exito/")
    suspend fun getHistoriasExito(): Response<JsonElement>

    @GET("historias-exito/{id}/")
    suspend fun getHistoriaExitoDetalle(@Path("id") id: String): Response<HistoriaExitoDto>

    // --- REGISTROS DE INTERÉS ---
    @POST("registros-interes/")
    suspend fun crearRegistroInteres(@Body dto: RegistroInteresDto): Response<RegistroInteresDto>

    @GET("registros-interes/")
    suspend fun getRegistrosInteres(): Response<JsonElement>

    @GET("registros-interes/{id}/")
    suspend fun getRegistroInteresDetalle(@Path("id") id: Long): Response<RegistroInteresDto>

    @PATCH("registros-interes/{id}/")
    suspend fun actualizarRegistroInteres(
        @Path("id") id: Long,
        @Body request: ActualizarContactadoRequest
    ): Response<RegistroInteresDto>

    @DELETE("registros-interes/{id}/")
    suspend fun eliminarRegistroInteres(@Path("id") id: Long): Response<Unit>

    // --- PRODUCTOS (CRUD Admin Staff) ---
    @POST("productos/")
    suspend fun crearProducto(@Body producto: ProductoDto): Response<ProductoDto>

    @PUT("productos/{id}/")
    suspend fun actualizarProducto(@Path("id") id: String, @Body producto: ProductoDto): Response<ProductoDto>

    @DELETE("productos/{id}/")
    suspend fun eliminarProducto(@Path("id") id: String): Response<Unit>

    // --- PROGRAMAS (CRUD Admin Staff) ---
    @POST("programas/")
    suspend fun crearPrograma(@Body programa: ProgramaDto): Response<ProgramaDto>

    @PUT("programas/{id}/")
    suspend fun actualizarPrograma(@Path("id") id: String, @Body programa: ProgramaDto): Response<ProgramaDto>

    @DELETE("programas/{id}/")
    suspend fun eliminarPrograma(@Path("id") id: String): Response<Unit>

    // --- HISTORIAS DE ÉXITO (CRUD Admin Staff) ---
    @POST("historias-exito/")
    suspend fun crearHistoriaExito(@Body historia: HistoriaExitoDto): Response<HistoriaExitoDto>

    @PUT("historias-exito/{id}/")
    suspend fun actualizarHistoriaExito(@Path("id") id: String, @Body historia: HistoriaExitoDto): Response<HistoriaExitoDto>

    @DELETE("historias-exito/{id}/")
    suspend fun eliminarHistoriaExito(@Path("id") id: String): Response<Unit>

    // --- AUTENTICACIÓN ---
    @POST("auth/registro/")
    suspend fun registrarCuenta(@Body request: RegistroRequest): Response<RegistroResponse>

    @POST("auth/token/")
    suspend fun obtenerToken(@Body request: AuthTokenRequest): Response<AuthTokenResponse>

    @GET("auth/yo/")
    suspend fun getPerfilAutenticado(): Response<UsuarioDto>

    @PATCH("auth/yo/")
    suspend fun actualizarPerfil(@Body request: ProfileUpdateRequest): Response<UsuarioDto>

    @Multipart
    @PATCH("auth/yo/")
    suspend fun actualizarFotoPerfil(
        @Part fotoPerfil: MultipartBody.Part
    ): Response<UsuarioDto>

    @POST("auth/password-reset/")
    suspend fun solicitarRecuperacionPassword(
        @Body request: PasswordResetRequest
    ): Response<Unit>
}

// --- SINGLETON RETROFIT CLIENT ---

object RetrofitClient {

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
        SessionManager.authToken?.let { token ->
            if (token.isNotBlank()) {
                builder.header("Authorization", "Token $token")
            }
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BASIC
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    val apiService: DjangoApiService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DjangoApiService::class.java)
    }
}
