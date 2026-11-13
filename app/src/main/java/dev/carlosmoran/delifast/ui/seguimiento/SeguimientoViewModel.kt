package dev.carlosmoran.delifast.ui.seguimiento

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.domain.model.Pedido
import dev.carlosmoran.delifast.ui.navigation.RutaSeguimiento
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SeguimientoUiState(
    val pedido: Pedido? = null,
    val error: String? = null,
)

@HiltViewModel
class SeguimientoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pedidosRepository: PedidosRepository,
) : ViewModel() {

    private val pedidoId = savedStateHandle.toRoute<RutaSeguimiento>().pedidoId

    private val _estado = MutableStateFlow(SeguimientoUiState())
    val estado: StateFlow<SeguimientoUiState> = _estado.asStateFlow()

    private var escucha: Job? = null

    init {
        seguir()
    }

    /** Empieza a escuchar los cambios del pedido. Cada versión nueva repinta la pantalla. */
    fun seguir() {
        escucha?.cancel()
        _estado.update { it.copy(error = null) }
        escucha = viewModelScope.launch {
            pedidosRepository.seguirPedido(pedidoId)
                .catch { e -> _estado.update { it.copy(error = e.mensajeParaUsuario()) } }
                .collect { pedido -> _estado.update { it.copy(pedido = pedido) } }
        }
    }
}
