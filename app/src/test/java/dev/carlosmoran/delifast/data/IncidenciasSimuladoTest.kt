package dev.carlosmoran.delifast.data

import dev.carlosmoran.delifast.data.mock.ErrorSimulado
import dev.carlosmoran.delifast.data.mock.PedidosSimuladoRepository
import dev.carlosmoran.delifast.domain.model.EstadoIncidencia
import dev.carlosmoran.delifast.domain.model.Incidencia
import dev.carlosmoran.delifast.domain.model.MetodoPago
import dev.carlosmoran.delifast.domain.model.NuevaIncidencia
import dev.carlosmoran.delifast.domain.model.NuevaLinea
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import dev.carlosmoran.delifast.domain.model.TipoIncidencia
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** El simulador aplica las mismas reglas que POST /pedidos/{id}/incidencias (contrato v0.15.0). */
class IncidenciasSimuladoTest {

    private val repositorio = PedidosSimuladoRepository()

    private suspend fun pedido() = repositorio.crearPedido(
        NuevoPedido(1, 1, MetodoPago.EFECTIVO, lineas = listOf(NuevaLinea(1, 2))),
    )

    @Test
    fun `comunica una incidencia abierta y la lista`() = runTest {
        val p = pedido()
        val creada = repositorio.comunicarIncidencia(p.id, NuevaIncidencia(TipoIncidencia.FALTA_PRODUCTO, "  Faltan las patatas "))

        assertEquals(EstadoIncidencia.ABIERTA, creada.estado)
        assertEquals("Faltan las patatas", creada.descripcion)
        assertEquals(listOf(creada), repositorio.listarIncidencias(p.id))
    }

    @Test
    fun `sin descripcion guarda el nombre del tipo`() = runTest {
        val p = pedido()
        assertEquals("Retraso en la entrega", repositorio.comunicarIncidencia(p.id, NuevaIncidencia(TipoIncidencia.RETRASO)).descripcion)
    }

    @Test
    fun `rechaza los tipos del repartidor`() {
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.comunicarIncidencia(pedido().id, NuevaIncidencia(TipoIncidencia.CLIENTE_AUSENTE)) }
        }
    }

    @Test
    fun `lee una IncidenciaCliente del contrato`() {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val i = json.decodeFromString<Incidencia>(
            """{"id":9,"pedidoId":48,"tipo":"RETRASO","estado":"RESPONDIDA","descripcion":"Tarda",
               "respuesta":"Sale ya","fechaCreacion":"2026-11-13T13:00:00Z","fechaResolucion":null}""",
        )
        assertEquals(EstadoIncidencia.RESPONDIDA, i.estado)
        assertEquals("Sale ya", i.respuesta)
        assertNull(i.fechaResolucion)
    }
}
