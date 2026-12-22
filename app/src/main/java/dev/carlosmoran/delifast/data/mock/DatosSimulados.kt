package dev.carlosmoran.delifast.data.mock

import dev.carlosmoran.delifast.domain.model.Carta
import dev.carlosmoran.delifast.domain.model.Categoria
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.Extra
import dev.carlosmoran.delifast.domain.model.GrupoOpciones
import dev.carlosmoran.delifast.domain.model.OpcionGrupo
import dev.carlosmoran.delifast.domain.model.IngredienteBase
import dev.carlosmoran.delifast.domain.model.Localidad
import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.Perfil
import dev.carlosmoran.delifast.domain.model.Producto
import dev.carlosmoran.delifast.domain.model.Rol

/**
 * Datos de ejemplo para usar la app sin backend (API_MOCK=true).
 * Son los mismos negocios y productos que aparecen en las pantallas de Figma.
 */
object DatosSimulados {

    val osuna = Localidad(id = 1, nombre = "Osuna", provincia = "Sevilla")
    val estepa = Localidad(id = 2, nombre = "Estepa", provincia = "Sevilla") // sin negocios aún
    val localidades = listOf(estepa, osuna) // ordenadas por nombre, como GET /localidades

    val perfil = Perfil(
        id = "00000000-0000-0000-0000-000000000001",
        nombre = "Carlos",
        email = "carlos@delifast.es",
        telefono = "600 123 456",
        rol = Rol.CLIENTE,
    )

    /** Direcciones del cliente. Es mutable porque el simulador permite crear, editar y borrar. */
    val direcciones = mutableListOf(
        Direccion(1, "Casa", "C/ Carrera 12, 2ºB", "41640", osuna, "Timbre roto, llamar al móvil", predeterminada = true),
        Direccion(2, "Trabajo", "Av. de la Constitución 3", "41640", osuna),
    )

    val hamburgueseria = Negocio(
        id = 1, nombre = "Hamburguesería Pepe",
        descripcion = "Hamburguesas caseras con carne de la zona.",
        direccion = "C/ Sevilla 22", telefono = "955 820 111", localidad = osuna,
        gastosEnvio = 2.0, pedidoMinimo = 10.0, abierto = true,
        tipoCocina = "Hamburguesas", valoracion = 4.7, numValoraciones = 320,
        tiempoEntregaMin = 20, tiempoEntregaMax = 35,
    )
    val pizzeria = Negocio(
        id = 2, nombre = "Pizzería Antonio",
        descripcion = "Pizzas al horno de leña y pasta fresca.",
        direccion = "Plaza Mayor 4", telefono = "955 820 222", localidad = osuna,
        gastosEnvio = 1.5, pedidoMinimo = 12.0, abierto = true,
        tipoCocina = "Pizzas", valoracion = 4.5, numValoraciones = 210,
        tiempoEntregaMin = 25, tiempoEntregaMax = 40,
    )
    val kebab = Negocio(
        id = 3, nombre = "Kebab Estambul",
        descripcion = "Kebab, durum y falafel.",
        direccion = "C/ Gordillo 9", telefono = "955 820 333", localidad = osuna,
        gastosEnvio = 1.0, pedidoMinimo = 8.0, abierto = true,
        tipoCocina = "Kebab", valoracion = 4.3, numValoraciones = 145,
        tiempoEntregaMin = 15, tiempoEntregaMax = 30,
    )
    val bocadilleria = Negocio(
        id = 4, nombre = "Bocatería El Arco",
        descripcion = "Bocadillos y montaditos de toda la vida.",
        direccion = "C/ San Pedro 5", telefono = "955 820 444", localidad = osuna,
        gastosEnvio = 1.5, pedidoMinimo = 6.0, abierto = false, // cerrado, para ver cómo se pinta
        tipoCocina = "Bocadillos", valoracion = 4.6, numValoraciones = 98,
        tiempoEntregaMin = 20, tiempoEntregaMax = 30,
    )

    val negocios = listOf(hamburgueseria, pizzeria, kebab, bocadilleria)

    // Ingredientes del catálogo de la Hamburguesería (v0.19.0). Jalapeños, agotado como extra.
    private val LECHUGA = IngredienteBase(101, "Lechuga")
    private val TOMATE = IngredienteBase(102, "Tomate")
    private val CEBOLLA = IngredienteBase(103, "Cebolla")
    private val QUESO = IngredienteBase(104, "Queso")
    private val BACON = Extra(110, "Bacon", 1.0)
    private val HUEVO_FRITO = Extra(111, "Huevo frito", 0.8)
    private val JALAPENOS = Extra(112, "Jalapeños", 0.6, disponible = false)

