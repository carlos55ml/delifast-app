package dev.carlosmoran.delifast.data.mock

import dev.carlosmoran.delifast.data.repository.NegociosRepository
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.CambioEstado
import dev.carlosmoran.delifast.domain.model.DatosDireccion
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.EstadoIncidencia
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.domain.model.Incidencia
import dev.carlosmoran.delifast.domain.model.LineaPedido
import dev.carlosmoran.delifast.domain.model.Modificacion
import dev.carlosmoran.delifast.domain.model.TipoModificacion
import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.NegocioResumen
import dev.carlosmoran.delifast.domain.model.NuevaIncidencia
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import dev.carlosmoran.delifast.domain.model.Pedido
import dev.carlosmoran.delifast.domain.model.TipoIncidencia
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import kotlin.math.roundToLong

// Implementaciones simuladas: misma interfaz que las de la API, pero con datos en memoria.
// El delay() imita lo que tarda la red, para ver los indicadores de carga.
// Las reglas son las mismas que aplica el backend (contrato v0.8.0), para que la app
// se comporte igual con el simulador que con la API real.

private const val ESPERA_RED = 400L

/**
 * Error de una regla de negocio (lo que en la API real es un 400, 404 o 422).
 * Su mensaje es el que verá el usuario, igual que el "detail" del backend.
 */
class ErrorSimulado(mensaje: String) : Exception(mensaje)

class NegociosSimuladoRepository : NegociosRepository {
    /** Como el backend: solo la localidad pedida (si se indica), abiertos primero y luego por nombre. */
    override suspend fun listarNegocios(localidadId: Long?) =
        DatosSimulados.negocios
            .filter { localidadId == null || it.localidad.id == localidadId }
            .sortedWith(compareByDescending<Negocio> { it.abierto }.thenBy { it.nombre })
            .also { delay(ESPERA_RED) }

    override suspend fun obtenerCarta(negocioId: Long) =
        (DatosSimulados.carta(negocioId) ?: throw ErrorSimulado("No se ha encontrado el local."))
            .also { delay(ESPERA_RED) }
}

class PerfilSimuladoRepository : PerfilRepository {
    private val direcciones = DatosSimulados.direcciones
    private var siguienteId = 100L

    override suspend fun obtenerPerfil() = DatosSimulados.perfil.also { delay(ESPERA_RED) }
    override suspend fun listarLocalidades() = DatosSimulados.localidades.also { delay(ESPERA_RED) }

    override suspend fun listarDirecciones(): List<Direccion> {
        delay(ESPERA_RED)
        return direcciones.toList()
    }

    override suspend fun crearDireccion(datos: DatosDireccion): Direccion {
        delay(ESPERA_RED)
        validar(datos)
        // La primera dirección siempre queda como predeterminada.
        val nueva = datos.aDireccion(siguienteId++, predeterminada = datos.predeterminada || direcciones.isEmpty())
        if (nueva.predeterminada) desmarcarPredeterminada()
        direcciones.add(nueva)
        return nueva
    }

    override suspend fun editarDireccion(id: Long, datos: DatosDireccion): Direccion {
        delay(ESPERA_RED)
        validar(datos)
        val posicion = direcciones.indexOfFirst { it.id == id }
        if (posicion < 0) throw ErrorSimulado("No se ha encontrado la dirección.")
        val editada = datos.aDireccion(id, predeterminada = datos.predeterminada || direcciones[posicion].predeterminada)
        if (editada.predeterminada) desmarcarPredeterminada()
        direcciones[posicion] = editada
        return editada
    }

    override suspend fun borrarDireccion(id: Long) {
        delay(ESPERA_RED)
        if (!direcciones.removeIf { it.id == id }) throw ErrorSimulado("No se ha encontrado la dirección.")
    }

