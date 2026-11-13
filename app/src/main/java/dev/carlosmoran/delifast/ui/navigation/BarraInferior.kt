package dev.carlosmoran.delifast.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** Las 4 pestañas de la barra inferior de Figma, en orden. */
enum class Pestana(val ruta: Any, val texto: String, val icono: ImageVector) {
    INICIO(RutaInicio, "Inicio", Icons.Outlined.Home),
    PEDIDOS(RutaPedidos, "Pedidos", Icons.AutoMirrored.Outlined.ReceiptLong),
    CARRITO(RutaCarrito, "Carrito", Icons.Outlined.ShoppingCart),
    PERFIL(RutaPerfil, "Perfil", Icons.Outlined.Person),
}

@Composable
fun BarraInferior(
    seleccionada: Pestana?,
    productosEnCarrito: Int,
    onPestana: (Pestana) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        Pestana.entries.forEach { pestana ->
            NavigationBarItem(
                selected = pestana == seleccionada,
                onClick = { onPestana(pestana) },
                icon = {
                    // Globo con el número de productos en el icono del carrito.
                    BadgedBox(badge = {
                        if (pestana == Pestana.CARRITO && productosEnCarrito > 0) {
                            Badge { Text(productosEnCarrito.toString()) }
                        }
                    }) {
                        Icon(pestana.icono, contentDescription = null)
                    }
                },
                label = { Text(pestana.texto, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.surface, // Figma no lleva "píldora" detrás
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}
