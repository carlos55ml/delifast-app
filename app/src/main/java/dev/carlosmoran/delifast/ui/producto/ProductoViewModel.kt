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
import dev.carlosmoran.delifast.domain.model.GrupoOpciones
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
    /** (v0.20.0) Id del grupo → ids de las opciones elegidas. */
    val elecciones: Map<Long, Set<Long>> = emptyMap(),
    /** true si se edita una línea del carrito: el botón dice "Guardar". */
    val editando: Boolean = false,
) {
    /** La línea tal como iría al carrito: calcula suplementos (con las gratis) y extras. */
    private val linea: LineaCarrito?
        get() = producto?.let { p ->
            LineaCarrito(p, cantidad, extras = p.extras.filter { it.id in extras }, opciones = opcionesOrdenadas(p, elecciones))
        }
    val precioUnidad: Double get() = linea?.precioUnidad ?: 0.0
    val importe: Double get() = Math.round(precioUnidad * cantidad * 100) / 100.0

    /** Primer grupo que aún no llega a su mínimo ("Elige carne"), o null. */
    val faltaGrupo: GrupoOpciones?
        get() = producto?.grupos?.firstOrNull { elecciones[it.id].orEmpty().size < it.minimo }
    val puedeAnadir: Boolean get() = producto?.disponible == true && negocio?.abierto == true && faltaGrupo == null
}

/** Lo elegido en el orden de los grupos y de sus opciones, como lo devuelve el backend. */
fun opcionesOrdenadas(producto: Producto, elecciones: Map<Long, Set<Long>>): Map<Long, List<Long>> =
    producto.grupos.associate { g -> g.id to g.opciones.map { it.ingredienteId }.filter { it in elecciones[g.id].orEmpty() } }
        .filterValues { it.isNotEmpty() }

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
                        elecciones = producto.grupos.associate { g ->
                            val validas = g.opciones.filter { o -> o.disponible }.map { o -> o.ingredienteId }.toSet()
                            g.id to linea?.opciones?.get(g.id).orEmpty().filter { id -> id in validas }.take(g.maximo).toSet()
                        }.filterValues { ids -> ids.isNotEmpty() },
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

    /**
     * Marca o desmarca una opción. En "elige 1" cambia la elegida (si es opcional, volver a
     * tocarla la quita); con varias, no deja pasar del máximo. Las agotadas no se marcan.
     */
    fun alternarOpcion(grupoId: Long, ingredienteId: Long) = _estado.update { e ->
        val g = e.producto?.grupos?.find { it.id == grupoId } ?: return@update e
        val opcion = g.opciones.find { it.ingredienteId == ingredienteId } ?: return@update e
        val actual = e.elecciones[grupoId].orEmpty()
        val nueva = when {
            ingredienteId in actual -> if (g.minimo == 1 && g.maximo == 1) actual else actual - ingredienteId
            !opcion.disponible -> return@update e
            g.eligeUna -> setOf(ingredienteId)
            actual.size >= g.maximo -> return@update e
            else -> actual + ingredienteId
        }
        e.copy(elecciones = e.elecciones + (grupoId to nueva))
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
        val opciones = opcionesOrdenadas(producto, e.elecciones)
        if (e.faltaGrupo != null) return
        val nota = e.nota.trim().ifBlank { null }
        val clave = ruta.lineaCarrito
        if (e.editando && clave != null) {
            carrito.reemplazar(clave, LineaCarrito(producto, e.cantidad, nota, sin, extras, opciones))
        } else {
            carrito.anadir(negocio, producto, e.cantidad, nota, sin, extras, opciones)
        }
        _estado.update { it.copy(anadido = true) }
    }
}