    /** Mismas validaciones que DatosDireccion en el contrato (400 en la API real). */
    private fun validar(datos: DatosDireccion) {
        when {
            datos.alias.isBlank() || datos.alias.length > 40 -> throw ErrorSimulado("alias: entre 1 y 40 caracteres")
            datos.calle.isBlank() || datos.calle.length > 200 -> throw ErrorSimulado("calle: entre 1 y 200 caracteres")
            !datos.codigoPostal.matches(Regex("\\d{5}")) -> throw ErrorSimulado("codigoPostal: deben ser 5 dígitos")
            (datos.indicaciones?.length ?: 0) > 200 -> throw ErrorSimulado("indicaciones: máximo 200 caracteres")
        }
    }

    private fun desmarcarPredeterminada() {
        direcciones.replaceAll { it.copy(predeterminada = false) }
    }

    private fun DatosDireccion.aDireccion(id: Long, predeterminada: Boolean): Direccion {
        val localidad = DatosSimulados.localidades.find { it.id == localidadId }
            ?: throw ErrorSimulado("No se ha encontrado la localidad.")
        return Direccion(id, alias.trim(), calle.trim(), codigoPostal, localidad, indicaciones?.trim()?.ifBlank { null }, predeterminada)
    }
}

class PedidosSimuladoRepository : PedidosRepository {

    // Pedidos creados en esta sesión (se pierden al cerrar la app).
    private val pedidos = mutableListOf<Pedido>()
    private var siguienteId = 1048L
    private val incidencias = mutableListOf<Incidencia>()

