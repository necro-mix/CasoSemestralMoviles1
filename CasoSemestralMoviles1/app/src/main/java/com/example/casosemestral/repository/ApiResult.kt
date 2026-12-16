package com.example.casosemestral.repository

/** Resultado de una llamada a la API: o trae datos, o trae un tipo concreto de falla. */
sealed class ApiResult<out T> {

    data class Success<T>(val data: T) : ApiResult<T>()

    /** Toda falla sabe explicarse: cada subclase redefine su mensaje. */
    sealed class Failure : ApiResult<Nothing>() {
        abstract val message: String
    }

    /** El servidor respondió, pero con un código de error. */
    data class HttpError(val code: Int, val body: String) : Failure() {
        override val message: String
            get() = when (code) {
                401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
                403 -> "Tu cuenta no tiene permiso en el servidor para esta acción."
                404 -> "El servidor no encontró lo solicitado (404)."
                else -> "El servidor devolvió un error ($code)."
            }
    }

    /** No hubo respuesta: sin internet, servidor apagado o tiempo agotado. */
    data object NoConnection : Failure() {
        override val message = "No se pudo conectar con el servidor. Revisa tu conexión e inténtalo de nuevo."
    }

    /** Respondió, pero con datos vacíos o en un formato que la app no entiende. */
    data object InvalidResponse : Failure() {
        override val message = "El servidor envió una respuesta que la app no pudo leer."
    }
}
