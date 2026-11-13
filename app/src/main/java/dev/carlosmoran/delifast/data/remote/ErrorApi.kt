package dev.carlosmoran.delifast.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

/** Cuerpo de error del backend (ProblemDetail, RFC 9457). Solo leemos lo que usamos. */
@Serializable
private data class Problema(
    val status: Int? = null,
    val title: String? = null,
    val detail: String? = null,
    val errores: List<String>? = null,
)

private val json = Json { ignoreUnknownKeys = true }

/**
 * Convierte cualquier error en un mensaje que se puede enseñar al usuario.
 * Se usa en los ViewModel: `catch (e: Exception) { mensaje = e.mensajeParaUsuario() }`.
 */
fun Throwable.mensajeParaUsuario(): String = when (this) {
    is HttpException -> {
        val cuerpo = response()?.errorBody()?.string()
        val problema = cuerpo?.let { runCatching { json.decodeFromString<Problema>(it) }.getOrNull() }
        problema?.detail
            ?: problema?.errores?.firstOrNull()
            ?: when (code()) {
                401 -> "Tu sesión ha caducado. Vuelve a iniciar sesión."
                403 -> "No tienes permiso para hacer esto."
                404 -> "No se ha encontrado."
                else -> "Error del servidor (${code()})."
            }
    }
    is IOException -> "No hay conexión con el servidor. Revisa tu conexión a internet."
    else -> message ?: "Ha ocurrido un error inesperado."
}
