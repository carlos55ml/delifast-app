package dev.carlosmoran.delifast.ui.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.auth.AuthRepository
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.Perfil
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.MensajeError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Perfil (RF-04). Primera versión de solo lectura + cerrar sesión.
// Editar datos y gestionar direcciones queda para la issue #4.

data class PerfilUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val perfil: Perfil? = null,
    val direcciones: List<Direccion> = emptyList(),
)

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val perfilRepository: PerfilRepository,
    private val auth: AuthRepository,
    private val carrito: CarritoRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val perfil = perfilRepository.obtenerPerfil()
                val direcciones = perfilRepository.listarDirecciones()
                _estado.update { it.copy(cargando = false, perfil = perfil, direcciones = direcciones) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    /** Al cerrar sesión, la navegación vuelve sola al login (ver DeliFastNavHost). */
    fun cerrarSesion() {
        viewModelScope.launch {
            carrito.vaciar()
            auth.cerrarSesion()
        }
    }
}

@Composable
fun PerfilScreen(viewModel: PerfilViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        BarraSuperior("Mi perfil", onAtras = null)
        val perfil = estado.perfil
        when {
            estado.cargando -> Cargando()
            estado.error != null -> MensajeError(estado.error!!, viewModel::cargar)
            perfil != null -> Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Tarjeta {
                    Text(perfil.nombre, style = MaterialTheme.typography.titleMedium)
                    Texto(perfil.email)
                    perfil.telefono?.let { Texto(it) }
                }
                Text("Mis direcciones", style = MaterialTheme.typography.titleMedium)
                estado.direcciones.forEach { direccion ->
                    Tarjeta {
                        Text(
                            direccion.alias + if (direccion.predeterminada) " · predeterminada" else "",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Texto(direccion.textoCompleto)
                        direccion.indicaciones?.let { Texto(it) }
                    }
                }
                OutlinedButton(onClick = viewModel::cerrarSesion, modifier = Modifier.fillMaxWidth()) {
                    Text("Cerrar sesión", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun Tarjeta(contenido: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) { contenido() }
    }
}

@Composable
private fun Texto(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
