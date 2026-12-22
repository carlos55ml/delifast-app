package dev.carlosmoran.delifast.ui.incidencia

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.domain.model.NuevaIncidencia
import dev.carlosmoran.delifast.domain.model.TipoIncidencia
import dev.carlosmoran.delifast.ui.navigation.RutaIncidencia
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Máximo de la descripción en el contrato (NuevaIncidencia.descripcion). */
const val MAX_DESCRIPCION = 500

data class IncidenciaUiState(
    val tipo: TipoIncidencia? = null,
    val descripcion: String = "",
    val errorTipo: String? = null,
    val errorDescripcion: String? = null,
    /** Error que devuelve el backend al enviar (422 pedido rechazado...). */
    val error: String? = null,
    val enviando: Boolean = false,
    /** Cuando no es null, la pantalla vuelve al seguimiento y enseña este aviso. */
    val terminado: String? = null,
)

@HiltViewModel
class IncidenciaViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val pedidosRepository: PedidosRepository,
) : ViewModel() {

    private val pedidoId = savedStateHandle.toRoute<RutaIncidencia>().pedidoId

    private val _estado = MutableStateFlow(IncidenciaUiState())
    val estado: StateFlow<IncidenciaUiState> = _estado.asStateFlow()

    fun onTipo(tipo: TipoIncidencia) = _estado.update { it.copy(tipo = tipo, errorTipo = null, errorDescripcion = null) }

    fun onDescripcion(v: String) =
        _estado.update { it.copy(descripcion = v.take(MAX_DESCRIPCION), errorDescripcion = null) }

    fun enviar() {
        val e = _estado.value
        val tipo = e.tipo
        // Con "Otro problema" hace falta explicarlo; en el resto la descripción es opcional.
        val errorTipo = if (tipo == null) "Elige qué ha pasado" else null
        val errorDescripcion = if (tipo == TipoIncidencia.OTRA && e.descripcion.isBlank()) "Cuéntanos qué ha pasado" else null
        if (tipo == null || errorDescripcion != null) {
            _estado.update { it.copy(errorTipo = errorTipo, errorDescripcion = errorDescripcion) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            try {
                pedidosRepository.comunicarIncidencia(
                    pedidoId,
                    NuevaIncidencia(tipo, e.descripcion.trim().ifBlank { null }),
                )
                _estado.update { it.copy(enviando = false, terminado = "Incidencia enviada al local") }
            } catch (ex: Exception) {
                _estado.update { it.copy(enviando = false, error = ex.mensajeParaUsuario()) }
            }
        }
    }
}
