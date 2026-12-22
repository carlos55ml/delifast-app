package dev.carlosmoran.delifast.ui.carrito

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.Carrito
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import dev.carlosmoran.delifast.data.repository.LineaCarrito
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.MetodoPago
import dev.carlosmoran.delifast.domain.model.NuevaLinea
import dev.carlosmoran.delifast.domain.model.NuevaOpcion
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que solo existe en esta pantalla (el carrito en sí vive en CarritoRepository). */
data class FormularioPedido(
    val direcciones: List<Direccion> = emptyList(),
    val direccionId: Long? = null,
    val metodoPago: MetodoPago = MetodoPago.EFECTIVO,
    val enviando: Boolean = false,
    val error: String? = null,
    val pedidoCreadoId: Long? = null,
)

data class CarritoUiState(
    val carrito: Carrito = Carrito(),
    val formulario: FormularioPedido = FormularioPedido(),
) {
    val direccion: Direccion? get() = formulario.direcciones.find { it.id == formulario.direccionId }

    /** Motivo por el que aún no se puede pedir, o null si se puede (RF-07, RF-08). */
    val motivoNoPedir: String?
        get() = when {
            carrito.estaVacio -> "El carrito está vacío"
            carrito.negocio?.abierto == false -> "El local está cerrado ahora mismo"
            carrito.faltaParaMinimo > 0 ->
                "Pedido mínimo: te faltan %.2f €".format(carrito.faltaParaMinimo).replace('.', ',')
            direccion == null -> "Añade una dirección de entrega con «+ Nueva»"
            else -> null
        }
}

@HiltViewModel
class CarritoViewModel @Inject constructor(
    private val carritoRepository: CarritoRepository,
    private val perfilRepository: PerfilRepository,
    private val pedidosRepository: PedidosRepository,
) : ViewModel() {

    private val formulario = MutableStateFlow(FormularioPedido())

    // combine: junta dos flujos en uno. Cada vez que cambia el carrito O el formulario,
    // se recalcula el estado de la pantalla.
    val estado: StateFlow<CarritoUiState> =
        combine(carritoRepository.carrito, formulario) { carrito, form -> CarritoUiState(carrito, form) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CarritoUiState())

    /**
     * Carga las direcciones del cliente. La pantalla la llama cada vez que aparece,
     * así se ve la dirección recién creada al volver del formulario.
     */
    fun cargarDirecciones() {
        viewModelScope.launch {
            try {
                val direcciones = perfilRepository.listarDirecciones()
                formulario.update { actual ->
                    // Si la elegida sigue existiendo se mantiene; si no, la predeterminada.
                    val elegida = direcciones.find { it.id == actual.direccionId }
                        ?: direcciones.find { it.predeterminada }
                        ?: direcciones.firstOrNull()
                    actual.copy(direcciones = direcciones, direccionId = elegida?.id)
                }
            } catch (e: Exception) {
                formulario.update { it.copy(error = e.mensajeParaUsuario()) }
            }
        }
    }

    fun cambiarCantidad(linea: LineaCarrito, diferencia: Int) = carritoRepository.cambiarCantidad(linea, diferencia)
    fun onMetodoPago(metodo: MetodoPago) = formulario.update { it.copy(metodoPago = metodo) }
    fun onDireccion(id: Long) = formulario.update { it.copy(direccionId = id) }

    fun realizarPedido() {
        val actual = estado.value
        if (actual.motivoNoPedir != null) return
        val negocio = actual.carrito.negocio ?: return
        val direccion = actual.direccion ?: return

        // La tabla pedidos tiene UNA nota: juntamos las notas de cada producto.
        val nota = actual.carrito.lineas
            .filter { it.nota != null }
            .joinToString("\n") { "${it.producto.nombre}: ${it.nota}" }
            .ifBlank { null }

        val pedido = NuevoPedido(
            negocioId = negocio.id,
            direccionId = direccion.id,
            metodoPago = actual.formulario.metodoPago,
            nota = nota,
            lineas = actual.carrito.lineas.map { l ->
                NuevaLinea(
                    productoId = l.producto.id,
                    cantidad = l.cantidad,
                    sin = l.sin.map { it.id }.ifEmpty { null },
                    extras = l.extras.map { it.id }.ifEmpty { null },
                    opciones = l.opciones.map { (grupoId, ids) -> NuevaOpcion(grupoId, ids) }.ifEmpty { null },
                )
            },
        )
        viewModelScope.launch {
            formulario.update { it.copy(enviando = true, error = null) }
            try {
                val creado = pedidosRepository.crearPedido(pedido)
                carritoRepository.vaciar()
                formulario.update { it.copy(enviando = false, pedidoCreadoId = creado.id) }
            } catch (e: Exception) {
                formulario.update { it.copy(enviando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    /** La pantalla ya ha navegado al seguimiento: limpiamos para no repetirlo. */
    fun navegacionHecha() = formulario.update { it.copy(pedidoCreadoId = null) }
}