    override suspend fun crearPedido(pedido: NuevoPedido): Pedido {
        delay(ESPERA_RED)
        // --- Las mismas comprobaciones que hace el backend en POST /pedidos ---
        val carta = DatosSimulados.carta(pedido.negocioId) ?: throw ErrorSimulado("No se ha encontrado el local.")
        val negocio = carta.negocio
        if (!negocio.abierto) throw ErrorSimulado("${negocio.nombre} está cerrado ahora mismo.")
        if (DatosSimulados.perfil.telefono.isNullOrBlank()) {
            throw ErrorSimulado("Añade un teléfono a tu perfil para que el repartidor pueda llamarte.")
        }
        val direccion = DatosSimulados.direcciones.find { it.id == pedido.direccionId }
            ?: throw ErrorSimulado("La dirección de entrega no es tuya.")
        if (direccion.localidad.id != negocio.localidad.id) {
            throw ErrorSimulado("${negocio.nombre} no reparte en ${direccion.localidad.nombre}.")
        }

        // Como el backend (v0.19.0): las líneas con el mismo producto y los mismos cambios se
        // suman, y el máximo de 50 unidades es por producto, contando todas sus líneas.
        val productosCarta = carta.categorias.flatMap { it.productos }
        pedido.lineas.groupBy { it.productoId }.forEach { (productoId, repetidas) ->
            if (repetidas.sumOf { it.cantidad } > 50) {
                val nombre = productosCarta.find { it.id == productoId }?.nombre ?: "un producto"
                throw ErrorSimulado("Máximo 50 unidades de $nombre.")
            }
        }
        val lineas = pedido.lineas
            .groupBy {
                val opciones = it.opciones.orEmpty().groupBy { o -> o.grupoId }.mapValues { (_, l) -> l.flatMap { o -> o.ingredienteIds }.toSet() }
                listOf(it.productoId, it.sin.orEmpty().toSet(), it.extras.orEmpty().toSet(), opciones)
            }
            .map { (clave, repetidas) ->
                val productoId = clave[0] as Long
                @Suppress("UNCHECKED_CAST") val sin = clave[1] as Set<Long>
                @Suppress("UNCHECKED_CAST") val extras = clave[2] as Set<Long>
                @Suppress("UNCHECKED_CAST") val elegidas = clave[3] as Map<Long, Set<Long>>
                val producto = productosCarta.find { it.id == productoId }
                    ?: throw ErrorSimulado("Un producto ya no está en la carta.")
                if (!producto.disponible) throw ErrorSimulado("${producto.nombre} está agotado.")
                sin.forEach { id ->
                    if (producto.ingredientes.none { it.id == id }) {
                        throw ErrorSimulado("${producto.nombre} no lleva ese ingrediente: no se puede quitar.")
                    }
                }
                extras.forEach { id ->
                    val extra = producto.extras.find { it.id == id }
                        ?: throw ErrorSimulado("${producto.nombre} no ofrece ese extra.")
                    if (!extra.disponible) throw ErrorSimulado("El extra ${extra.nombre} está agotado.")
                }
                // Opciones (v0.20.0), como CestaPedido: mínimo, máximo, del grupo y sin agotar.
                elegidas.keys.forEach { grupoId ->
                    if (producto.grupos.none { it.id == grupoId }) throw ErrorSimulado("${producto.nombre} no tiene ese grupo de opciones.")
                }
                val opciones = producto.grupos.flatMap { g ->
                    val ids = elegidas[g.id].orEmpty()
                    if (ids.size < g.minimo) {
                        throw ErrorSimulado(
                            if (g.minimo == 1) "Elige ${g.nombre.lowercase()} para ${producto.nombre}."
                            else "Elige al menos ${g.minimo} en ${g.nombre.lowercase()} para ${producto.nombre}.",
                        )
                    }
                    if (ids.size > g.maximo) throw ErrorSimulado("En ${g.nombre.lowercase()} se pueden elegir como mucho ${g.maximo}.")
                    ids.forEach { id ->
                        val o = g.opciones.find { it.ingredienteId == id } ?: throw ErrorSimulado("${g.nombre} no tiene esa opción.")
                        if (!o.disponible) throw ErrorSimulado("${o.nombre} está agotado.")
                    }
                    val elegidasGrupo = g.opciones.filter { it.ingredienteId in ids }
                    val precios = g.precios(elegidasGrupo)
                    elegidasGrupo.map { Modificacion(TipoModificacion.OPCION, it.ingredienteId, it.nombre, precios[it.ingredienteId] ?: 0.0, grupo = g.nombre) }
                }
                // Copia de los cambios en el orden del producto: opciones, lo quitado y los extras.
                val modificaciones = opciones + producto.ingredientes.filter { it.id in sin }
                    .map { Modificacion(TipoModificacion.SIN, it.id, it.nombre, 0.0) } +
                    producto.extras.filter { it.id in extras }
                        .map { Modificacion(TipoModificacion.EXTRA, it.id, it.nombre, it.precio) }
                val precio = Math.round((producto.precio + modificaciones.sumOf { it.precio }) * 100) / 100.0
                LineaPedido(producto.id, producto.nombre, precio, repetidas.sumOf { it.cantidad }, modificaciones)
            }

        // El total se calcula aquí (en la API real, en el servidor): no se fía del móvil.
        val subtotal = lineas.sumOf { (it.precioUnitario * it.cantidad * 100).roundToLong() } / 100.0
        if (subtotal < negocio.pedidoMinimo) {
            throw ErrorSimulado("El pedido mínimo de ${negocio.nombre} es de %.2f €.".format(negocio.pedidoMinimo).replace('.', ','))
        }

        val ahora = Instant.now().toString()
        val nuevo = Pedido(
            id = siguienteId,
            codigo = "DF-${negocio.id}-%06d".format(siguienteId),
            numero = siguienteId.toInt(),
            negocio = NegocioResumen(negocio.id, negocio.nombre),
            estado = EstadoPedido.RECIBIDO,
            metodoPago = pedido.metodoPago,
            nota = pedido.nota,
            direccionEntrega = direccion.textoCompleto,
            subtotal = subtotal,
            gastosEnvio = negocio.gastosEnvio,
            total = subtotal + negocio.gastosEnvio,
            // Hasta que el negocio acepta el pedido no hay tiempo estimado; el simulador
            // lo pone al pasar a "Preparando", como hará el backend al aceptar.
            tiempoEstimadoMin = null,
            fechaCreacion = ahora,
            lineas = lineas,
            historial = listOf(CambioEstado(EstadoPedido.RECIBIDO, ahora)),
        )
        siguienteId++
        pedidos.add(0, nuevo)
        return nuevo
    }

