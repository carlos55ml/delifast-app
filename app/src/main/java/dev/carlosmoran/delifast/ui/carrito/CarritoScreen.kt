package dev.carlosmoran.delifast.ui.carrito

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.data.mock.DatosSimulados
import dev.carlosmoran.delifast.data.repository.Carrito
import dev.carlosmoran.delifast.data.repository.LineaCarrito
import dev.carlosmoran.delifast.domain.model.MetodoPago
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.BotonPrincipal
import dev.carlosmoran.delifast.ui.components.ChipDeliFast
import dev.carlosmoran.delifast.ui.components.ImagenRemota
import dev.carlosmoran.delifast.ui.components.MensajeVacio
import dev.carlosmoran.delifast.ui.components.SelectorCantidad
import dev.carlosmoran.delifast.ui.components.comoEuros
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme

/** 06 Carrito: productos, resumen, dirección, forma de pago y "Realizar pedido" (RF-07, RF-08). */
@Composable
fun CarritoScreen(
    onAtras: () -> Unit,
    onNuevaDireccion: () -> Unit,
    onPedidoRealizado: (pedidoId: Long) -> Unit,
    /** Tocar una línea vuelve a la ficha del producto para editarla (06c). */
    onEditarLinea: (negocioId: Long, linea: LineaCarrito) -> Unit,
    viewModel: CarritoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.cargarDirecciones() }

    LaunchedEffect(estado.formulario.pedidoCreadoId) {
        estado.formulario.pedidoCreadoId?.let {
            viewModel.navegacionHecha()
            onPedidoRealizado(it)
        }
    }

    Column(Modifier.fillMaxSize()) {
        BarraSuperior("Tu pedido", onAtras)
        if (estado.carrito.estaVacio) {
            MensajeVacio("Tu carrito está vacío", "Añade productos desde la carta de un local.")
        } else {
            ContenidoCarrito(
                estado = estado,
                onCantidad = viewModel::cambiarCantidad,
                onMetodoPago = viewModel::onMetodoPago,
                onDireccion = viewModel::onDireccion,
                onNuevaDireccion = onNuevaDireccion,
                onEditar = { linea -> estado.carrito.negocio?.let { onEditarLinea(it.id, linea) } },
                onPedir = viewModel::realizarPedido,
            )
        }
    }
}

@Composable
private fun ContenidoCarrito(
    estado: CarritoUiState,
    onCantidad: (LineaCarrito, Int) -> Unit,
    onMetodoPago: (MetodoPago) -> Unit,
    onDireccion: (Long) -> Unit,
    onNuevaDireccion: () -> Unit,
    onPedir: () -> Unit,
    onEditar: (LineaCarrito) -> Unit = {},
) {
    val carrito = estado.carrito
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(carrito.negocio?.nombre.orEmpty(), style = MaterialTheme.typography.titleMedium)
            }
        }
        items(carrito.lineas, key = { it.clave }) { linea ->
            TarjetaLinea(
                linea,
                onMenos = { onCantidad(linea, -1) },
                onMas = { onCantidad(linea, +1) },
                onEditar = { onEditar(linea) },
            )
        }
        item { Resumen(carrito) }

        item { Text("Entregar en", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        item {
            // Las direcciones del cliente + un chip para crear otra sin salir del pedido.
            // horizontalScroll: si no caben, la fila se desliza de lado.
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                estado.formulario.direcciones.forEach {
                    ChipDeliFast(it.alias, it.id == estado.formulario.direccionId, onClick = { onDireccion(it.id) })
                }
                ChipDeliFast("+ Nueva", seleccionado = false, onClick = onNuevaDireccion)
            }
        }
        estado.direccion?.let { direccion ->
            item {
                Text(
                    direccion.textoCompleto,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { Text("Método de pago", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChipDeliFast("Efectivo", estado.formulario.metodoPago == MetodoPago.EFECTIVO, { onMetodoPago(MetodoPago.EFECTIVO) })
                ChipDeliFast("Tarjeta al repartidor", estado.formulario.metodoPago == MetodoPago.TARJETA, { onMetodoPago(MetodoPago.TARJETA) })
            }
        }

        item {
            Column(Modifier.padding(top = 8.dp)) {
                val motivo = estado.motivoNoPedir
                val error = estado.formulario.error
                if (motivo != null || error != null) {
                    Text(
                        error ?: motivo!!,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                BotonPrincipal(
                    texto = "Realizar pedido · ${carrito.total.comoEuros()}",
                    onClick = onPedir,
                    habilitado = motivo == null,
                    cargando = estado.formulario.enviando,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TarjetaLinea(linea: LineaCarrito, onMenos: () -> Unit, onMas: () -> Unit, onEditar: () -> Unit) {
    Card(
        onClick = onEditar,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ImagenRemota(linea.producto.fotoUrl, linea.producto.nombre, Modifier.size(64.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(linea.producto.nombre, style = MaterialTheme.typography.titleSmall)
                // 06c: lo quitado y los extras, uno por renglón ("Sin cebolla", "+ Bacon (1,00 €)").
                linea.cambios.forEach {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                linea.nota?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Text(linea.importe.comoEuros(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
            // minimo = 0: bajar de 1 quita el producto del carrito.
            SelectorCantidad(linea.cantidad, onMenos = onMenos, onMas = onMas, minimo = 0, compacto = true)
        }
    }
}

@Composable
private fun Resumen(carrito: Carrito) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FilaImporte("Subtotal", carrito.subtotal.comoEuros())
            FilaImporte("Envío", carrito.gastosEnvio.comoEuros())
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            FilaImporte("Total", carrito.total.comoEuros(), destacado = true)
        }
    }
}

@Composable
private fun FilaImporte(texto: String, importe: String, destacado: Boolean = false) {
    val estilo: TextStyle = if (destacado) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
    Row(Modifier.fillMaxWidth()) {
        Text(
            texto,
            style = estilo,
            color = if (destacado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(importe, style = estilo, color = if (destacado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun CarritoPreview() {
    val carrito = Carrito(
        negocio = DatosSimulados.hamburgueseria,
        lineas = listOf(
            LineaCarrito(DatosSimulados.producto(1), 1),
            LineaCarrito(DatosSimulados.producto(5), 1),
        ),
    )
    DeliFastTheme {
        ContenidoCarrito(
            estado = CarritoUiState(
                carrito,
                FormularioPedido(direcciones = DatosSimulados.direcciones, direccionId = 1),
            ),
            onCantidad = { _, _ -> }, onMetodoPago = {}, onDireccion = {}, onNuevaDireccion = {}, onPedir = {},
        )
    }
}
