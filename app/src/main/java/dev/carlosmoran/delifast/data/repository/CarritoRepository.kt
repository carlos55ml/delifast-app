package dev.carlosmoran.delifast.data.repository

import dev.carlosmoran.delifast.domain.model.Extra
import dev.carlosmoran.delifast.domain.model.GrupoOpciones
import dev.carlosmoran.delifast.domain.model.IngredienteBase
import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.Producto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

/**
 * Una línea del carrito: producto, cantidad, la nota opcional para el local, (v0.20.0) lo
 * elegido en cada grupo de opciones y (v0.19.0) los ingredientes quitados y los extras
 * añadidos. Dos líneas son la misma solo si coincide todo eso ([clave]).
 */
data class LineaCarrito(
    val producto: Producto,
    val cantidad: Int,
    val nota: String? = null,
    val sin: List<IngredienteBase> = emptyList(),
    val extras: List<Extra> = emptyList(),
    /** Id del grupo → ids de los ingredientes elegidos, en el orden del grupo. */
    val opciones: Map<Long, List<Long>> = emptyMap(),
) {
    /** Las opciones elegidas con lo que se paga por cada una (las "gratis" más caras, a 0). */
    val opcionesElegidas: List<Triple<GrupoOpciones, String, Double>>
        get() = producto.grupos.flatMap { g ->
            val ids = opciones[g.id].orEmpty()
            val elegidas = g.opciones.filter { it.ingredienteId in ids }
            val precios = g.precios(elegidas)
            elegidas.map { Triple(g, it.nombre, precios[it.ingredienteId] ?: 0.0) }
        }

    /** Precio de una unidad: producto + suplementos + extras (igual que lo calcula el backend). */
    val precioUnidad: Double
        get() = Math.round((producto.precio + opcionesElegidas.sumOf { it.third } + extras.sumOf { it.precio }) * 100) / 100.0
    val importe: Double get() = precioUnidad * cantidad

    val clave: String
        get() = "${producto.id}|${opciones.filterValues { it.isNotEmpty() }.toSortedMap().mapValues { it.value.sorted() }}|" +
            "${sin.map { it.id }.sorted()}|${extras.map { it.id }.sorted()}|${nota.orEmpty()}"

    /** "Carne: Pollo", "Sin cebolla", "+ Bacon (1,00 €)": lo que se enseña debajo del nombre. */
    val cambios: List<String>
        get() = opcionesElegidas.map { (g, nombre, precio) -> "${g.nombre}: $nombre" + if (precio > 0) " (${euros(precio)})" else "" } +
            sin.map { "Sin ${it.nombre.lowercase()}" } +
            extras.map { "+ ${it.nombre} (${euros(it.precio)})" }

    private fun euros(n: Double) = "${"%.2f".format(n).replace('.', ',')} €"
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
    fun anadir(
        negocio: Negocio,
        producto: Producto,
        cantidad: Int,
        nota: String?,
        sin: List<IngredienteBase> = emptyList(),
        extras: List<Extra> = emptyList(),
        opciones: Map<Long, List<Long>> = emptyMap(),
    ) {
        val nueva = LineaCarrito(producto, cantidad, nota?.takeIf { it.isNotBlank() }, sin, extras, opciones)
        _carrito.update { actual ->
            val base = if (actual.negocio?.id == negocio.id) actual else Carrito(negocio = negocio)
            base.copy(lineas = juntar(base.lineas, nueva))
        }
    }

    /**
     * Sustituye la línea [clave] (editada desde el carrito) por otra. Si la nueva queda igual
     * que otra línea que ya había, se suman.
     */
    fun reemplazar(clave: String, nueva: LineaCarrito) {
        _carrito.update { actual ->
            val i = actual.lineas.indexOfFirst { it.clave == clave }
            if (i < 0) return@update actual
            val sinLaVieja = actual.lineas.toMutableList().apply { removeAt(i) }
            val igual = sinLaVieja.indexOfFirst { it.clave == nueva.clave }
            val lineas = if (igual >= 0) {
                sinLaVieja.mapIndexed { j, l -> if (j == igual) l.copy(cantidad = l.cantidad + nueva.cantidad) else l }
            } else {
                sinLaVieja.toMutableList().apply { add(i, nueva) } // en el mismo sitio
            }
            actual.copy(lineas = lineas)
        }
    }

    fun linea(clave: String): LineaCarrito? = _carrito.value.lineas.find { it.clave == clave }

    private fun juntar(lineas: List<LineaCarrito>, nueva: LineaCarrito): List<LineaCarrito> =
        if (lineas.any { it.clave == nueva.clave }) {
            lineas.map { if (it.clave == nueva.clave) it.copy(cantidad = it.cantidad + nueva.cantidad) else it }
        } else {
            lineas + nueva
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
