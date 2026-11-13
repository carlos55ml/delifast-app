package dev.carlosmoran.delifast.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Colores copiados de las variables de Figma (página "Marca y componentes").
// El nombre de cada constante es el de la variable en Figma.

// Marca
val MarcaRojo = Color(0xFFD63031)          // Marca/Rojo: color principal (botones, precios, chips activos)
val MarcaRojoClaro = Color(0xFFFDECEA)     // Marca/Rojo claro: fondo de imágenes sin foto
val MarcaNaranja = Color(0xFFF57C00)       // Marca/Naranja: final del degradado y estado "En reparto"
val MarcaNaranjaTexto = Color(0xFFB34F00)  // Marca/Naranja texto

// Neutros
val NeutroTexto = Color(0xFF1E1E1E)
val NeutroTextoSecundario = Color(0xFF6B6B6B)
val NeutroBorde = Color(0xFFE6E6E6)
val NeutroFondo = Color(0xFFFAFAFA)
val NeutroBlanco = Color(0xFFFFFFFF)

// Estados del pedido
val EstadoAviso = Color(0xFFF2A900)        // Preparando
val EstadoAvisoTexto = Color(0xFF8A6100)
val EstadoExito = Color(0xFF2E9E5B)        // Entregado
val EstadoExitoTexto = Color(0xFF237A46)

// Modo oscuro (no está en Figma: tonos propios que mantienen la marca)
val OscuroFondo = Color(0xFF121212)
val OscuroSuperficie = Color(0xFF1E1E1E)
val OscuroTexto = Color(0xFFEDEDED)
val OscuroTextoSecundario = Color(0xFFA6A6A6)
val OscuroBorde = Color(0xFF333333)

/** Degradado de la marca (splash y botones principales): de rojo a naranja, de izquierda a derecha. */
val DegradadoMarca = Brush.horizontalGradient(listOf(MarcaRojo, MarcaNaranja))
