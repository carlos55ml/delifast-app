package dev.carlosmoran.delifast.ui.seguimiento

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.domain.model.CambioEstado
import dev.carlosmoran.delifast.domain.model.EstadoIncidencia
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.domain.model.Incidencia
import dev.carlosmoran.delifast.domain.model.MetodoPago
import dev.carlosmoran.delifast.domain.model.NegocioResumen
import dev.carlosmoran.delifast.domain.model.Pedido
import dev.carlosmoran.delifast.domain.model.TipoIncidencia
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.EtiquetaEstado
import dev.carlosmoran.delifast.ui.components.EtiquetaIncidencia
import dev.carlosmoran.delifast.ui.components.MensajeError
import dev.carlosmoran.delifast.ui.components.comoEuros
import dev.carlosmoran.delifast.ui.components.comoHora
import dev.carlosmoran.delifast.ui.components.horaMasMinutos
import dev.carlosmoran.delifast.ui.components.texto
import dev.carlosmoran.delifast.ui.components.textoCambios
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme
import kotlinx.coroutines.launch

/** Pasos que se enseñan en la tarjeta de estados (Figma: Recibido, Preparando, En reparto, Entregado). */
private val PASOS = listOf(
    EstadoPedido.RECIBIDO,
    EstadoPedido.EN_PREPARACION,
    EstadoPedido.EN_REPARTO,
    EstadoPedido.ENTREGADO,
)

/**
 * 07 Seguimiento: mapa, llegada estimada y estados con su hora (RF-09). Debajo, las
 * incidencias que el cliente ha comunicado con la respuesta del local y el botón para
 * comunicar una nueva (RF-12).
 *
 * @param aviso mensaje que deja la pantalla de incidencia al volver ("Incidencia enviada").
 */
