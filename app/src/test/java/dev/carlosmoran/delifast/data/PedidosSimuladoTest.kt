package dev.carlosmoran.delifast.data

import dev.carlosmoran.delifast.data.mock.ErrorSimulado
import dev.carlosmoran.delifast.data.mock.PedidosSimuladoRepository
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.domain.model.MetodoPago
import dev.carlosmoran.delifast.domain.model.NuevaLinea
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Comprueba que el simulador aplica las mismas reglas que POST /pedidos en el backend
 * (contrato v0.8.0). runTest ejecuta código "suspend" en un test y se salta los delay().
 */
class PedidosSimuladoTest {

    private val repositorio = PedidosSimuladoRepository()

    private fun pedido(negocioId: Long = 1, vararg lineas: Pair<Long, Int>) = NuevoPedido(
        negocioId = negocioId,
        direccionId = 1,
        metodoPago = MetodoPago.EFECTIVO,
        lineas = lineas.map { (producto, cantidad) -> NuevaLinea(producto, cantidad) },
    )

    @Test
    fun `calcula los importes y suma las lineas repetidas`() = runTest {
        // 2 × hamburguesa clásica (8,50) en dos líneas + patatas (3,00) en Hamburguesería Pepe
        val creado = repositorio.crearPedido(pedido(1, 1L to 1, 1L to 1, 5L to 1))

        assertEquals(EstadoPedido.RECIBIDO, creado.estado)
        assertEquals(2, creado.lineas.size)
        assertEquals(2, creado.lineas.first { it.productoId == 1L }.cantidad)
        assertEquals(20.0, creado.subtotal, 0.001)
        assertEquals(22.0, creado.total, 0.001)
        assertEquals("C/ Carrera 12, 2ºB, 41640 Osuna (Timbre roto, llamar al móvil)", creado.direccionEntrega)
    }

    @Test
    fun `rechaza un pedido por debajo del minimo`() {
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(pedido(1, 5L to 1)) } // 3 € de 10 €
        }
    }

    @Test
    fun `rechaza productos agotados`() {
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(pedido(1, 4L to 2)) } // la vegetal está agotada
        }
    }

    @Test
    fun `rechaza pedidos a un local cerrado`() {
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(pedido(4, 30L to 2)) } // Bocatería El Arco está cerrada
        }
    }

    @Test
    fun `rechaza productos de otra carta`() {
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(pedido(1, 10L to 2)) } // la margarita es de la pizzería
        }
    }
}
