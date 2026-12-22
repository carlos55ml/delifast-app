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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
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

/**
 * 05 Producto: foto grande, descripción, (05c, v0.19.0) ingredientes que se pueden quitar y
 * extras con precio, nota para el local y "Añadir · 8,50 €". Desde el carrito sirve para
 * editar una línea: el botón dice "Guardar".
 */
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
            onIngrediente = viewModel::alternarIngrediente,
            onExtra = viewModel::alternarExtra,
            onOpcion = viewModel::alternarOpcion,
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
    onIngrediente: (Long) -> Unit,
    onExtra: (Long) -> Unit,
    onOpcion: (grupoId: Long, ingredienteId: Long) -> Unit,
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
                // 05d/05e (v0.20.0): grupos de opciones antes que los ingredientes.
                producto.grupos.forEach { grupo ->
                    val elegidas = estado.elecciones[grupo.id].orEmpty()
                    Spacer(Modifier.height(20.dp))
                    TituloSeccion(
                        grupo.nombre,
                        grupo.reglaApp,
                        colorDetalle = if (grupo.minimo > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    grupo.opciones.forEach { opcion ->
                        val marcada = opcion.ingredienteId in elegidas
                        val lleno = !grupo.eligeUna && !marcada && elegidas.size >= grupo.maximo
                        FilaCasilla(
                            texto = opcion.nombre,
                            marcada = marcada,
                            circulo = grupo.eligeUna,
                            derecha = when {
                                !opcion.disponible -> "Agotado"
                                opcion.suplemento > 0 -> "+${opcion.suplemento.comoEuros()}"
                                else -> null
                            },
                            habilitada = opcion.disponible && !lleno,
                            onCambio = { onOpcion(grupo.id, opcion.ingredienteId) },
                        )
                    }
                }
                if (producto.ingredientes.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    TituloSeccion("Ingredientes", "Desmarca lo que no quieras")
                    producto.ingredientes.forEach { ingrediente ->
                        val quitado = ingrediente.id in estado.sin
                        FilaCasilla(
                            texto = ingrediente.nombre,
                            marcada = !quitado,
                            tachado = quitado,
                            onCambio = { onIngrediente(ingrediente.id) },
                        )
                    }
                }
                if (producto.extras.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    TituloSeccion("Extras", "Opcional")
                    producto.extras.forEach { extra ->
                        FilaCasilla(
                            texto = extra.nombre,
                            marcada = extra.id in estado.extras,
                            derecha = if (extra.disponible) "+${extra.precio.comoEuros()}" else "Agotado",
                            habilitada = extra.disponible,
                            onCambio = { onExtra(extra.id) },
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                CampoTexto(
                    etiqueta = "Nota para el local (opcional)",
                    valor = estado.nota,
                    onValorCambia = onNota,
                    marcador = "Ej.: sin cebolla",
                )
                if (!estado.puedeAnadir && estado.faltaGrupo == null) {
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
            val falta = estado.faltaGrupo
            BotonPrincipal(
                texto = if (falta != null && producto.disponible) {
                    "Elige tu ${falta.nombre.lowercase()}"
                } else {
                    "${if (estado.editando) "Guardar" else "Añadir"} · ${estado.importe.comoEuros()}"
                },
                onClick = onAnadir,
                habilitado = estado.puedeAnadir,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Casilla de 05c (o círculo de 05d si [circulo]): toda la fila se puede tocar. Una opción
 * agotada se ve atenuada y no se marca.
 */
@Composable
private fun FilaCasilla(
    texto: String,
    marcada: Boolean,
    onCambio: () -> Unit,
    circulo: Boolean = false,
    tachado: Boolean = false,
    derecha: String? = null,
    habilitada: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = marcada, enabled = habilitada, role = if (circulo) Role.RadioButton else Role.Checkbox, onValueChange = { onCambio() })
            .alpha(if (habilitada) 1f else 0.45f)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // onCheckedChange = null: la fila entera hace de casilla (mejor para TalkBack y el dedo).
        if (circulo) {
            RadioButton(selected = marcada, onClick = null, enabled = habilitada, modifier = Modifier.padding(12.dp))
        } else {
            Checkbox(checked = marcada, onCheckedChange = null, enabled = habilitada, modifier = Modifier.padding(12.dp))
        }
        Text(
            texto,
            style = MaterialTheme.typography.bodyLarge,
            textDecoration = if (tachado) TextDecoration.LineThrough else null,
            color = if (tachado) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        // Suplemento o precio en negrita (05d/05e); "Agotado" en gris.
        derecha?.let {
            val precio = it.startsWith("+")
            Text(
                it,
                style = if (precio) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                color = if (precio) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Título de sección de 05c/05d: "Salsa  Obligatorio · Elige 1", con el detalle pequeño al lado. */
@Composable
private fun TituloSeccion(
    titulo: String,
    detalle: String,
    colorDetalle: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(8.dp))
        Text(detalle, style = MaterialTheme.typography.bodySmall, color = colorDetalle, modifier = Modifier.padding(bottom = 2.dp))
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
            onAtras = {}, onMas = {}, onMenos = {}, onNota = {}, onIngrediente = {}, onExtra = {}, onOpcion = { _, _ -> }, onAnadir = {},
        )
    }
}
