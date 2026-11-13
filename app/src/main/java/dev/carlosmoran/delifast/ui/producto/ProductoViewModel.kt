package dev.carlosmoran.delifast.ui.producto

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import dev.carlosmoran.delifast.data.repository.NegociosRepository
import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.Producto
import dev.carlosmoran.delifast.ui.navigation.RutaProducto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductoUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val negocio: Negocio? = null,
    val producto: Producto? = null,
    val cantidad: Int = 1,
    val nota: String = "",
    val confirmarCambio: Boolean = false,
    val anadido: Boolean = false,
) {
    val importe: Double get() = (producto?.precio ?: 0.0) * cantidad
    val puedeAnadir: Boolean get() = producto?.disponible == true && negocio?.abierto == true
}

@HiltViewModel
class ProductoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val negociosRepository: NegociosRepository,
    private val carrito: CarritoRepository,
) : ViewModel() {

    private val ruta = savedStateHandle.toRoute<RutaProducto>()

    private val _estado = MutableStateFlow(ProductoUiState())
    val estado: StateFlow<ProductoUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                // No hay endpoint de "un producto": se busca en la carta del negocio.
                val carta = negociosRepository.obtenerCarta(ruta.negocioId)
                val producto = carta.categorias.flatMap { it.productos }.first { it.id == ruta.productoId }
                _estado.update { it.copy(cargando = false, negocio = carta.negocio, producto = producto) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    fun mas() = _estado.update { it.copy(cantidad = it.cantidad + 1) }
    fun menos() = _estado.update { it.copy(cantidad = (it.cantidad - 1).coerceAtLeast(1)) }
    fun onNota(texto: String) = _estado.update { it.copy(nota = texto.take(200)) }

    fun anadir() {
        if (carrito.esDeOtroNegocio(ruta.negocioId)) {
            _estado.update { it.copy(confirmarCambio = true) }
        } else {
            anadirAlCarrito()
        }
    }

    fun confirmarCambio() {
        _estado.update { it.copy(confirmarCambio = false) }
        anadirAlCarrito()
    }

    fun cancelarCambio() = _estado.update { it.copy(confirmarCambio = false) }

    private fun anadirAlCarrito() {
        val e = _estado.value
        val negocio = e.negocio ?: return
        val producto = e.producto ?: return
        carrito.anadir(negocio, producto, e.cantidad, e.nota.trim().ifBlank { null })
        _estado.update { it.copy(anadido = true) }
    }
}
