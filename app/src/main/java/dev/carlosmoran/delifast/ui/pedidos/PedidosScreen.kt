package dev.carlosmoran.delifast.ui.pedidos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.domain.model.Pedido
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.EtiquetaEstado
import dev.carlosmoran.delifast.ui.components.MensajeError
import dev.carlosmoran.delifast.ui.components.MensajeVacio
import dev.carlosmoran.delifast.ui.components.comoEuros
import dev.carlosmoran.delifast.ui.components.comoFecha
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Historial de pedidos (RF-10). Primera versión: lista y acceso al seguimiento.
// "Repetir pedido" queda para la issue #8.

data class PedidosUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val pedidos: List<Pedido> = emptyList(),
)

@HiltViewModel
class PedidosViewModel @Inject constructor(
    private val pedidosRepository: PedidosRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(PedidosUiState())
    val estado: StateFlow<PedidosUiState> = _estado.asStateFlow()

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = it.pedidos.isEmpty(), error = null) }
            try {
                val pedidos = pedidosRepository.listarMisPedidos()
                _estado.update { it.copy(cargando = false, pedidos = pedidos) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }
}

@Composable
fun PedidosScreen(
    onPedido: (Long) -> Unit,
    viewModel: PedidosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    // Recargamos cada vez que se entra en la pestaña, para ver los estados al día.
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(Modifier.fillMaxSize()) {
        BarraSuperior("Mis pedidos", onAtras = null)
        when {
            estado.cargando -> Cargando()
            estado.error != null -> MensajeError(estado.error!!, viewModel::cargar)
            estado.pedidos.isEmpty() -> MensajeVacio("Aún no has hecho ningún pedido", "Cuando pidas algo, lo verás aquí.")
            else -> LazyColumn(
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(estado.pedidos, key = { it.id }) { pedido ->
                    TarjetaPedido(pedido, onClick = { onPedido(pedido.id) })
                }
            }
        }
    }
}

@Composable
private fun TarjetaPedido(pedido: Pedido, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(pedido.negocio.nombre, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                EtiquetaEstado(pedido.estado)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "#${pedido.codigo} · ${pedido.fechaCreacion.comoFecha()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "${pedido.lineas.sumOf { it.cantidad }} productos · ${pedido.total.comoEuros()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
