package dev.carlosmoran.delifast.ui.negocio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.domain.model.Carta
import dev.carlosmoran.delifast.domain.model.Producto
import dev.carlosmoran.delifast.ui.components.BotonCircular
import dev.carlosmoran.delifast.ui.components.Cargando
import dev.carlosmoran.delifast.ui.components.ChipDeliFast
import dev.carlosmoran.delifast.ui.components.ImagenRemota
import dev.carlosmoran.delifast.ui.components.MensajeError
import dev.carlosmoran.delifast.ui.components.comoEuros
import kotlinx.coroutines.launch

/** 04 Restaurante: cabecera con foto, datos del negocio y carta por categorías (RF-06). */
@Composable
fun NegocioScreen(
    onAtras: () -> Unit,
    onProducto: (negocioId: Long, productoId: Long) -> Unit,
    viewModel: NegocioViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    // Cuando hay un aviso nuevo, lo enseñamos abajo un par de segundos.
    LaunchedEffect(estado.aviso) {
        estado.aviso?.let {
            snackbar.showSnackbar(it)
            viewModel.avisoMostrado()
        }
    }

    Box(Modifier.fillMaxSize()) {
        val carta = estado.carta
        when {
            estado.cargando -> Cargando()
            estado.error != null -> MensajeError(estado.error!!, viewModel::cargar)
            carta != null -> ContenidoCarta(
                carta = carta,
                onProducto = { onProducto(carta.negocio.id, it.id) },
                onAnadir = viewModel::anadirRapido,
            )
        }
        // Botones flotantes sobre la foto.
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BotonCircular(Icons.AutoMirrored.Rounded.ArrowBack, "Atrás", onAtras)
            // TODO: favoritos (no está en los RF de la V1).
            BotonCircular(Icons.Outlined.FavoriteBorder, "Favorito", onClick = {})
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    // Diálogo si el carrito tiene productos de otro negocio (RF-07: carrito de un solo negocio).
    estado.confirmarCambioDe?.let {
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
private fun ContenidoCarta(
    carta: Carta,
    onProducto: (Producto) -> Unit,
    onAnadir: (Producto) -> Unit,
) {
    val negocio = carta.negocio
    val lista = rememberLazyListState()
    val ambito = rememberCoroutineScope()

    // Posición en la lista donde empieza cada categoría, para que los chips salten a ella.
    // Antes de las categorías hay 3 elementos: cabecera, información y chips.
    val inicioCategoria = remember(carta) {
        var posicion = 3
        carta.categorias.map { categoria -> posicion.also { posicion += 1 + categoria.productos.size } }
    }
    // La categoría "activa" es la que está arriba del todo ahora mismo.
    val categoriaVisible = inicioCategoria.indexOfLast { it <= lista.firstVisibleItemIndex }.coerceAtLeast(0)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = lista,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                ImagenRemota(
                    url = negocio.logoUrl,
                    descripcion = negocio.nombre,
                    forma = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                )
            }
            item {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 20.dp)) {
                    Text(negocio.nombre, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    MetaNegocio(negocio)
                    Spacer(Modifier.height(8.dp))
                    val minimo = if (negocio.pedidoMinimo > 0) " Pedido mínimo ${negocio.pedidoMinimo.comoEuros()}." else ""
                    Text(
                        (negocio.descripcion ?: "") + minimo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!negocio.abierto) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Ahora está cerrado: puedes ver la carta, pero no pedir.",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(carta.categorias.size) { i ->
                        ChipDeliFast(
                            texto = carta.categorias[i].nombre,
                            seleccionado = i == categoriaVisible,
                            onClick = { ambito.launch { lista.animateScrollToItem(inicioCategoria[i]) } },
                        )
                    }
                }
            }
            carta.categorias.forEach { categoria ->
                item(key = "cat-${categoria.id}") {
                    Text(
                        categoria.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
                    )
                }
                items(categoria.productos, key = { it.id }) { producto ->
                    TarjetaProducto(
                        producto = producto,
                        onClick = { onProducto(producto) },
                        // Con un grupo obligatorio (elegir la salsa…) el "+" abre el detalle para elegir.
                        onAnadir = { if (producto.grupos.any { it.minimo > 0 }) onProducto(producto) else onAnadir(producto) },
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
                    )
                }
            }
        }
        // Al bajar, la foto desaparece: pintamos un fondo detrás de la barra de estado
        // para que el texto no se mezcle con la hora y la batería.
        if (lista.firstVisibleItemIndex > 0) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background)
            )
        }
    }
}
