package dev.carlosmoran.delifast.ui.direccion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.data.mock.DatosSimulados
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.BotonPrincipal
import dev.carlosmoran.delifast.ui.components.CampoTexto
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.MensajeError
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme

/**
 * 09 Nueva dirección y 10 Editar dirección (RF-04). Es la misma pantalla: si la ruta
 * trae un id, se rellena con esa dirección y aparece "Eliminar dirección".
 *
 * @param onTerminar vuelve al perfil con el aviso que debe enseñar ("Dirección eliminada"...).
 */
@Composable
fun DireccionScreen(
    onAtras: () -> Unit,
    onTerminar: (aviso: String) -> Unit,
    viewModel: DireccionViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { estado.terminado?.let(onTerminar) }

    Column(Modifier.fillMaxSize()) {
        BarraSuperior(if (estado.esNueva) "Nueva dirección" else "Editar dirección", onAtras)
        when {
            estado.cargando -> Cargando()
            estado.localidades.isEmpty() && estado.error != null -> MensajeError(estado.error!!, viewModel::cargar)
            else -> FormularioDireccion(
                estado = estado,
                onAlias = viewModel::onAlias,
                onCalle = viewModel::onCalle,
                onCodigoPostal = viewModel::onCodigoPostal,
                onLocalidad = viewModel::onLocalidad,
                onIndicaciones = viewModel::onIndicaciones,
                onPredeterminada = viewModel::onPredeterminada,
                onGuardar = viewModel::guardar,
                onEliminar = viewModel::pedirBorrado,
            )
        }
    }

    // 11 Confirmar eliminación
    if (estado.confirmarBorrado) {
        AlertDialog(
            onDismissRequest = viewModel::cancelarBorrado, // tocar fuera = cancelar
            title = { Text("¿Eliminar «${estado.alias}»?", style = MaterialTheme.typography.titleMedium) },
            text = {
                val texto = "${estado.calle}, ${estado.codigoPostal} ${estado.localidad?.nombre.orEmpty()}"
                Text(
                    "Se borrará $texto. Los pedidos que ya hiciste a esta dirección no cambian.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::borrar) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelarBorrado) {
                    Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun FormularioDireccion(
    estado: DireccionUiState,
    onAlias: (String) -> Unit,
    onCalle: (String) -> Unit,
    onCodigoPostal: (String) -> Unit,
    onLocalidad: (Long) -> Unit,
    onIndicaciones: (String) -> Unit,
    onPredeterminada: (Boolean) -> Unit,
    onGuardar: () -> Unit,
    onEliminar: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CampoTexto("Alias", estado.alias, onAlias, marcador = "Casa, Trabajo…", error = estado.errores.alias)
        CampoTexto("Calle y número", estado.calle, onCalle, marcador = "C/ Mayor 1, 3ºA", error = estado.errores.calle)

        // Código postal (estrecho) y localidad (desplegable) en la misma fila, como en Figma.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CampoTexto(
                etiqueta = "Código postal",
                valor = estado.codigoPostal,
                onValorCambia = onCodigoPostal,
                marcador = "41640",
                teclado = KeyboardType.Number,
                error = estado.errores.codigoPostal,
                modifier = Modifier.weight(0.38f),
            )
            SelectorLocalidad(estado, onLocalidad, Modifier.weight(0.62f))
        }

        CampoTexto(
            "Indicaciones (opcional)", estado.indicaciones, onIndicaciones,
            marcador = "Portal, piso, timbre…", error = estado.errores.indicaciones,
        )

        // Tarjeta con el interruptor "Usar como predeterminada"
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Usar como predeterminada", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (estado.eraPredeterminada) "Para cambiarla, marca otra dirección como predeterminada."
                        else "Se elegirá sola al hacer un pedido.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = estado.predeterminada,
                    onCheckedChange = onPredeterminada,
                    enabled = !estado.eraPredeterminada,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedTrackColor = MaterialTheme.colorScheme.outline,
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
        }

        // Error que devuelve el backend al guardar o borrar (400, 404...).
        estado.error?.let {
            Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(4.dp))
        BotonPrincipal(
            texto = if (estado.esNueva) "Guardar dirección" else "Guardar cambios",
            onClick = onGuardar,
            cargando = estado.guardando,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!estado.esNueva) {
            TextButton(onClick = onEliminar, enabled = !estado.guardando, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Eliminar dirección", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

/**
 * Desplegable de localidades (GET /localidades). ExposedDropdownMenuBox es el
 * componente de Material 3 para un campo que abre una lista al tocarlo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorLocalidad(
    estado: DireccionUiState,
    onLocalidad: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // "remember { mutableStateOf(...) }": estado local de la pantalla (abierto/cerrado),
    // que no hace falta guardar en el ViewModel.
    var abierto by remember { mutableStateOf(false) }

    Column(modifier) {
        Text("Localidad", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }) {
            OutlinedTextField(
                value = estado.localidad?.let { "${it.nombre} (${it.provincia})" } ?: "",
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                placeholder = { Text("Elige…") },
                isError = estado.errores.localidad != null,
                supportingText = estado.errores.localidad?.let { { Text(it) } },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions.Default,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true),
            )
            ExposedDropdownMenu(
                expanded = abierto,
                onDismissRequest = { abierto = false },
                modifier = Modifier.background(MaterialTheme.colorScheme.surface),
            ) {
                estado.localidades.forEach { localidad ->
                    DropdownMenuItem(
                        text = { Text("${localidad.nombre} (${localidad.provincia})") },
                        onClick = {
                            onLocalidad(localidad.id)
                            abierto = false
                        },
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun EditarDireccionPreview() {
    DeliFastTheme {
        FormularioDireccion(
            estado = DireccionUiState(
                esNueva = false, cargando = false, localidades = DatosSimulados.localidades,
                alias = "Trabajo", calle = "Av. de la Constitución 3", codigoPostal = "41640", localidadId = 1,
            ),
            onAlias = {}, onCalle = {}, onCodigoPostal = {}, onLocalidad = {},
            onIndicaciones = {}, onPredeterminada = {}, onGuardar = {}, onEliminar = {},
        )
    }
}