@Composable
fun SeguimientoScreen(
    onAtras: () -> Unit,
    onComunicarIncidencia: (pedidoId: Long) -> Unit = {},
    aviso: String? = null,
    onAvisoMostrado: () -> Unit = {},
    viewModel: SeguimientoViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val pedido = estado.pedido
    val snackbar = remember { SnackbarHostState() }
    val ambito = rememberCoroutineScope()

    LaunchedEffect(aviso) {
        if (aviso != null) {
            // Igual que en Perfil: se enseña en un ámbito aparte para que no se corte al borrarlo.
            ambito.launch { snackbar.showSnackbar(aviso) }
            onAvisoMostrado()
            viewModel.cargarIncidencias() // para que salga la que se acaba de enviar
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BarraSuperior(if (pedido != null) "Pedido ${pedido.codigo}" else "Pedido", onAtras)
            when {
                pedido != null -> ContenidoSeguimiento(
                    pedido = pedido,
                    incidencias = estado.incidencias,
                    errorIncidencias = estado.errorIncidencias,
                    onComunicarIncidencia = { onComunicarIncidencia(pedido.id) },
                    onReintentarIncidencias = viewModel::cargarIncidencias,
                )
                estado.error != null -> MensajeError(estado.error!!, viewModel::seguir)
                else -> Cargando()
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(horizontal = 8.dp))
    }
}

@Composable
private fun ContenidoSeguimiento(
    pedido: Pedido,
    incidencias: List<Incidencia> = emptyList(),
    errorIncidencias: String? = null,
    onComunicarIncidencia: () -> Unit = {},
    onReintentarIncidencias: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        MapaSimulado(pedido.estado)

        when (pedido.estado) {
            EstadoPedido.RECHAZADO, EstadoPedido.CANCELADO -> Column {
                Text(
                    if (pedido.estado == EstadoPedido.RECHAZADO) "El local ha rechazado el pedido" else "Pedido cancelado",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                pedido.motivoRechazo?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            }
            EstadoPedido.ENTREGADO -> Text("¡Pedido entregado!", style = MaterialTheme.typography.headlineLarge)
            else -> Column {
                Text(
                    "Llegada estimada",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val minutos = pedido.tiempoEstimadoMin
                Text(
                    if (minutos != null) {
                        "${pedido.fechaCreacion.horaMasMinutos(minutos)} - ${pedido.fechaCreacion.horaMasMinutos(minutos + 10)}"
                    } else {
                        "Pendiente de confirmar"
                    },
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
        }

        TarjetaEstados(pedido)
        TarjetaResumen(pedido)
        SeccionIncidencias(pedido, incidencias, errorIncidencias, onComunicarIncidencia, onReintentarIncidencias)
    }
}

@Composable
private fun TarjetaEstados(pedido: Pedido) {
    // Hora en la que el pedido llegó a cada estado (del historial de cambios).
    val horas: Map<EstadoPedido, String> = pedido.historial.associate { it.estado to it.fecha.comoHora() }
    val pasoActual = PASOS.indexOf(if (pedido.estado == EstadoPedido.LISTO) EstadoPedido.EN_PREPARACION else pedido.estado)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PASOS.forEachIndexed { i, paso ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaEstado(paso, apagada = i > pasoActual)
                    Spacer(Modifier.weight(1f))
                    Text(
                        horas[paso] ?: "--:--",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaResumen(pedido: Pedido) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(pedido.negocio.nombre, style = MaterialTheme.typography.titleSmall)
            pedido.lineas.forEach {
                Text(
                    "${it.cantidad} × ${it.nombreProducto}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // v0.19.0: lo quitado y los extras de la línea.
                textoCambios(it.modificaciones)?.let { cambios ->
                    Text(
                        cambios,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp),
                    )
                }
            }
            Text(
                "Total ${pedido.total.comoEuros()} · ${if (pedido.metodoPago == MetodoPago.EFECTIVO) "Efectivo" else "Tarjeta al repartidor"}",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                pedido.direccionEntrega,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Un pedido entregado, rechazado o cancelado ya no admite incidencias (el backend responde 422, v0.18.0):
 * el botón desaparece, pero las ya comunicadas se siguen viendo.
 */
private val EstadoPedido.admiteIncidencias: Boolean
    get() = this != EstadoPedido.ENTREGADO && this != EstadoPedido.RECHAZADO && this != EstadoPedido.CANCELADO

@Composable
private fun SeccionIncidencias(
    pedido: Pedido,
    incidencias: List<Incidencia>,
    error: String?,
    onComunicar: () -> Unit,
    onReintentar: () -> Unit,
) {
    if (incidencias.isEmpty() && error == null && !pedido.estado.admiteIncidencias) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (incidencias.isNotEmpty() || error != null) {
            Text("Incidencias", style = MaterialTheme.typography.titleMedium)
        }
        incidencias.forEach { TarjetaIncidencia(it) }
        if (error != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onReintentar) { Text("Reintentar", color = MaterialTheme.colorScheme.primary) }
            }
        }
        if (pedido.estado.admiteIncidencias) {
            TextButton(onClick = onComunicar, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Outlined.ReportProblem, null,
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    "¿Algún problema con el pedido?",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun TarjetaIncidencia(incidencia: Incidencia) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(incidencia.tipo.texto, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                EtiquetaIncidencia(incidencia.estado)
            }
            Text(
                "${incidencia.fechaCreacion.comoHora()} · ${incidencia.descripcion}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val respuesta = incidencia.respuesta
            if (respuesta != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Text("Respuesta del local", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(respuesta, style = MaterialTheme.typography.bodyMedium)
                }
            } else if (incidencia.estado == EstadoIncidencia.ABIERTA) {
                Text(
                    "El local aún no ha respondido.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Dibujo del "mapa" de Figma: ruta discontinua, moto y casa. Es un marcador de
 * posición; el mapa real con la ubicación del repartidor es la issue opcional #10.
 * La moto avanza por la ruta según el estado del pedido.
 */
@Composable
private fun MapaSimulado(estado: EstadoPedido) {
    val avance = when (estado) {
        EstadoPedido.RECIBIDO -> 0.05f
        EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO -> 0.2f
        EstadoPedido.EN_REPARTO -> 0.55f
        else -> 1f
    }
    val colorRuta = MaterialTheme.colorScheme.primary
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(180.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp))
    ) {
        val ancho = maxWidth
        val alto = maxHeight
        // La ruta va de abajo-izquierda (local) a arriba-derecha (casa del cliente).
        fun punto(t: Float): Pair<Dp, Dp> = (ancho * (0.11f + 0.78f * t)) to (alto * (0.78f - 0.56f * t))

        Canvas(Modifier.fillMaxSize()) {
            val (x0, y0) = punto(0f)
            val (x1, y1) = punto(1f)
            val ruta = Path().apply {
                moveTo(x0.toPx(), y0.toPx())
                cubicTo(
                    size.width * 0.45f, y0.toPx(),
                    size.width * 0.45f, y1.toPx(),
                    x1.toPx(), y1.toPx(),
                )
            }
            drawPath(
                ruta, colorRuta,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
            )
            drawCircle(colorRuta, radius = 4.dp.toPx(), center = Offset(x0.toPx(), y0.toPx()))
        }
        val (xc, yc) = punto(1f)
        Marcador(Icons.Outlined.Home, xc, yc, relleno = false)
        val (xm, ym) = punto(avance)
        if (avance < 1f) Marcador(Icons.Outlined.TwoWheeler, xm, ym, relleno = true)
    }
}

@Composable
private fun Marcador(icono: ImageVector, x: Dp, y: Dp, relleno: Boolean) {
    val colores = MaterialTheme.colorScheme
    Box(
        Modifier
            .offset(x - 18.dp, y - 18.dp)
            .size(36.dp)
            .background(if (relleno) colores.primary else colores.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icono, null, tint = if (relleno) colores.onPrimary else colores.primary, modifier = Modifier.size(20.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun SeguimientoPreview() {
    DeliFastTheme {
        ContenidoSeguimiento(
            Pedido(
                id = 1048, codigo = "DF-001048", negocio = NegocioResumen(1, "Hamburguesería Pepe"),
                estado = EstadoPedido.EN_REPARTO, metodoPago = MetodoPago.EFECTIVO,
                direccionEntrega = "C/ Carrera 12, 2ºB, 41640 Osuna",
                subtotal = 11.5, gastosEnvio = 2.0, total = 13.5, tiempoEstimadoMin = 30,
                fechaCreacion = "2026-11-06T19:05:00Z", lineas = emptyList(),
                historial = listOf(
                    CambioEstado(EstadoPedido.RECIBIDO, "2026-11-06T19:05:00Z"),
                    CambioEstado(EstadoPedido.EN_PREPARACION, "2026-11-06T19:08:00Z"),
                    CambioEstado(EstadoPedido.EN_REPARTO, "2026-11-06T19:24:00Z"),
                ),
            ),
            incidencias = listOf(
                Incidencia(
                    id = 1, pedidoId = 1048, tipo = TipoIncidencia.RETRASO, estado = EstadoIncidencia.RESPONDIDA,
                    descripcion = "Ya ha pasado la hora", respuesta = "El repartidor llega en 5 minutos, perdona.",
                    fechaCreacion = "2026-11-06T19:50:00Z",
                ),
            ),
        )
    }
}
