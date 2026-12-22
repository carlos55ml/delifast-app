package dev.carlosmoran.delifast.domain.model

import kotlinx.serialization.Serializable

// Modelos de datos de la app. Siguen el contrato openapi.yaml v0.19.0 del backend
// (DeliFast_Backend/docs/api/openapi.yaml): NegocioCliente, CartaCliente, PedidoCliente... Son "data class": clases que solo guardan datos
// y que Kotlin dota de equals(), toString() y copy() automáticamente.
//
// Llevan @Serializable porque son también lo que viaja en JSON con la API
// (los nombres de campo coinciden con el contrato: camelCase).
// Se basan en las tablas de la migración V1 del backend.

@Serializable
enum class Rol { CLIENTE, NEGOCIO, REPARTIDOR, ADMINISTRADOR }

@Serializable
data class Localidad(
    val id: Long,
    val nombre: String,
    val provincia: String,
)

/** GET /me (ya existe en el contrato). */
@Serializable
data class Perfil(
    val id: String,
    val nombre: String,
    val email: String,
    val telefono: String? = null,
    val rol: Rol,
)

/** Lo que la app envía para crear o editar una dirección (POST/PUT /me/direcciones). */
@Serializable
data class DatosDireccion(
    val alias: String,              // máx. 40
    val calle: String,              // máx. 200
    val codigoPostal: String,       // 5 dígitos
    val localidadId: Long,
    val indicaciones: String? = null,
    /** true la marca como predeterminada y desmarca la anterior. */
    val predeterminada: Boolean = false,
)

@Serializable
data class Direccion(
    val id: Long,
    val alias: String,              // "Casa", "Trabajo"...
    val calle: String,
    val codigoPostal: String,
    val localidad: Localidad,
    val indicaciones: String? = null,
    val predeterminada: Boolean = false,
) {
    /** Texto de una línea, con el mismo formato que copia el backend en el pedido. */
    val textoCompleto: String
        get() = "$calle, $codigoPostal ${localidad.nombre}" + (indicaciones?.let { " ($it)" } ?: "")
}

/** Un negocio tal y como lo ve el cliente en la lista (RF-05). Contrato: NegocioCliente. */
@Serializable
data class Negocio(
    val id: Long,
    val nombre: String,
    val descripcion: String? = null,
    val direccion: String,
    val telefono: String,
    val localidad: Localidad,
    val logoUrl: String? = null,
    val gastosEnvio: Double,
    val pedidoMinimo: Double,
    /** Si ahora mismo acepta pedidos (horario + interruptor del negocio). */
    val abierto: Boolean,
    // Campos que salen en Figma pero NO están en la base de datos ni en el contrato.
    // Son opcionales: el backend no los manda y la app no los pinta. Solo los
    // rellena el simulador, para que se parezca a Figma.
    val tipoCocina: String? = null,          // "Hamburguesas", "Pizzas"... (chips de Inicio)
    val valoracion: Double? = null,          // 4,7
    val numValoraciones: Int? = null,        // (320)
    val tiempoEntregaMin: Int? = null,       // 20
    val tiempoEntregaMax: Int? = null,       // 35
)

@Serializable
data class Producto(
    val id: Long,
    val nombre: String,
    val descripcion: String? = null,
    val precio: Double,
    val fotoUrl: String? = null,
    /** false = agotado (RF-06): se ve pero no se puede añadir. */
    val disponible: Boolean = true,
    /** (v0.19.0) Ingredientes de base: el cliente los puede quitar gratis. */
    val ingredientes: List<IngredienteBase> = emptyList(),
    /** (v0.19.0) Extras que se añaden pagando su precio. */
    val extras: List<Extra> = emptyList(),
    /** (v0.20.0) Listas de las que se elige: la carne, la salsa… En el orden en que se muestran. */
    val grupos: List<GrupoOpciones> = emptyList(),
) {
    val personalizable: Boolean get() = ingredientes.isNotEmpty() || extras.isNotEmpty() || grupos.isNotEmpty()
}

/**
 * (v0.20.0) Contrato: GrupoDeProducto. Se eligen entre [minimo] y [maximo] opciones
 * (1 y 1 = "Elige 1 · obligatorio"; minimo 0 = opcional). Las [gratis] más caras de las
 * elegidas no pagan su suplemento.
 */
