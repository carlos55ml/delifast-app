package dev.carlosmoran.delifast.ui.negocio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import dev.carlosmoran.delifast.data.repository.NegociosRepository
import dev.carlosmoran.delifast.domain.model.Carta
import dev.carlosmoran.delifast.domain.model.Producto
import dev.carlosmoran.delifast.ui.navigation.RutaNegocio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NegocioUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val carta: Carta? = null,
    /** Producto pendiente de añadir si el carrito era de otro negocio (muestra un diálogo). */
    val confirmarCambioDe: Producto? = null,
    /** Mensaje corto tras añadir ("Añadido al carrito"). */
    val aviso: String? = null,
)

@HiltViewModel
class NegocioViewModel @Inject constructor(
    // SavedStateHandle guarda los argumentos de la ruta. toRoute() los convierte en RutaNegocio.
    savedStateHandle: SavedStateHandle,
    private val negociosRepository: NegociosRepository,
    private val carrito: CarritoRepository,
) : ViewModel() {

    private val negocioId = savedStateHandle.toRoute<RutaNegocio>().negocioId

    private val _estado = MutableStateFlow(NegocioUiState())
    val estado: StateFlow<NegocioUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val carta = negociosRepository.obtenerCarta(negocioId)
                _estado.update { it.copy(cargando = false, carta = carta) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    /** Botón "+" de la tarjeta: añade 1 unidad sin entrar al detalle. */
    fun anadirRapido(producto: Producto) {
        if (_estado.value.carta?.negocio?.abierto == false) {
            _estado.update { it.copy(aviso = "El local está cerrado ahora mismo") }
        } else if (carrito.esDeOtroNegocio(negocioId)) {
            _estado.update { it.copy(confirmarCambioDe = producto) }
        } else {
            anadir(producto)
        }
    }

    /** El cliente acepta vaciar el carrito del otro negocio. */
    fun confirmarCambio() {
        val producto = _estado.value.confirmarCambioDe ?: return
        _estado.update { it.copy(confirmarCambioDe = null) }
        anadir(producto)
    }

    fun cancelarCambio() = _estado.update { it.copy(confirmarCambioDe = null) }

    fun avisoMostrado() = _estado.update { it.copy(aviso = null) }

    private fun anadir(producto: Producto) {
        val negocio = _estado.value.carta?.negocio ?: return
        carrito.anadir(negocio, producto, cantidad = 1, nota = null)
        _estado.update { it.copy(aviso = "${producto.nombre} añadido al carrito") }
    }
}
