package dev.carlosmoran.delifast.ui.navigation

import kotlinx.serialization.Serializable

// Cada pantalla de la app es una "ruta". Con Navigation Compose las rutas son
// clases @Serializable: si la pantalla necesita datos (el id del negocio...) se
// pasan como propiedades y el compilador comprueba que no falte ninguno.
//
// "data object" = pantalla sin parámetros. "data class" = pantalla con parámetros.

@Serializable data object RutaSplash
@Serializable data object RutaLogin
@Serializable data object RutaRegistro
@Serializable data object RutaRecuperar

// Pestañas de la barra inferior
@Serializable data object RutaInicio
@Serializable data object RutaPedidos
@Serializable data object RutaCarrito
@Serializable data object RutaPerfil

@Serializable data class RutaNegocio(val negocioId: Long)
/** [lineaCarrito]: clave de la línea del carrito que se está editando (06c → 05c), o null para añadir. */
@Serializable data class RutaProducto(val negocioId: Long, val productoId: Long, val lineaCarrito: String? = null)
@Serializable data class RutaSeguimiento(val pedidoId: Long)

/** Formulario de dirección: sin id = nueva (Figma 09); con id = editar (Figma 10). */
@Serializable data class RutaDireccion(val direccionId: Long? = null)

/** Comunicar una incidencia sobre un pedido (RF-12). No está en Figma: sigue el estilo de 09/10. */
@Serializable data class RutaIncidencia(val pedidoId: Long)
