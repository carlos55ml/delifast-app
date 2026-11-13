package dev.carlosmoran.delifast.ui.producto

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.data.mock.DatosSimulados
import dev.carlosmoran.delifast.ui.components.BotonCircular
import dev.carlosmoran.delifast.ui.components.BotonPrincipal
import dev.carlosmoran.delifast.ui.components.CampoTexto
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.ImagenRemota
import dev.carlosmoran.delifast.ui.components.MensajeError
import dev.carlosmoran.delifast.ui.components.SelectorCantidad
import dev.carlosmoran.delifast.ui.components.comoEuros
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme

/** 05 Producto: foto grande, descripción, nota para el local y "Añadir · 8,50 €". */
@Composable
fun ProductoScreen(
    onAtras: () -> Unit,
    viewModel: ProductoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Tras añadir, volvemos a la carta (flujo de Figma: Producto → Añadir → Restaurante).
    LaunchedEffect(estado.anadido) { if (estado.anadido) onAtras() }

    when {
        estado.cargando -> Cargando()
        estado.error != null -> MensajeError(estado.error!!, viewModel::cargar)
        else -> ContenidoProducto(
            estado = estado,
            onAtras = onAtras,
            onMas = viewModel::mas,
            onMenos = viewModel::menos,
            onNota = viewModel::onNota,
            onAnadir = viewModel::anadir,
        )
    }

    if (estado.confirmarCambio) {
        AlertDialog(
            onDismissRequest = viewModel::cancelarCambio,
            title = { Text("¿Empezar un carrito nuevo?") },
            text = { Text("Tu carrito tiene productos de otro local. Si añades este, se vaciará.") },
            confirmButton = { TextButton(onClick = viewModel::confirmarCambio) { Text("Vaciar y añadir") } },
            dismissButton = { TextButton(onClick = viewModel::cancelarCambio) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ContenidoProducto(
    estado: ProductoUiState,
    onAtras: () -> Unit,
    onMas: () -> Unit,
    onMenos: () -> Unit,
    onNota: (String) -> Unit,
    onAnadir: () -> Unit,
) {
    val producto = estado.producto ?: return
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).imePadding()) {
        // Parte con scroll: foto + textos + nota. weight(1f) = ocupa todo el alto que sobre.
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box {
                ImagenRemota(
                    url = producto.fotoUrl,
                    descripcion = producto.nombre,
                    forma = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxWidth().height(360.dp),
                )
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BotonCircular(Icons.AutoMirrored.Rounded.ArrowBack, "Atrás", onAtras)
                    BotonCircular(Icons.Outlined.FavoriteBorder, "Favorito", onClick = {})
                }
            }
            Column(Modifier.padding(24.dp)) {
                Text(producto.nombre, style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    producto.precio.comoEuros(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                producto.descripcion?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(20.dp))
                CampoTexto(
                    etiqueta = "Nota para el local (opcional)",
                    valor = estado.nota,
                    onValorCambia = onNota,
                    marcador = "Ej.: sin cebolla",
                )
                if (!estado.puedeAnadir) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (!producto.disponible) "Este producto está agotado." else "El local está cerrado ahora mismo.",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        // Barra de compra fija abajo.
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            SelectorCantidad(estado.cantidad, onMenos = onMenos, onMas = onMas)
            Spacer(Modifier.width(16.dp))
            BotonPrincipal(
                texto = "Añadir · ${estado.importe.comoEuros()}",
                onClick = onAnadir,
                habilitado = estado.puedeAnadir,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProductoPreview() {
    DeliFastTheme {
        ContenidoProducto(
            estado = ProductoUiState(
                cargando = false,
                negocio = DatosSimulados.hamburgueseria,
                producto = DatosSimulados.producto(1),
            ),
            onAtras = {}, onMas = {}, onMenos = {}, onNota = {}, onAnadir = {},
        )
    }
}