@Serializable
data class GrupoOpciones(
    val id: Long,
    val nombre: String,
    val minimo: Int = 1,
    val maximo: Int = 1,
    val gratis: Int = 0,
    val opciones: List<OpcionGrupo> = emptyList(),
) {
    /** Un solo círculo a elegir (radio) en vez de casillas. */
    val eligeUna: Boolean get() = maximo == 1

    /** "Elige 1 · obligatorio", "Elige 1 · opcional", "Hasta 2 · 1 gratis"… */
    val regla: String
        get() {
            val base = when {
                maximo == 1 -> if (minimo == 1) "Elige 1 · obligatorio" else "Elige 1 · opcional"
                minimo == maximo -> "Elige $maximo"
                minimo == 0 -> "Hasta $maximo"
                else -> "De $minimo a $maximo"
            }
            return if (gratis > 0) "$base · $gratis gratis" else base
        }

    /** Como lo dice la app junto al título (05d): "Obligatorio · Elige 1", "Elige hasta 3 · 1 gratis". */
    val reglaApp: String
        get() {
            val base = when {
                maximo == 1 -> if (minimo == 1) "Obligatorio · Elige 1" else "Opcional · Elige 1"
                minimo == maximo -> "Obligatorio · Elige $maximo"
                minimo == 0 -> "Elige hasta $maximo"
                else -> "Obligatorio · Elige de $minimo a $maximo"
            }
            return if (gratis > 0) "$base · $gratis gratis" else base
        }

    /** Lo que se paga por cada opción elegida: las [gratis] más caras van a 0. */
    fun precios(elegidas: List<OpcionGrupo>): Map<Long, Double> {
        val gratisIds = elegidas.sortedByDescending { it.suplemento }.take(gratis).map { it.ingredienteId }.toSet()
        return elegidas.associate { it.ingredienteId to if (it.ingredienteId in gratisIds) 0.0 else it.suplemento }
    }
}

/** (v0.20.0) Contrato: OpcionDeGrupo. Una agotada se ve pero no se puede elegir. */
@Serializable
data class OpcionGrupo(
    val ingredienteId: Long,
    val nombre: String,
    val suplemento: Double = 0.0,
    val disponible: Boolean = true,
)

/** Contrato: CartaClienteIngredienteBase. */
@Serializable
data class IngredienteBase(val id: Long, val nombre: String)

/** Contrato: CartaClienteExtra. Uno agotado se ve pero no se puede elegir. */
@Serializable
data class Extra(
    val id: Long,
    val nombre: String,
    val precio: Double,
    val disponible: Boolean = true,
)

/**
 * OPCION (v0.20.0) = lo elegido en un grupo. DESCONOCIDO recoge cualquier tipo que añada una
 * versión futura del backend (Json con coerceInputValues): no se muestra.
 */
@Serializable
enum class TipoModificacion { SIN, EXTRA, OPCION, DESCONOCIDO }

/** (v0.19.0) Cambio de una línea, copiado al hacer el pedido. Contrato: Modificacion. */
@Serializable
data class Modificacion(
    val tipo: TipoModificacion = TipoModificacion.DESCONOCIDO,
    /** Nulo si el ingrediente se borró después. */
    val ingredienteId: Long? = null,
    val nombre: String,
    /** 0 en SIN; en EXTRA y OPCION ya está sumado en precioUnitario. */
    val precio: Double = 0.0,
    /** (v0.20.0) En OPCION, el nombre del grupo ("Carne"). */
    val grupo: String? = null,
)

@Serializable
data class Categoria(
    val id: Long,
    val nombre: String,
    val productos: List<Producto>,
)

/** La carta completa de un negocio, ya agrupada por categorías (RF-06). Contrato: CartaCliente (sin categorías vacías). */
@Serializable
data class Carta(
    val negocio: Negocio,
    val categorias: List<Categoria>,
)

@Serializable
enum class MetodoPago { EFECTIVO, TARJETA }

@Serializable
enum class EstadoPedido { RECIBIDO, EN_PREPARACION, LISTO, EN_REPARTO, ENTREGADO, RECHAZADO, CANCELADO }

