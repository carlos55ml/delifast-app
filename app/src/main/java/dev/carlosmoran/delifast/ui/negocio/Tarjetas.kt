package dev.carlosmoran.delifast.ui.negocio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.carlosmoran.delifast.data.mock.DatosSimulados
import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.Producto
import dev.carlosmoran.delifast.ui.components.BotonMas
import dev.carlosmoran.delifast.ui.components.ImagenRemota
import dev.carlosmoran.delifast.ui.components.comoEuros
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme
import dev.carlosmoran.delifast.ui.theme.EstadoAviso

// Tarjetas de Figma ("Tarjeta restaurante" y "Tarjeta producto"). Se usan en varias pantallas.

/** Tarjeta de restaurante de la pantalla de Inicio: foto arriba, nombre y datos abajo. */
@Composable
fun TarjetaNegocio(negocio: Negocio, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box {
            ImagenRemota(
                url = negocio.logoUrl,
                descripcion = negocio.nombre,
                forma = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxWidth().height(150.dp),
            )
            if (!negocio.abierto) {
                // Cartel "Cerrado" encima de la foto (RF-05: indicar abierto/cerrado).
                Text(
                    "Cerrado",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .padding(12.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(negocio.nombre, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            MetaNegocio(negocio, compacta = true)
        }
    }
}

/**
 * Fila de datos del negocio: ★ 4,7 (320) · 🕒 20-35 min · 🛵 Envío 2,00 €
 * Los datos que el backend no mande (valoración, tiempo) simplemente no se pintan.
 */
@Composable
fun MetaNegocio(negocio: Negocio, modifier: Modifier = Modifier, compacta: Boolean = false) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        negocio.valoracion?.let { nota ->
            val texto = "%.1f".format(java.util.Locale.forLanguageTag("es-ES"), nota) +
                (if (!compacta && negocio.numValoraciones != null) " (${negocio.numValoraciones})" else "")
            Dato(if (compacta) Icons.Rounded.Star else Icons.Outlined.StarOutline, texto, EstadoAviso)
        }
        if (negocio.tiempoEntregaMin != null && negocio.tiempoEntregaMax != null) {
            Dato(Icons.Outlined.Schedule, "${negocio.tiempoEntregaMin}-${negocio.tiempoEntregaMax} min")
        }
        Dato(if (compacta) null else Icons.Outlined.TwoWheeler, "Envío ${negocio.gastosEnvio.comoEuros()}")
    }
}

@Composable
private fun Dato(icono: ImageVector?, texto: String, colorIcono: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icono != null) {
            Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Tarjeta de producto de la carta: foto a la izquierda, texto en medio y botón "+". */
@Composable
fun TarjetaProducto(
    producto: Producto,
    onClick: () -> Unit,
    onAnadir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = producto.disponible, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp).alpha(if (producto.disponible) 1f else 0.5f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ImagenRemota(producto.fotoUrl, producto.nombre, Modifier.size(80.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(producto.nombre, style = MaterialTheme.typography.titleSmall)
                producto.descripcion?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (producto.disponible) producto.precio.comoEuros() else "Agotado",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(8.dp))
            BotonMas(onClick = onAnadir, descripcion = "Añadir ${producto.nombre}", habilitado = producto.disponible)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TarjetasPreview() {
    DeliFastTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TarjetaNegocio(DatosSimulados.hamburgueseria, onClick = {})
            TarjetaProducto(DatosSimulados.producto(1), onClick = {}, onAnadir = {})
        }
    }
}
