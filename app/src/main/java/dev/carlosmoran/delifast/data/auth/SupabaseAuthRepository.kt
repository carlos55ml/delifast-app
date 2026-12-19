package dev.carlosmoran.delifast.data.auth

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Sesión real con Supabase Auth (librería supabase-kt).
 * La librería guarda la sesión en el móvil y renueva el token sola.
 */
class SupabaseAuthRepository(
    private val supabase: SupabaseClient,
) : AuthRepository {

    private val auth get() = supabase.auth
    private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Traducimos el estado de la librería a nuestro EstadoSesion.
    override val estado: StateFlow<EstadoSesion> = auth.sessionStatus
        .map { status ->
            when (status) {
                is SessionStatus.Authenticated -> {
                    val usuario = status.session.user
                    EstadoSesion.ConSesion(
                        email = usuario?.email.orEmpty(),
                        nombre = usuario?.userMetadata?.get("nombre")?.jsonPrimitive?.content,
                    )
                }
                is SessionStatus.Initializing -> EstadoSesion.Cargando
                // RefreshFailure = no se pudo renovar el token (p. ej. sin red): se reintenta solo.
                is SessionStatus.RefreshFailure -> EstadoSesion.Cargando
                is SessionStatus.NotAuthenticated -> EstadoSesion.SinSesion
            }
        }
        .stateIn(ambito, SharingStarted.Eagerly, EstadoSesion.Cargando)

    override fun tokenActual(): String? = auth.currentAccessTokenOrNull()

    override suspend fun iniciarSesion(email: String, contrasena: String) {
        auth.signInWith(Email) {
            this.email = email
            this.password = contrasena
        }
    }

    override suspend fun registrarse(nombre: String, email: String, contrasena: String, telefono: String?): Boolean {
        auth.signUpWith(Email) {
            this.email = email
            this.password = contrasena
            // El trigger crear_perfil de la V1 lee "nombre" y "telefono" de estos metadatos.
            data = buildJsonObject {
                put("nombre", nombre)
                if (!telefono.isNullOrBlank()) put("telefono", telefono)
            }
        }
        // Con la confirmación de email activada, Supabase crea el usuario pero no abre sesión
        // hasta que pulsa el enlace del correo.
        return auth.currentSessionOrNull() != null
    }

    override suspend fun recuperarContrasena(email: String) {
        auth.resetPasswordForEmail(email)
    }

    override suspend fun cerrarSesion() {
        auth.signOut()
    }
}
