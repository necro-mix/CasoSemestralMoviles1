package com.example.casosemestral.repository

import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

/**
 * Clase base de los repositorios. Concentra el manejo de excepciones de red,
 * para que ninguna subclase (ni el ViewModel) tenga que repetir los try-catch.
 *
 * @param onError recibe la excepción y su origen, para guardarla en el registro de errores.
 */
abstract class BaseRepository(private val onError: (Throwable, String) -> Unit) {

    /** Nombre con el que se identifican los errores de cada repositorio. */
    protected abstract val name: String

    /**
     * Para respuestas que traen datos. [transform] los convierte al modelo de la app,
     * y va dentro del try porque también falla si el servidor omite un campo obligatorio.
     */
    protected suspend fun <T, R> request(
        action: String,
        call: suspend () -> Response<T>,
        transform: (T) -> R
    ): ApiResult<R> = execute(action, call) { response ->
        response.body()?.let { ApiResult.Success(transform(it)) } ?: ApiResult.InvalidResponse
    }

    /** Para respuestas cuyo contenido no interesa, por ejemplo al eliminar (204). */
    protected suspend fun <T> requestWithoutBody(
        action: String,
        call: suspend () -> Response<T>
    ): ApiResult<Unit> = execute(action, call) { ApiResult.Success(Unit) }

    private suspend fun <T, R> execute(
        action: String,
        call: suspend () -> Response<T>,
        onSuccess: (Response<T>) -> ApiResult<R>
    ): ApiResult<R> = try {
        val response = call()
        if (response.isSuccessful) {
            onSuccess(response)
        } else {
            ApiResult.HttpError(response.code(), response.errorBody()?.string().orEmpty())
        }
    } catch (e: CancellationException) {
        throw e // La pantalla se cerró: no es un error
    } catch (e: IOException) {
        onError(e, "${name}_$action")
        ApiResult.NoConnection
    } catch (e: RuntimeException) {
        // JSON mal formado o campos obligatorios ausentes
        onError(e, "${name}_$action")
        ApiResult.InvalidResponse
    }
}
