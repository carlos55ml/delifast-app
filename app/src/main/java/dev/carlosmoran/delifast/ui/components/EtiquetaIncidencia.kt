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
import androidx.compose.ui.unit.dp
import dev.carlosmoran.delifast.domain.model.EstadoIncidencia
import dev.carlosmoran.delifast.domain.model.TipoIncidencia
import dev.carlosmoran.delifast.ui.theme.EstadoAviso
import dev.carlosmoran.delifast.ui.theme.EstadoAvisoTexto
import dev.carlosmoran.delifast.ui.theme.EstadoExito
import dev.carlosmoran.delifast.ui.theme.EstadoExitoTexto
import dev.carlosmoran.delifast.ui.theme.MarcaNaranja
import dev.carlosmoran.delifast.ui.theme.MarcaNaranjaTexto

/** Nombre de cada tipo de incidencia tal como lo lee el cliente. */
val TipoIncidencia.texto: String
    get() = when (this) {
        TipoIncidencia.FALTA_PRODUCTO -> "Falta un producto"
        TipoIncidencia.RETRASO -> "El pedido se retrasa"
        TipoIncidencia.PRODUCTO_MAL_ESTADO -> "Producto en mal estado"
        TipoIncidencia.CLIENTE_AUSENTE -> "Cliente ausente"
        TipoIncidencia.DIRECCION_INCORRECTA -> "Dirección incorrecta"
        TipoIncidencia.OTRA -> "Otro problema"
    }

val EstadoIncidencia.texto: String
    get() = when (this) {
        EstadoIncidencia.ABIERTA -> "Enviada"
        EstadoIncidencia.RESPONDIDA -> "Respondida"
        EstadoIncidencia.RESUELTA -> "Resuelta"
    }

/** Pastilla de estado de la incidencia, igual que la del pedido (punto + texto). */
@Composable
fun EtiquetaIncidencia(estado: EstadoIncidencia, modifier: Modifier = Modifier) {
    val (punto, texto) = when (estado) {
        EstadoIncidencia.ABIERTA -> EstadoAviso to EstadoAvisoTexto
        EstadoIncidencia.RESPONDIDA -> MarcaNaranja to MarcaNaranjaTexto
        EstadoIncidencia.RESUELTA -> EstadoExito to EstadoExitoTexto
    }
    Row(
        modifier = modifier
            .background(punto.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(punto, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(estado.texto, style = MaterialTheme.typography.labelMedium, color = texto)
    }
}
