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

    // --- Ingredientes y extras (v0.19.0) ---

    private val cebolla = clasica.ingredientes.first { it.nombre == "Cebolla" }
    private val bacon = clasica.extras.first { it.nombre == "Bacon" }
    private val huevo = clasica.extras.first { it.nombre == "Huevo frito" }

    @Test
    fun `los extras suben el precio y los cambios distintos van en lineas distintas`() {
        carrito.anadir(pepe, clasica, 1, null, sin = listOf(cebolla), extras = listOf(bacon))
        carrito.anadir(pepe, clasica, 1, null)
        carrito.anadir(pepe, clasica, 1, null, sin = listOf(cebolla), extras = listOf(bacon))

        val c = carrito.carrito.value
        assertEquals(2, c.lineas.size)
        assertEquals(2, c.lineas[0].cantidad)
        assertEquals(9.50, c.lineas[0].precioUnidad, 0.001)
        assertEquals(listOf("Sin cebolla", "+ Bacon (1,00 €)"), c.lineas[0].cambios)
        assertEquals(27.50, c.subtotal, 0.001) // 2 × 9,50 + 8,50
    }

    @Test
    fun `el orden de los extras no cambia la linea`() {
        carrito.anadir(pepe, clasica, 1, null, extras = listOf(bacon, huevo))
        carrito.anadir(pepe, clasica, 1, null, extras = listOf(huevo, bacon))

        assertEquals(1, carrito.carrito.value.lineas.size)
        assertEquals(2, carrito.carrito.value.lineas.single().cantidad)
    }

    @Test
    fun `editar una linea la sustituye en su sitio o la junta con otra igual`() {
        carrito.anadir(pepe, patatas, 1, null)
        carrito.anadir(pepe, clasica, 1, null, sin = listOf(cebolla))
        carrito.anadir(pepe, clasica, 2, null)
        val conCebolla = carrito.carrito.value.lineas[1]

        // Se le añade bacon: sigue siendo la segunda línea.
        carrito.reemplazar(conCebolla.clave, conCebolla.copy(extras = listOf(bacon)))
        assertEquals(listOf("Sin cebolla", "+ Bacon (1,00 €)"), carrito.carrito.value.lineas[1].cambios)

        // Se le quita todo: queda igual que la de 2 sin cambios y se juntan.
        val editada = carrito.carrito.value.lineas[1]
        carrito.reemplazar(editada.clave, editada.copy(sin = emptyList(), extras = emptyList()))
        val lineas = carrito.carrito.value.lineas
        assertEquals(2, lineas.size)
        assertEquals(3, lineas.first { it.producto.id == clasica.id }.cantidad)
    }

    // --- Grupos de opciones (v0.20.0): Durum (21) del kebab ---

    private val durum = DatosSimulados.producto(21)       // 7,00 €

    @Test
    fun `las opciones suman su suplemento salvo las gratis y separan lineas`() {
        // Carne Ternera (+1,00) y Toppings Queso (0,70, gratis por ser el más caro) + Patatas (0,50)
        carrito.anadir(DatosSimulados.kebab, durum, 1, null, opciones = mapOf(203L to listOf(322L), 204L to listOf(331L, 332L)))
        carrito.anadir(DatosSimulados.kebab, durum, 1, null, opciones = mapOf(204L to listOf(332L, 331L), 203L to listOf(322L)))
        carrito.anadir(DatosSimulados.kebab, durum, 1, null, opciones = mapOf(203L to listOf(321L)))

        val lineas = carrito.carrito.value.lineas
        assertEquals(2, lineas.size)
        assertEquals(2, lineas[0].cantidad)
        assertEquals(8.50, lineas[0].precioUnidad, 0.001)
        assertEquals(listOf("Carne: Ternera (1,00 €)", "Toppings: Queso", "Toppings: Patatas (0,50 €)"), lineas[0].cambios)
        assertEquals(7.0, lineas[1].precioUnidad, 0.001)
    }
}