@Serializable
data class LineaPedido(
    /** Nulo si el producto se borró después de hacer el pedido. */
    val productoId: Long? = null,
    val nombreProducto: String,
    /** Incluye los extras (v0.19.0). */
    val precioUnitario: Double,
    val cantidad: Int,
    /** Primero las opciones (v0.20.0), luego lo quitado y después los extras (v0.19.0). */
    val modificaciones: List<Modificacion> = emptyList(),
)

@Serializable
data class CambioEstado(
    val estado: EstadoPedido,
    val fecha: String, // ISO 8601, p. ej. "2026-11-06T13:10:00Z"
)

@Serializable
data class NegocioResumen(val id: Long, val nombre: String)

@Serializable
data class Pedido(
    val id: Long,
    /** Código único en toda la plataforma, DF-<negocio>-<número> ("DF-3-000048"). Es el que ve el cliente. */
    val codigo: String,
    /** Número consecutivo dentro del negocio (el negocio lo ve como #48). */
    val numero: Int = 0,
    val negocio: NegocioResumen,
    val estado: EstadoPedido,
    val metodoPago: MetodoPago,
    val nota: String? = null,
    val direccionEntrega: String,
    val subtotal: Double,
    val gastosEnvio: Double,
    val total: Double,
    val tiempoEstimadoMin: Int? = null,
    val motivoRechazo: String? = null,
    val fechaCreacion: String,
    val lineas: List<LineaPedido>,
    /** Cambios de estado en orden (tabla cambios_estado), para la pantalla de seguimiento. */
    val historial: List<CambioEstado> = emptyList(),
)

/** Lo que la app envía para crear un pedido (POST /pedidos). El backend recalcula precios y total. */
@Serializable
data class NuevoPedido(
    val negocioId: Long,
    val direccionId: Long,
    val metodoPago: MetodoPago,
    val nota: String? = null,
    val lineas: List<NuevaLinea>,
)

/**
 * Una línea al pedir. `sin` y `extras` (v0.19.0) son ids de ingredientes; `opciones` (v0.20.0),
 * lo elegido en cada grupo. Nulos = sin cambios.
 */
@Serializable
data class NuevaLinea(
    val productoId: Long,
    val cantidad: Int,
    val sin: List<Long>? = null,
    val extras: List<Long>? = null,
    val opciones: List<NuevaOpcion>? = null,
)

/** (v0.20.0) Contrato: NuevoPedidoOpcion. */
@Serializable
data class NuevaOpcion(val grupoId: Long, val ingredienteIds: List<Long>)

// ----- Incidencias del cliente (RF-12, contrato v0.15.0) -----

/** Tipos de incidencia. El cliente solo puede usar los de [TipoIncidencia.DEL_CLIENTE]; el resto son del repartidor. */
@Serializable
enum class TipoIncidencia {
    FALTA_PRODUCTO, RETRASO, PRODUCTO_MAL_ESTADO, CLIENTE_AUSENTE, DIRECCION_INCORRECTA, OTRA;

    companion object {
        val DEL_CLIENTE = listOf(FALTA_PRODUCTO, RETRASO, PRODUCTO_MAL_ESTADO, OTRA)
    }
}

/** ABIERTA → RESPONDIDA (el negocio contesta) → RESUELTA. */
@Serializable
enum class EstadoIncidencia { ABIERTA, RESPONDIDA, RESUELTA }

/** GET/POST /pedidos/{id}/incidencias. Contrato: IncidenciaCliente. */
@Serializable
data class Incidencia(
    val id: Long,
    val pedidoId: Long,
    val tipo: TipoIncidencia,
    val estado: EstadoIncidencia,
    val descripcion: String,
    /** Respuesta del negocio; nula hasta que contesta. */
    val respuesta: String? = null,
    val fechaCreacion: String,
    val fechaResolucion: String? = null,
)

/** Lo que la app envía para comunicar una incidencia (POST /pedidos/{id}/incidencias). */
@Serializable
data class NuevaIncidencia(
    val tipo: TipoIncidencia,
    /** Opcional, máx. 500. Si falta, el backend guarda el nombre del tipo. */
    val descripcion: String? = null,
)
