package dev.carlosmoran.delifast.data.repository

import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

/** Una línea del carrito: producto, cantidad y la nota opcional para el local. */
data class LineaCarrito(
    val producto: Producto,
    val cantidad: Int,
    val nota: String? = null,
) {
    val importe: Double get() = producto.precio * cantidad
}

/** El carrito entero. Solo puede tener productos de UN negocio (RF-07). */
data class Carrito(
    val negocio: Negocio? = null,
    val lineas: List<LineaCarrito> = emptyList(),
) {
    val estaVacio: Boolean get() = lineas.isEmpty()
    val numeroProductos: Int get() = lineas.sumOf { it.cantidad }

    // Se suma en céntimos (números enteros) para evitar errores de decimales tipo 0.1 + 0.2.
    val subtotal: Double get() = lineas.sumOf { (it.importe * 100).roundToLong() } / 100.0
    val gastosEnvio: Double get() = if (estaVacio) 0.0 else negocio?.gastosEnvio ?: 0.0
    val total: Double get() = subtotal + gastosEnvio
    val faltaParaMinimo: Double get() = ((negocio?.pedidoMinimo ?: 0.0) - subtotal).coerceAtLeast(0.0)
}

/**
 * Guarda el carrito en memoria mientras la app está abierta.
 *
 * @Singleton: Hilt crea UNA sola instancia para toda la app, así la pantalla de
 * producto, la de carrito y la barra inferior comparten el mismo carrito.
 */
@Singleton
class CarritoRepository @Inject constructor() {

    // MutableStateFlow: valor observable que solo se cambia desde aquí dentro.
    private val _carrito = MutableStateFlow(Carrito())
    // Hacia fuera se expone de solo lectura.
    val carrito: StateFlow<Carrito> = _carrito.asStateFlow()

    /**
     * Añade un producto. Si el carrito tenía productos de OTRO negocio, se vacía
     * primero (la pantalla avisa antes al cliente con [esDeOtroNegocio]).
     */
    fun anadir(negocio: Negocio, producto: Producto, cantidad: Int, nota: String?) {
        _carrito.update { actual ->
            val base = if (actual.negocio?.id == negocio.id) actual else Carrito(negocio = negocio)
            val existente = base.lineas.find { it.producto.id == producto.id && it.nota == nota }
            val lineas = if (existente != null) {
                base.lineas.map { if (it === existente) it.copy(cantidad = it.cantidad + cantidad) else it }
            } else {
                base.lineas + LineaCarrito(producto, cantidad, nota?.takeIf { it.isNotBlank() })
            }
            base.copy(lineas = lineas)
        }
    }

    fun esDeOtroNegocio(negocioId: Long): Boolean {
        val actual = _carrito.value
        return !actual.estaVacio && actual.negocio?.id != negocioId
    }

    /** Suma (o resta, con un número negativo) unidades a una línea. Si llega a 0 se quita. */
    fun cambiarCantidad(linea: LineaCarrito, diferencia: Int) {
        _carrito.update { actual ->
            val lineas = actual.lineas.mapNotNull {
                if (it == linea) it.copy(cantidad = it.cantidad + diferencia).takeIf { l -> l.cantidad > 0 } else it
            }
            if (lineas.isEmpty()) Carrito() else actual.copy(lineas = lineas)
        }
    }

    fun vaciar() {
        _carrito.value = Carrito()
    }
}
