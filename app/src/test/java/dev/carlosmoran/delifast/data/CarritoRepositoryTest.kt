package dev.carlosmoran.delifast.data

import dev.carlosmoran.delifast.data.mock.DatosSimulados
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests de las reglas del carrito (RF-07). Son tests "unitarios": se ejecutan en el
 * ordenador, sin emulador, con `./gradlew test`.
 */
class CarritoRepositoryTest {

    private lateinit var carrito: CarritoRepository
    private val pepe = DatosSimulados.hamburgueseria      // envío 2 €, mínimo 10 €
    private val antonio = DatosSimulados.pizzeria
    private val clasica = DatosSimulados.producto(1)      // 8,50 €
    private val patatas = DatosSimulados.producto(5)      // 3,00 €

    @Before
    fun preparar() {
        carrito = CarritoRepository()
    }

    @Test
    fun `calcula subtotal, envio y total`() {
        carrito.anadir(pepe, clasica, cantidad = 1, nota = null)
        carrito.anadir(pepe, patatas, cantidad = 1, nota = null)

        val c = carrito.carrito.value
        assertEquals(11.50, c.subtotal, 0.001)
        assertEquals(2.00, c.gastosEnvio, 0.001)
        assertEquals(13.50, c.total, 0.001) // el ejemplo de Figma
        assertEquals(2, c.numeroProductos)
    }

    @Test
    fun `sumar el mismo producto aumenta la cantidad en vez de duplicar la linea`() {
        carrito.anadir(pepe, clasica, 1, null)
        carrito.anadir(pepe, clasica, 2, null)

        val c = carrito.carrito.value
        assertEquals(1, c.lineas.size)
        assertEquals(3, c.lineas.first().cantidad)
    }

    @Test
    fun `el mismo producto con otra nota va en otra linea`() {
        carrito.anadir(pepe, clasica, 1, null)
        carrito.anadir(pepe, clasica, 1, "sin cebolla")

        assertEquals(2, carrito.carrito.value.lineas.size)
    }

    @Test
    fun `solo admite productos de un negocio`() {
        carrito.anadir(pepe, clasica, 1, null)
        assertTrue(carrito.esDeOtroNegocio(antonio.id))
        assertFalse(carrito.esDeOtroNegocio(pepe.id))

        // Al añadir de otro negocio, el carrito se vacía y empieza con el nuevo.
        carrito.anadir(antonio, DatosSimulados.producto(10), 1, null)
        val c = carrito.carrito.value
        assertEquals(antonio.id, c.negocio?.id)
        assertEquals(1, c.lineas.size)
    }

    @Test
    fun `indica cuanto falta para el pedido minimo`() {
        carrito.anadir(pepe, patatas, 1, null) // 3 € de 10 €
        assertEquals(7.0, carrito.carrito.value.faltaParaMinimo, 0.001)
    }

    @Test
    fun `bajar a cero quita la linea y vacia el carrito`() {
        carrito.anadir(pepe, clasica, 1, null)
        val linea = carrito.carrito.value.lineas.first()

        carrito.cambiarCantidad(linea, -1)

        assertTrue(carrito.carrito.value.estaVacio)
        assertEquals(0.0, carrito.carrito.value.total, 0.001)
    }
}