    // Grupos de opciones (v0.20.0): elegir de una lista. Ids de ingrediente del catálogo de cada negocio.
    private val INGREDIENTE_PIZZA = GrupoOpciones(
        201, "Ingrediente", minimo = 1, maximo = 1,
        opciones = listOf(
            OpcionGrupo(301, "Champiñones"), OpcionGrupo(302, "Jamón york"),
            OpcionGrupo(303, "Atún", suplemento = 0.5), OpcionGrupo(304, "Anchoas", suplemento = 0.5, disponible = false),
        ),
    )
    private val SALSA_KEBAB = GrupoOpciones(
        202, "Salsa", minimo = 1, maximo = 1,
        opciones = listOf(OpcionGrupo(311, "Yogur"), OpcionGrupo(312, "Picante"), OpcionGrupo(313, "Ajo")),
    )
    private val CARNE_DURUM = GrupoOpciones(
        203, "Carne", minimo = 1, maximo = 1,
        opciones = listOf(OpcionGrupo(321, "Pollo"), OpcionGrupo(322, "Ternera", suplemento = 1.0), OpcionGrupo(323, "Mixta")),
    )
    private val TOPPINGS_DURUM = GrupoOpciones(
        204, "Toppings", minimo = 0, maximo = 2, gratis = 1,
        opciones = listOf(OpcionGrupo(331, "Queso", suplemento = 0.7), OpcionGrupo(332, "Patatas", suplemento = 0.5), OpcionGrupo(333, "Jalapeños", suplemento = 0.6)),
    )

    // Los id de producto son únicos en toda la app (como en la base de datos).
    private val cartas: Map<Long, List<Categoria>> = mapOf(
        1L to listOf(
            Categoria(1, "Hamburguesas", listOf(
                Producto(
                    1, "Hamburguesa clásica", "Carne de ternera de la zona a la plancha, queso cheddar, lechuga, tomate y nuestra salsa especial en pan brioche.", 8.5,
                    ingredientes = listOf(LECHUGA, TOMATE, CEBOLLA, QUESO),
                    extras = listOf(BACON, HUEVO_FRITO, JALAPENOS),
                ),
                Producto(
                    2, "Doble bacon", "Doble de ternera, bacon y cheddar", 10.5,
                    ingredientes = listOf(QUESO, CEBOLLA),
                    extras = listOf(HUEVO_FRITO),
                ),
                Producto(
                    3, "Pollo crujiente", "Pollo empanado, lechuga y salsa de miel", 9.0,
                    ingredientes = listOf(LECHUGA, IngredienteBase(105, "Salsa de miel")),
                    extras = listOf(BACON),
                ),
                Producto(4, "Vegetal", "Hamburguesa de garbanzos, rúcula y tomate", 8.0, disponible = false),
            )),
            Categoria(2, "Patatas", listOf(
                Producto(5, "Patatas clásicas", "Patatas fritas caseras", 3.0),
                Producto(6, "Patatas con queso y bacon", "Con salsa de queso y bacon crujiente", 4.5),
            )),
            Categoria(3, "Bebidas", listOf(
                Producto(7, "Refresco", "Lata de 33 cl", 1.8),
                Producto(8, "Agua", "Botella de 50 cl", 1.2),
            )),
        ),
        2L to listOf(
            Categoria(4, "Pizzas", listOf(
                Producto(10, "Margarita", "Tomate, mozzarella y albahaca", 9.0, grupos = listOf(INGREDIENTE_PIZZA)),
                Producto(11, "Barbacoa", "Carne picada, bacon, cebolla y salsa barbacoa", 11.5),
                Producto(12, "Cuatro quesos", "Mozzarella, gorgonzola, parmesano y cabra", 11.0),
            )),
            Categoria(5, "Pasta", listOf(
                Producto(13, "Espaguetis carbonara", "Con huevo, panceta y parmesano", 9.5),
            )),
        ),
        3L to listOf(
            Categoria(6, "Kebab", listOf(
                Producto(20, "Kebab de pollo", "Pan de pita, pollo, ensalada y la salsa que elijas", 6.0, grupos = listOf(SALSA_KEBAB)),
                Producto(21, "Durum", "Tu carne enrollada en tortilla", 7.0, grupos = listOf(CARNE_DURUM, SALSA_KEBAB, TOPPINGS_DURUM)),
                Producto(22, "Falafel", "6 unidades con hummus", 5.5),
            )),
        ),
        4L to listOf(
            Categoria(7, "Bocadillos", listOf(
                Producto(30, "Serranito", "Lomo, jamón, pimiento frito y tomate", 5.5),
                Producto(31, "Pepito de ternera", "Con alioli", 5.0),
            )),
        ),
    )

    /** Carta del negocio. Como el backend, quita las categorías sin productos. null si no existe. */
    fun carta(negocioId: Long): Carta? {
        val negocio = negocios.find { it.id == negocioId } ?: return null
        return Carta(negocio, cartas[negocioId].orEmpty().filter { it.productos.isNotEmpty() })
    }

    fun producto(productoId: Long): Producto =
        cartas.values.flatten().flatMap { it.productos }.first { it.id == productoId }
}
