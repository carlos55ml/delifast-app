package dev.carlosmoran.delifast.data

import dev.carlosmoran.delifast.domain.model.NuevaLinea
import dev.carlosmoran.delifast.domain.model.TipoModificacion
import dev.carlosmoran.delifast.domain.model.LineaPedido
import dev.carlosmoran.delifast.domain.model.Producto
import dev.carlosmoran.delifast.domain.model.Carta
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.domain.model.Pedido
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Comprueba que los modelos de la app leen el JSON tal y como lo describe el contrato
 * v0.8.0 (PedidoCliente, CartaCliente). Usa la misma configuración de Json que Retrofit
 * en di/DatosModule.kt.
 */
class ContratoJsonTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Test
    fun `lee un PedidoCliente con productoId nulo y sin campos opcionales`() {
        val texto = """
            {
              "id": 1048, "codigo": "DF-1-000048", "numero": 48,
              "negocio": { "id": 1, "nombre": "Hamburguesería Pepe" },
              "estado": "EN_REPARTO", "metodoPago": "TARJETA",
              "direccionEntrega": "C/ Carrera 12, 41640 Osuna (Timbre 1ºA)",
              "subtotal": 11.50, "gastosEnvio": 2.00, "total": 13.50,
              "tiempoEstimadoMin": null, "motivoRechazo": null,
              "fechaCreacion": "2026-11-06T19:05:00Z",
              "lineas": [
                { "productoId": null, "nombreProducto": "Menú borrado", "precioUnitario": 8.50, "cantidad": 1 },
                { "nombreProducto": "Patatas", "precioUnitario": 3.00, "cantidad": 1 }
              ],
              "historial": [ { "estado": "RECIBIDO", "fecha": "2026-11-06T19:05:00Z" } ]
            }
        """.trimIndent()

        val pedido = json.decodeFromString<Pedido>(texto)

        assertEquals(EstadoPedido.EN_REPARTO, pedido.estado)
        assertNull(pedido.lineas[0].productoId)
        assertNull(pedido.lineas[1].productoId)
        assertNull(pedido.nota)
        assertEquals(13.50, pedido.total, 0.001)
        assertEquals(48, pedido.numero)
    }

    @Test
    fun `lee una CartaCliente sin los campos extra de Figma`() {
        val texto = """
            {
              "negocio": {
                "id": 1, "nombre": "Hamburguesería Pepe", "descripcion": null,
                "direccion": "C/ Sevilla 22", "telefono": "955 820 111",
                "localidad": { "id": 1, "nombre": "Osuna", "provincia": "Sevilla" },
                "logoUrl": null, "gastosEnvio": 2.0, "pedidoMinimo": 10.0, "abierto": true
              },
              "categorias": [
                { "id": 1, "nombre": "Hamburguesas", "productos": [
                  { "id": 1, "nombre": "Clásica", "descripcion": null, "precio": 8.5, "fotoUrl": null, "disponible": true }
                ] }
              ]
            }
        """.trimIndent()

        val carta = json.decodeFromString<Carta>(texto)

        assertNull(carta.negocio.valoracion)
        assertNull(carta.negocio.tipoCocina)
        assertEquals("Clásica", carta.categorias.single().productos.single().nombre)
    }

    @Test
    fun `lee los ingredientes, extras y modificaciones de la v0_19_0`() {
        val producto = json.decodeFromString<Producto>(
            """
            { "id": 1, "nombre": "Clásica", "precio": 8.5, "disponible": true,
              "ingredientes": [ { "id": 10, "nombre": "Cebolla" } ],
              "extras": [ { "id": 20, "nombre": "Bacon", "precio": 1.0, "disponible": false } ] }
            """.trimIndent(),
        )
        assertEquals("Cebolla", producto.ingredientes.single().nombre)
        assertEquals(false, producto.extras.single().disponible)

        val linea = json.decodeFromString<LineaPedido>(
            """
            { "productoId": 1, "nombreProducto": "Clásica", "precioUnitario": 9.5, "cantidad": 1,
              "modificaciones": [ { "tipo": "SIN", "ingredienteId": null, "nombre": "Cebolla", "precio": 0 },
                                  { "tipo": "EXTRA", "ingredienteId": 20, "nombre": "Bacon", "precio": 1.0 } ] }
            """.trimIndent(),
        )
        assertEquals(TipoModificacion.EXTRA, linea.modificaciones[1].tipo)
        assertNull(linea.modificaciones[0].ingredienteId)
    }

    @Test
    fun `una linea sin cambios no manda sin ni extras`() {
        assertEquals("""{"productoId":1,"cantidad":2}""", json.encodeToString(NuevaLinea(1, 2)))
        assertEquals("""{"productoId":1,"cantidad":1,"sin":[3]}""", json.encodeToString(NuevaLinea(1, 1, sin = listOf(3))))
    }
}
