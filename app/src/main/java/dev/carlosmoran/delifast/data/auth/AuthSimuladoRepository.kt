package dev.carlosmoran.delifast.data.auth

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Sesión simulada para probar la app sin Supabase (AUTH_MOCK=true).
 * Acepta cualquier email con una contraseña de 6 caracteres o más.
 * La sesión se pierde al cerrar la app.
 */
class AuthSimuladoRepository : AuthRepository {

    private val _estado = MutableStateFlow<EstadoSesion>(EstadoSesion.SinSesion)
    override val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    override fun tokenActual(): String? =
        if (_estado.value is EstadoSesion.ConSesion) "token-simulado" else null

    override suspend fun iniciarSesion(email: String, contrasena: String) {
        delay(600) // simula la espera de la red
        require(contrasena.length >= 6) { "Email o contraseña incorrectos" }
        _estado.value = EstadoSesion.ConSesion(email = email, nombre = "Carlos")
    }

    override suspend fun registrarse(nombre: String, email: String, contrasena: String, telefono: String?): Boolean {
        delay(600)
        _estado.value = EstadoSesion.ConSesion(email = email, nombre = nombre)
        return true
    }

    override suspend fun recuperarContrasena(email: String) {
        delay(600)
    }

    override suspend fun cerrarSesion() {
        _estado.value = EstadoSesion.SinSesion
    }
}
