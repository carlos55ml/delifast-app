package dev.carlosmoran.delifast.ui.seguimiento

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.domain.model.EstadoIncidencia
import dev.carlosmoran.delifast.domain.model.Incidencia
import dev.carlosmoran.delifast.domain.model.Pedido
import dev.carlosmoran.delifast.ui.navigation.RutaSeguimiento
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    /** Incidencias que el cliente ha comunicado sobre este pedido (RF-12). */
    val incidencias: List<Incidencia> = emptyList(),
    /** Error al cargar las incidencias; no tapa el seguimiento. */
    val errorIncidencias: String? = null,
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
    private var escuchaIncidencias: Job? = null

    init {
        seguir()
        cargarIncidencias()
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

    /**
     * Carga las incidencias y, mientras alguna siga sin resolver, vuelve a preguntar cada
     * 15 s para que la respuesta del local aparezca sola (igual que el seguimiento del pedido).
     */
    fun cargarIncidencias() {
        escuchaIncidencias?.cancel()
        escuchaIncidencias = viewModelScope.launch {
            while (true) {
                try {
                    val incidencias = pedidosRepository.listarIncidencias(pedidoId)
                    _estado.update { it.copy(incidencias = incidencias, errorIncidencias = null) }
                    if (incidencias.none { it.estado != EstadoIncidencia.RESUELTA }) break
                } catch (e: Exception) {
                    _estado.update { it.copy(errorIncidencias = e.mensajeParaUsuario()) }
                    break
                }
                delay(15_000)
            }
        }
    }
}
