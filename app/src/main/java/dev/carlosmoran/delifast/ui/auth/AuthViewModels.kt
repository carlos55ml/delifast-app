package dev.carlosmoran.delifast.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.auth.AuthRepository
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ViewModels de las pantallas de acceso. Patrón que siguen TODAS las pantallas:
//   1. Un data class XxxUiState con todo lo que la pantalla necesita pintar.
//   2. Un MutableStateFlow privado con ese estado y un StateFlow público de solo lectura.
//   3. Funciones públicas (eventos) que la pantalla llama: onEmail(), entrar()...
// La pantalla solo pinta el estado y avisa de lo que hace el usuario.

private fun emailValido(email: String) = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

// ---------------- Login (RF-02) ----------------

data class LoginUiState(
    val email: String = "",
    val contrasena: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
    val entrado: Boolean = false,
) {
    val puedeEnviar: Boolean get() = email.isNotBlank() && contrasena.isNotBlank() && !cargando
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    fun onEmail(valor: String) = _estado.update { it.copy(email = valor, error = null) }
    fun onContrasena(valor: String) = _estado.update { it.copy(contrasena = valor, error = null) }

    fun entrar() {
        val actual = _estado.value
        if (!emailValido(actual.email)) {
            _estado.update { it.copy(error = "Escribe un email válido") }
            return
        }
        // viewModelScope.launch: arranca una corrutina que se cancela sola si se cierra la pantalla.
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                auth.iniciarSesion(actual.email.trim(), actual.contrasena)
                _estado.update { it.copy(cargando = false, entrado = true) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = "Email o contraseña incorrectos") }
            }
        }
    }
}

// ---------------- Registro (RF-01) ----------------

data class RegistroUiState(
    val nombre: String = "",
    val email: String = "",
    val telefono: String = "",
    val contrasena: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
    val registrado: Boolean = false,
)

@HiltViewModel
class RegistroViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    fun onNombre(v: String) = _estado.update { it.copy(nombre = v, error = null) }
    fun onEmail(v: String) = _estado.update { it.copy(email = v, error = null) }
    fun onTelefono(v: String) = _estado.update { it.copy(telefono = v, error = null) }
    fun onContrasena(v: String) = _estado.update { it.copy(contrasena = v, error = null) }

    fun registrarse() {
        val e = _estado.value
        val error = when {
            e.nombre.isBlank() -> "Escribe tu nombre"
            !emailValido(e.email) -> "Escribe un email válido"
            e.contrasena.length < 6 -> "La contraseña debe tener al menos 6 caracteres"
            else -> null
        }
        if (error != null) {
            _estado.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                auth.registrarse(e.nombre.trim(), e.email.trim(), e.contrasena, e.telefono.trim())
                _estado.update { it.copy(cargando = false, registrado = true) }
            } catch (ex: Exception) {
                _estado.update { it.copy(cargando = false, error = ex.mensajeParaUsuario()) }
            }
        }
    }
}

// ---------------- Recuperar contraseña (RF-03) ----------------

data class RecuperarUiState(
    val email: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
    val enviado: Boolean = false,
)

@HiltViewModel
class RecuperarViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun onEmail(v: String) = _estado.update { it.copy(email = v, error = null) }

    fun enviar() {
        val email = _estado.value.email.trim()
        if (!emailValido(email)) {
            _estado.update { it.copy(error = "Escribe un email válido") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true) }
            try {
                auth.recuperarContrasena(email)
                _estado.update { it.copy(cargando = false, enviado = true) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }
}
