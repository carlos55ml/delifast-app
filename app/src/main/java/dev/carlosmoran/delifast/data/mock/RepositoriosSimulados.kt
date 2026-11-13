package dev.carlosmoran.delifast.data.mock

import dev.carlosmoran.delifast.data.repository.NegociosRepository
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.CambioEstado
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.domain.model.LineaPedido
import dev.carlosmoran.delifast.domain.model.NegocioResumen
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import dev.carlosmoran.delifast.domain.model.Pedido
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import kotlin.math.roundToLong

// Implementaciones simuladas: misma interfaz que las de la API, pero con datos en memoria.
// El delay() imita lo que tarda la red, para ver los indicadores de carga.

private const val ESPERA_RED = 400L

class NegociosSimuladoRepository : NegociosRepository {
    override suspend fun listarNegocios(localidadId: Long?) =
        DatosSimulados.negocios.also { delay(ESPERA_RED) }

    override suspend fun obtenerCarta(negocioId: Long) =
        DatosSimulados.carta(negocioId).also { delay(ESPERA_RED) }
}

class PerfilSimuladoRepository : PerfilRepository {
    override suspend fun obtenerPerfil() = DatosSimulados.perfil.also { delay(ESPERA_RED) }
    override suspend fun listarDirecciones() = DatosSimulados.direcciones.also { delay(ESPERA_RED) }
}

class PedidosSimuladoRepository : PedidosRepository {

    // Pedidos creados en esta sesión (se pierden al cerrar la app).
    private val pedidos = mutableListOf<Pedido>()
    private var siguienteId = 1048L

    override suspend fun crearPedido(pedido: NuevoPedido): Pedido {
        delay(ESPERA_RED)
        val negocio = DatosSimulados.negocios.first { it.id == pedido.negocioId }
        val direccion = DatosSimulados.direcciones.first { it.id == pedido.direccionId }
        val lineas = pedido.lineas.map {
            val producto = DatosSimulados.producto(it.productoId)
            LineaPedido(producto.id, producto.nombre, producto.precio, it.cantidad)
        }
        // Igual que hará el backend: el total se calcula en el servidor, no se fía del móvil.
        val subtotal = lineas.sumOf { (it.precioUnitario * it.cantidad * 100).roundToLong() } / 100.0
        val ahora = Instant.now().toString()
        val nuevo = Pedido(
            id = siguienteId,
            codigo = "DF-%06d".format(siguienteId),
            negocio = NegocioResumen(negocio.id, negocio.nombre),
            estado = EstadoPedido.RECIBIDO,
            metodoPago = pedido.metodoPago,
            nota = pedido.nota,
            direccionEntrega = direccion.textoCompleto,
            subtotal = subtotal,
            gastosEnvio = negocio.gastosEnvio,
            total = subtotal + negocio.gastosEnvio,
            tiempoEstimadoMin = negocio.tiempoEntregaMax,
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
            EstadoPedido.EN_REPARTO,
            EstadoPedido.ENTREGADO,
        )
        var pedido = pedidos.firstOrNull { it.id == pedidoId } ?: error("Pedido no encontrado")
        emit(pedido)
        var indice = pasos.indexOf(pedido.estado)
        while (indice in 0 until pasos.lastIndex) {
            delay(8_000)
            indice++
            pedido = pedido.copy(
                estado = pasos[indice],
                historial = pedido.historial + CambioEstado(pasos[indice], Instant.now().toString()),
            )
            // Guardamos el cambio para que el historial también lo vea.
            val posicion = pedidos.indexOfFirst { it.id == pedidoId }
            if (posicion >= 0) pedidos[posicion] = pedido
            emit(pedido)
        }
    }
}
