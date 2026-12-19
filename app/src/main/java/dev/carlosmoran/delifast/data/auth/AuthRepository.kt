package dev.carlosmoran.delifast.data.auth

import kotlinx.coroutines.flow.StateFlow

/** En qué punto está la sesión del usuario. "sealed" = solo existen estos casos. */
sealed interface EstadoSesion {
    /** Aún se está leyendo la sesión guardada (al abrir la app). */
    data object Cargando : EstadoSesion
    data object SinSesion : EstadoSesion
    data class ConSesion(val email: String, val nombre: String?) : EstadoSesion
}

/**
 * Inicio de sesión, registro y recuperación de contraseña (RF-01, RF-02, RF-03).
 * Implementaciones: [SupabaseAuthRepository] (real) y [AuthSimuladoRepository] (sin Supabase).
 */
interface AuthRepository {
    val estado: StateFlow<EstadoSesion>

    /** Token JWT para mandar a la API en la cabecera Authorization. null si no hay sesión. */
    fun tokenActual(): String?

    suspend fun iniciarSesion(email: String, contrasena: String)
    /**
     * Crea la cuenta. Devuelve true si ya queda la sesión iniciada y false si antes hay que
     * confirmar el email (Supabase con "Confirm email" activado, como delifast-dev).
     */
    suspend fun registrarse(nombre: String, email: String, contrasena: String, telefono: String?): Boolean
    suspend fun recuperarContrasena(email: String)
    suspend fun cerrarSesion()
}
