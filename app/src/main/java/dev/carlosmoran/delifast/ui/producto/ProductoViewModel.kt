package dev.carlosmoran.delifast.ui.producto

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import dev.carlosmoran.delifast.data.repository.LineaCarrito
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
    /** Ids de los ingredientes de base quitados (desmarcados). */
    val sin: Set<Long> = emptySet(),
    /** Ids de los extras marcados. */
    val extras: Set<Long> = emptySet(),
    /** true si se edita una línea del carrito: el botón dice "Guardar". */
    val editando: Boolean = false,
) {
    val precioUnidad: Double
        get() = (producto?.precio ?: 0.0) + (producto?.extras.orEmpty().filter { it.id in extras }.sumOf { it.precio })
    val importe: Double get() = Math.round(precioUnidad * cantidad * 100) / 100.0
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
                // Al editar desde el carrito se parte de lo que tenía la línea. Lo que ya no
                // existe en la carta (o está agotado) no se vuelve a marcar.
                val linea = ruta.lineaCarrito?.let(carrito::linea)
                val idsBase = producto.ingredientes.map { it.id }.toSet()
                val idsExtras = producto.extras.filter { it.disponible }.map { it.id }.toSet()
                _estado.update {
                    it.copy(
                        cargando = false,
                        negocio = carta.negocio,
                        producto = producto,
                        editando = linea != null,
                        cantidad = linea?.cantidad ?: it.cantidad,
                        nota = linea?.nota ?: it.nota,
                        sin = linea?.sin.orEmpty().map { s -> s.id }.filter { id -> id in idsBase }.toSet(),
                        extras = linea?.extras.orEmpty().map { e -> e.id }.filter { id -> id in idsExtras }.toSet(),
                    )
                }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    fun mas() = _estado.update { it.copy(cantidad = it.cantidad + 1) }
    fun menos() = _estado.update { it.copy(cantidad = (it.cantidad - 1).coerceAtLeast(1)) }
    fun onNota(texto: String) = _estado.update { it.copy(nota = texto.take(200)) }

    /** Marcar o desmarcar un ingrediente de base (desmarcado = quitado). */
    fun alternarIngrediente(id: Long) = _estado.update { it.copy(sin = if (id in it.sin) it.sin - id else it.sin + id) }

    fun alternarExtra(id: Long) = _estado.update { e ->
        val extra = e.producto?.extras?.find { it.id == id }
        if (extra == null || !extra.disponible) e else e.copy(extras = if (id in e.extras) e.extras - id else e.extras + id)
    }

    fun anadir() {
        if (!_estado.value.editando && carrito.esDeOtroNegocio(ruta.negocioId)) {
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
        // En el orden del producto, como los devuelve el backend.
        val sin = producto.ingredientes.filter { it.id in e.sin }
        val extras = producto.extras.filter { it.id in e.extras && it.disponible }
        val nota = e.nota.trim().ifBlank { null }
        val clave = ruta.lineaCarrito
        if (e.editando && clave != null) {
            carrito.reemplazar(clave, LineaCarrito(producto, e.cantidad, nota, sin, extras))
        } else {
            carrito.anadir(negocio, producto, e.cantidad, nota, sin, extras)
        }
        _estado.update { it.copy(anadido = true) }
    }
}
