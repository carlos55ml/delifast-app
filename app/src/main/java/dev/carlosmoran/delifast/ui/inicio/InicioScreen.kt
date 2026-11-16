package dev.carlosmoran.delifast.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.data.mock.DatosSimulados
import dev.carlosmoran.delifast.ui.components.BotonCircular
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.ChipDeliFast
import dev.carlosmoran.delifast.ui.components.MensajeError
import dev.carlosmoran.delifast.ui.components.MensajeVacio
import dev.carlosmoran.delifast.ui.negocio.TarjetaNegocio
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme

/** 03 Inicio: saludo, buscador, categorías y negocios "Cerca de ti" (RF-05). */
@Composable
fun InicioScreen(
    onNegocio: (Long) -> Unit,
    viewModel: InicioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    ContenidoInicio(
        estado = estado,
        onBusqueda = viewModel::onBusqueda,
        onCategoria = viewModel::onCategoria,
        onNegocio = onNegocio,
        onReintentar = viewModel::cargar,
        onVerTodos = viewModel::verTodos,
    )
}

@Composable
private fun ContenidoInicio(
    estado: InicioUiState,
    onBusqueda: (String) -> Unit,
    onCategoria: (String) -> Unit,
    onNegocio: (Long) -> Unit,
    onReintentar: () -> Unit,
    onVerTodos: () -> Unit,
) {
    // LazyColumn: lista con scroll que solo dibuja lo que se ve (como un RecyclerView).
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Saludo(estado.nombre) }
        item { Buscador(estado.busqueda, onBusqueda) }

        if (estado.categorias.isNotEmpty()) {
            item { TituloSeccion("Categorías") }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(estado.categorias) { categoria ->
                        ChipDeliFast(
                            texto = categoria,
                            seleccionado = categoria == estado.categoriaSeleccionada,
                            onClick = { onCategoria(categoria) },
                        )
                    }
                }
            }
        }

        item {
            // "Ver todos" quita el filtro de categoría y la búsqueda.
            Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TituloSeccion("Cerca de ti", Modifier.weight(1f))
                if (estado.categoriaSeleccionada != null || estado.busqueda.isNotBlank()) {
                    TextButton(onClick = onVerTodos) {
                        Text("Ver todos", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        when {
            estado.cargando -> item { Cargando(Modifier.height(200.dp)) }
            estado.error != null -> item { MensajeError(estado.error, onReintentar, Modifier.height(240.dp)) }
            estado.negociosFiltrados.isEmpty() -> item {
                MensajeVacio(
                    "No hay locales",
                    "Prueba con otra búsqueda o categoría.",
                    Modifier.height(200.dp),
                )
            }
            // items(lista, key): una tarjeta por negocio. La key ayuda a Compose a no redibujar de más.
            else -> items(estado.negociosFiltrados, key = { it.id }) { negocio ->
                TarjetaNegocio(
                    negocio = negocio,
                    onClick = { onNegocio(negocio.id) },
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun Saludo(nombre: String?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (nombre != null) "Hola, $nombre" else "Hola",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("¿Qué te apetece hoy?", style = MaterialTheme.typography.headlineSmall)
        }
        // TODO: pantalla de notificaciones (no está en el alcance de la V1).
        BotonCircular(Icons.Outlined.Notifications, "Notificaciones", onClick = {}, tamano = 44.dp)
    }
}

@Composable
private fun Buscador(texto: String, onTexto: (String) -> Unit) {
    OutlinedTextField(
        value = texto,
        onValueChange = onTexto,
        placeholder = { Text("Busca comida o restaurantes", color = MaterialTheme.colorScheme.onSurfaceVariant) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
    )
}

@Composable
private fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(texto, style = MaterialTheme.typography.titleMedium, modifier = modifier.padding(horizontal = 24.dp))
}

@Preview(showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun InicioPreview() {
    DeliFastTheme {
        ContenidoInicio(
            estado = InicioUiState(nombre = "Carlos", cargando = false, negocios = DatosSimulados.negocios),
            onBusqueda = {}, onCategoria = {}, onNegocio = {}, onReintentar = {}, onVerTodos = {},
        )
    }
}
