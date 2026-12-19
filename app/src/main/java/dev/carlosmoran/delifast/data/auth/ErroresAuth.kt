package dev.carlosmoran.delifast.data.auth

import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException

/**
 * Traduce los errores de Supabase Auth a un mensaje para el usuario.
 * El resto de errores (API, red...) los traduce [mensajeParaUsuario].
 */
fun Throwable.mensajeAuth(): String = when (this) {
    is AuthRestException -> when (errorCode) {
        AuthErrorCode.InvalidCredentials -> "Email o contraseña incorrectos"
        AuthErrorCode.EmailNotConfirmed -> "Confirma tu email con el enlace que te hemos enviado antes de entrar."
        AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists -> "Ya hay una cuenta con ese email. Inicia sesión."
        AuthErrorCode.WeakPassword -> "La contraseña es demasiado débil. Prueba con una más larga."
        AuthErrorCode.OverEmailSendRateLimit, AuthErrorCode.OverRequestRateLimit ->
            "Demasiados intentos seguidos. Espera un poco y vuelve a probar."
        else -> errorDescription.ifBlank { "No se ha podido completar. Inténtalo de nuevo." }
    }
    is HttpRequestException -> "No hay conexión con el servidor. Revisa tu conexión a internet."
    else -> mensajeParaUsuario()
}
