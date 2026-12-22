package dev.carlosmoran.delifast.ui.incidencia

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.domain.model.TipoIncidencia
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.BotonPrincipal
import dev.carlosmoran.delifast.ui.components.CampoTexto
import dev.carlosmoran.delifast.ui.components.texto
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme

/** Ayuda de cada tipo, para que el cliente elija bien. */
private val TipoIncidencia.ayuda: String
    get() = when (this) {
        TipoIncidencia.FALTA_PRODUCTO -> "No ha llegado algo de lo que pediste."
        TipoIncidencia.RETRASO -> "Ha pasado la hora estimada y no ha llegado."
        TipoIncidencia.PRODUCTO_MAL_ESTADO -> "Ha llegado frío, derramado o en mal estado."
        else -> "Cualquier otra cosa: cuéntanosla abajo."
    }

/**
 * Comunicar una incidencia sobre un pedido (RF-12). El cliente elige qué ha pasado,
 * lo explica si quiere y se envía al local, que la ve al momento y puede responder.
 * La respuesta sale en el seguimiento del pedido.
 *
 * @param onTerminar vuelve al seguimiento con el aviso que debe enseñar.
 */
@Composable
fun IncidenciaScreen(
    onAtras: () -> Unit,
    onTerminar: (aviso: String) -> Unit,
    viewModel: IncidenciaViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.terminado) { estado.terminado?.let(onTerminar) }

    Column(Modifier.fillMaxSize()) {
        BarraSuperior("Comunicar incidencia", onAtras)
        FormularioIncidencia(
            estado = estado,
            onTipo = viewModel::onTipo,
            onDescripcion = viewModel::onDescripcion,
            onEnviar = viewModel::enviar,
        )
    }
}

@Composable
private fun FormularioIncidencia(
    estado: IncidenciaUiState,
    onTipo: (TipoIncidencia) -> Unit,
    onDescripcion: (String) -> Unit,
    onEnviar: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("¿Qué ha pasado?", style = MaterialTheme.typography.titleMedium)

        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TipoIncidencia.DEL_CLIENTE.forEach { tipo ->
                OpcionTipo(tipo, seleccionado = estado.tipo == tipo, onClick = { onTipo(tipo) })
            }
        }
        estado.errorTipo?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }

        CampoTexto(
            etiqueta = if (estado.tipo == TipoIncidencia.OTRA) "Descripción" else "Descripción (opcional)",
            valor = estado.descripcion,
            onValorCambia = onDescripcion,
            marcador = "Por ejemplo: faltan las patatas medianas",
            error = estado.errorDescripcion,
            lineas = 4,
        )
        Text(
            "${estado.descripcion.length}/$MAX_DESCRIPCION",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End),
        )

        // Error que devuelve el backend al enviar.
        estado.error?.let {
            Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }

        Spacer(Modifier.height(4.dp))
        BotonPrincipal(
            texto = "Enviar incidencia",
            onClick = onEnviar,
            cargando = estado.enviando,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            "El local recibirá el aviso al momento. Verás su respuesta en el seguimiento del pedido.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Tarjeta seleccionable con radio, borde rojo cuando está elegida. */
@Composable
private fun OpcionTipo(tipo: TipoIncidencia, seleccionado: Boolean, onClick: () -> Unit) {
    val colores = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colores.surface,
        border = BorderStroke(if (seleccionado) 2.dp else 1.dp, if (seleccionado) colores.primary else colores.outline),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = seleccionado, onClick = onClick, role = Role.RadioButton),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = seleccionado,
                onClick = null, // lo gestiona la tarjeta entera
                colors = RadioButtonDefaults.colors(selectedColor = colores.primary),
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(tipo.texto, style = MaterialTheme.typography.titleSmall)
                Text(tipo.ayuda, style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun IncidenciaPreview() {
    DeliFastTheme {
        FormularioIncidencia(
            estado = IncidenciaUiState(tipo = TipoIncidencia.FALTA_PRODUCTO, descripcion = "Faltan las patatas"),
            onTipo = {}, onDescripcion = {}, onEnviar = {},
        )
    }
}
