package dev.carlosmoran.delifast.ui.components

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Funciones de extensión: añaden un método a un tipo que ya existe.
// Así se puede escribir `8.5.comoEuros()` y obtener "8,50 €".

private val formatoEuros: NumberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES"))

/** 8.5 → "8,50 €" */
fun Double.comoEuros(): String = formatoEuros.format(this)

private val formatoHora = DateTimeFormatter.ofPattern("HH:mm")
private val formatoFecha = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("es-ES"))

/** "2026-11-06T19:05:00Z" → "20:05" (en la hora del móvil). */
fun String.comoHora(): String = runCatching {
    Instant.parse(this).atZone(ZoneId.systemDefault()).format(formatoHora)
}.getOrDefault("--:--")

/** "2026-11-06T19:05:00Z" → "6 nov 2026, 20:05" */
fun String.comoFecha(): String = runCatching {
    Instant.parse(this).atZone(ZoneId.systemDefault()).format(formatoFecha)
}.getOrDefault(this)

/** Suma minutos a una fecha ISO y la devuelve como hora: para la "llegada estimada". */
fun String.horaMasMinutos(minutos: Int): String = runCatching {
    Instant.parse(this).plusSeconds(minutos * 60L).atZone(ZoneId.systemDefault()).format(formatoHora)
}.getOrDefault("--:--")

/**
 * Cambios de una línea de pedido: "Carne: Pollo · Sin cebolla · + Bacon (1,00 €)". Un tipo
 * desconocido (de una versión futura) no se muestra.
 * Null si la línea no tiene cambios.
 */
fun textoCambios(modificaciones: List<dev.carlosmoran.delifast.domain.model.Modificacion>): String? =
    modificaciones.mapNotNull {
        val precio = if (it.precio > 0) " (${it.precio.comoEuros()})" else ""
        when (it.tipo) {
            dev.carlosmoran.delifast.domain.model.TipoModificacion.OPCION -> "${it.grupo.orEmpty()}: ${it.nombre}$precio"
            dev.carlosmoran.delifast.domain.model.TipoModificacion.SIN -> "Sin ${it.nombre.lowercase()}"
            dev.carlosmoran.delifast.domain.model.TipoModificacion.EXTRA -> "+ ${it.nombre}$precio"
            dev.carlosmoran.delifast.domain.model.TipoModificacion.DESCONOCIDO -> null
        }
    }.joinToString(" · ").ifEmpty { null }
