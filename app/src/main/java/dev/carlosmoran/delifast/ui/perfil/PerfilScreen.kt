package dev.carlosmoran.delifast.ui.perfil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.auth.AuthRepository
import dev.carlosmoran.delifast.data.mock.DatosSimulados
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.Perfil
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.MensajeError
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// 08 Perfil (RF-04): datos del cliente, sus direcciones (añadir y editar) y cerrar sesión.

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

    /** Se llama cada vez que se entra en la pantalla, para ver las direcciones al día. */
    fun cargar() {
        viewModelScope.launch {
            // La ruedecita solo la primera vez; al volver se actualiza sin parpadeo.
            _estado.update { it.copy(cargando = it.perfil == null, error = null) }
            try {
                val perfil = perfilRepository.obtenerPerfil()
                // La predeterminada, la primera.
                val direcciones = perfilRepository.listarDirecciones().sortedByDescending { it.predeterminada }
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

/**
 * @param aviso mensaje que deja el formulario de dirección al volver ("Dirección eliminada").
 * @param onAvisoMostrado se llama tras enseñarlo, para no repetirlo.
 */
@Composable
fun PerfilScreen(
    onNuevaDireccion: () -> Unit,
    onEditarDireccion: (Long) -> Unit,
    aviso: String? = null,
    onAvisoMostrado: () -> Unit = {},
    viewModel: PerfilViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val ambito = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.cargar() }
    LaunchedEffect(aviso) {
        if (aviso != null) {
            // El aviso se enseña en un ámbito aparte: al borrarlo (onAvisoMostrado) este
            // LaunchedEffect se cancela, y si lo mostrara él, el aviso desaparecería al instante.
            ambito.launch { snackbar.showSnackbar(aviso) }
            onAvisoMostrado()
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BarraSuperior("Mi perfil", onAtras = null)
            val perfil = estado.perfil
            when {
                estado.cargando -> Cargando()
                estado.error != null -> MensajeError(estado.error!!, viewModel::cargar)
                perfil != null -> ContenidoPerfil(
                    perfil = perfil,
                    direcciones = estado.direcciones,
                    onNuevaDireccion = onNuevaDireccion,
                    onEditarDireccion = onEditarDireccion,
                    onCerrarSesion = viewModel::cerrarSesion,
                )
            }
        }
        // Aviso de Figma 08b: oscuro, abajo, encima de la barra inferior.
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp))
    }
}

@Composable
private fun ContenidoPerfil(
    perfil: Perfil,
    direcciones: List<Direccion>,
    onNuevaDireccion: () -> Unit,
    onEditarDireccion: (Long) -> Unit,
    onCerrarSesion: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Tarjeta {
            Column(Modifier.padding(16.dp)) {
                Text(perfil.nombre, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Texto(perfil.email)
                Texto(perfil.telefono ?: "Sin teléfono: añádelo para poder pedir")
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Mis direcciones", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onNuevaDireccion) {
                Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Añadir", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            }
        }

        if (direcciones.isEmpty()) {
            Texto("Aún no tienes direcciones. Añade una para poder hacer pedidos.")
        }
        direcciones.forEach { direccion ->
            TarjetaDireccion(direccion, onClick = { onEditarDireccion(direccion.id) })
        }

        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = onCerrarSesion,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text("Cerrar sesión", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Componente "Tarjeta dirección" de Figma: alias, etiqueta "Predeterminada", dirección y lápiz. */
@Composable
private fun TarjetaDireccion(direccion: Direccion, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(direccion.alias, style = MaterialTheme.typography.titleSmall)
                    if (direccion.predeterminada) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Predeterminada",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Texto(direccion.textoCompleto)
            }
            Spacer(Modifier.width(12.dp))
            Icon(Icons.Outlined.Edit, contentDescription = "Editar ${direccion.alias}")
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
    ) { contenido() }
}

@Composable
private fun Texto(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview(showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun PerfilPreview() {
    DeliFastTheme {
        ContenidoPerfil(DatosSimulados.perfil, DatosSimulados.direcciones, {}, {}, {})
    }
}
