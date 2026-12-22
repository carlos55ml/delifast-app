package dev.carlosmoran.delifast.data

import dev.carlosmoran.delifast.domain.model.TipoModificacion
import dev.carlosmoran.delifast.data.mock.ErrorSimulado
import dev.carlosmoran.delifast.data.mock.PedidosSimuladoRepository
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.domain.model.MetodoPago
import dev.carlosmoran.delifast.domain.model.NuevaLinea
import dev.carlosmoran.delifast.domain.model.NuevaOpcion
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

    // --- Ingredientes y extras (v0.19.0): ids del simulador (Cebolla 103, Bacon 110, Jalapeños 112 agotado) ---

    private fun personalizado(vararg lineas: NuevaLinea) = NuevoPedido(1, 1, MetodoPago.EFECTIVO, lineas = lineas.toList())

    @Test
    fun `suma los extras al precio y copia los cambios`() = runTest {
        val creado = repositorio.crearPedido(
            personalizado(
                NuevaLinea(1, 1, sin = listOf(103), extras = listOf(110)),
                NuevaLinea(1, 1),
                NuevaLinea(1, 1, sin = listOf(103), extras = listOf(110)),
            ),
        )

        assertEquals(2, creado.lineas.size)
        val conCambios = creado.lineas.first { it.modificaciones.isNotEmpty() }
        assertEquals(2, conCambios.cantidad)
        assertEquals(9.50, conCambios.precioUnitario, 0.001)
        assertEquals(listOf(TipoModificacion.SIN, TipoModificacion.EXTRA), conCambios.modificaciones.map { it.tipo })
        assertEquals(27.50, creado.subtotal, 0.001)
    }

    @Test
    fun `rechaza un extra agotado o que el producto no ofrece`() {
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(personalizado(NuevaLinea(1, 2, extras = listOf(112)))) }
        }
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(personalizado(NuevaLinea(1, 2, sin = listOf(110)))) }
        }
    }

    // --- Grupos de opciones (v0.20.0): Durum (21) del kebab (negocio 3, mínimo 8 €) ---

    private fun delKebab(vararg lineas: NuevaLinea) = NuevoPedido(3, 1, MetodoPago.EFECTIVO, lineas = lineas.toList())

    @Test
    fun `cobra los suplementos menos los gratis y pone las opciones primero`() = runTest {
        // 7,00 + Ternera 1,00 + Queso 0,70 (gratis, el más caro) + Patatas 0,50 = 8,50
        val creado = repositorio.crearPedido(
            delKebab(
                NuevaLinea(
                    21, 1,
                    opciones = listOf(NuevaOpcion(203, listOf(322)), NuevaOpcion(202, listOf(311)), NuevaOpcion(204, listOf(332, 331))),
                ),
            ),
        )

        val linea = creado.lineas.single()
        assertEquals(8.50, linea.precioUnitario, 0.001)
        assertEquals(listOf("Carne", "Salsa", "Toppings", "Toppings"), linea.modificaciones.map { it.grupo })
        assertEquals(listOf("Ternera", "Yogur", "Queso", "Patatas"), linea.modificaciones.map { it.nombre })
        assertEquals(0.0, linea.modificaciones[2].precio, 0.001)
    }

    @Test
    fun `rechaza un grupo obligatorio sin elegir, de mas o una opcion ajena`() {
        val carneYSalsa = listOf(NuevaOpcion(203, listOf(321)), NuevaOpcion(202, listOf(311)))
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(delKebab(NuevaLinea(21, 2, opciones = listOf(NuevaOpcion(203, listOf(321)))))) }
        }
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(delKebab(NuevaLinea(21, 2, opciones = carneYSalsa + NuevaOpcion(204, listOf(331, 332, 333))))) }
        }
        assertThrows(ErrorSimulado::class.java) {
            runTest { repositorio.crearPedido(delKebab(NuevaLinea(21, 2, opciones = listOf(NuevaOpcion(203, listOf(311)), NuevaOpcion(202, listOf(311)))))) }
        }
    }
}