    override suspend fun listarMisPedidos(): List<Pedido> {
        delay(ESPERA_RED)
        return pedidos.toList()
    }

    /**
     * Simula que el negocio y el repartidor van moviendo el pedido:
     * cada 8 segundos pasa al siguiente estado hasta "Entregado".
     */
    override fun seguirPedido(pedidoId: Long): Flow<Pedido> = flow {
        val pasos = listOf(
            EstadoPedido.RECIBIDO,
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.LISTO,
            EstadoPedido.EN_REPARTO,
            EstadoPedido.ENTREGADO,
        )
        var pedido = pedidos.firstOrNull { it.id == pedidoId } ?: throw ErrorSimulado("No se ha encontrado el pedido.")
        emit(pedido)
        var indice = pasos.indexOf(pedido.estado)
        while (indice in 0 until pasos.lastIndex) {
            delay(8_000)
            indice++
            val estado = pasos[indice]
            pedido = pedido.copy(
                estado = estado,
                // Al aceptar (pasar a preparación) el negocio indica los minutos de entrega.
                tiempoEstimadoMin = if (estado == EstadoPedido.EN_PREPARACION) 30 else pedido.tiempoEstimadoMin,
                historial = pedido.historial + CambioEstado(estado, Instant.now().toString()),
            )
            // Guardamos el cambio para que el historial también lo vea.
            val posicion = pedidos.indexOfFirst { it.id == pedidoId }
            if (posicion >= 0) pedidos[posicion] = pedido
            emit(pedido)
        }
    }

    override suspend fun listarIncidencias(pedidoId: Long): List<Incidencia> {
        delay(ESPERA_RED)
        if (pedidos.none { it.id == pedidoId }) throw ErrorSimulado("No se ha encontrado el pedido.")
        return incidencias.filter { it.pedidoId == pedidoId }
    }

    /** Mismas reglas que POST /pedidos/{id}/incidencias en el backend (v0.18.0). */
    override suspend fun comunicarIncidencia(pedidoId: Long, incidencia: NuevaIncidencia): Incidencia {
        delay(ESPERA_RED)
        val pedido = pedidos.firstOrNull { it.id == pedidoId } ?: throw ErrorSimulado("No se ha encontrado el pedido.")
        if (incidencia.tipo !in TipoIncidencia.DEL_CLIENTE) {
            throw ErrorSimulado("Ese tipo de incidencia solo lo puede comunicar el repartidor")
        }
        if (pedido.estado == EstadoPedido.ENTREGADO || pedido.estado == EstadoPedido.RECHAZADO ||
            pedido.estado == EstadoPedido.CANCELADO
        ) {
            throw ErrorSimulado("El pedido está ${pedido.estado.name.lowercase()} y ya no admite incidencias")
        }
        if ((incidencia.descripcion?.length ?: 0) > 500) throw ErrorSimulado("descripcion: máximo 500 caracteres")
        val nueva = Incidencia(
            id = incidencias.size + 1L,
            pedidoId = pedidoId,
            tipo = incidencia.tipo,
            estado = EstadoIncidencia.ABIERTA,
            descripcion = incidencia.descripcion?.trim()?.ifBlank { null } ?: incidencia.tipo.descripcionPorDefecto(),
            fechaCreacion = Instant.now().toString(),
        )
        incidencias.add(nueva)
        return nueva
    }
}

/** Lo que guarda el backend como descripción si el cliente no escribe nada. */
private fun TipoIncidencia.descripcionPorDefecto() = when (this) {
    TipoIncidencia.FALTA_PRODUCTO -> "Falta un producto"
    TipoIncidencia.RETRASO -> "Retraso en la entrega"
    TipoIncidencia.PRODUCTO_MAL_ESTADO -> "Producto en mal estado"
    TipoIncidencia.CLIENTE_AUSENTE -> "El cliente no está en la dirección"
    TipoIncidencia.DIRECCION_INCORRECTA -> "La dirección es incorrecta"
    TipoIncidencia.OTRA -> "Otra incidencia"
}
