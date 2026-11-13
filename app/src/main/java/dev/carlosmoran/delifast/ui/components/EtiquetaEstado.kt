package dev.carlosmoran.delifast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.ui.theme.EstadoAviso
import dev.carlosmoran.delifast.ui.theme.EstadoAvisoTexto
import dev.carlosmoran.delifast.ui.theme.EstadoExito
import dev.carlosmoran.delifast.ui.theme.EstadoExitoTexto
import dev.carlosmoran.delifast.ui.theme.MarcaNaranja
import dev.carlosmoran.delifast.ui.theme.MarcaNaranjaTexto
import dev.carlosmoran.delifast.ui.theme.MarcaRojo
import dev.carlosmoran.delifast.ui.theme.NeutroTextoSecundario

/** Texto que ve el cliente para cada estado. */
val EstadoPedido.texto: String
    get() = when (this) {
        EstadoPedido.RECIBIDO -> "Recibido"
        EstadoPedido.EN_PREPARACION -> "Preparando"
        EstadoPedido.LISTO -> "Listo"
        EstadoPedido.EN_REPARTO -> "En reparto"
        EstadoPedido.ENTREGADO -> "Entregado"
        EstadoPedido.RECHAZADO -> "Rechazado"
        EstadoPedido.CANCELADO -> "Cancelado"
    }

/** Color del punto y del texto de cada estado (de las variables "Estado/..." de Figma). */
private fun EstadoPedido.colores(): Pair<Color, Color> = when (this) {
    EstadoPedido.RECIBIDO -> NeutroTextoSecundario to NeutroTextoSecundario
    EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO -> EstadoAviso to EstadoAvisoTexto
    EstadoPedido.EN_REPARTO -> MarcaNaranja to MarcaNaranjaTexto
    EstadoPedido.ENTREGADO -> EstadoExito to EstadoExitoTexto
    EstadoPedido.RECHAZADO, EstadoPedido.CANCELADO -> MarcaRojo to MarcaRojo
}

/**
 * Pastilla de estado de Figma ("Etiqueta de estado"): punto de color + texto,
 * sobre un fondo del mismo color muy claro.
 * @param apagada true para los estados que aún no han llegado (se ven transparentes).
 */
@Composable
fun EtiquetaEstado(estado: EstadoPedido, modifier: Modifier = Modifier, apagada: Boolean = false) {
    val (punto, texto) = estado.colores()
    Row(
        modifier = modifier
            .alpha(if (apagada) 0.45f else 1f)
            .background(punto.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(punto, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(estado.texto, style = MaterialTheme.typography.labelMedium, color = texto)
    }
}
