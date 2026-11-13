package dev.carlosmoran.delifast.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.carlosmoran.delifast.ui.theme.DegradadoMarca
import dev.carlosmoran.delifast.ui.theme.Poppins

/**
 * Botón principal de Figma: degradado rojo → naranja, 52 dp de alto, esquinas de 12.
 * Mientras [cargando] es true muestra una ruedecita y no se puede pulsar.
 */
@Composable
fun BotonPrincipal(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    cargando: Boolean = false,
) {
    val forma = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(52.dp)
            .alpha(if (habilitado) 1f else 0.5f) // desactivado = todo el botón medio transparente
            .clip(forma)
            .background(DegradadoMarca)
            .clickable(enabled = habilitado && !cargando, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (cargando) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(
                texto,
                color = Color.White,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = Poppins),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

/** Chip de Figma ("Chip categoría"): pastilla roja si está seleccionado, blanca con borde si no. */
@Composable
fun ChipDeliFast(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colores = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (seleccionado) colores.primary else colores.surface,
        contentColor = if (seleccionado) colores.onPrimary else colores.onSurface,
        border = if (seleccionado) null else BorderStroke(1.dp, colores.outline),
        modifier = modifier.height(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(texto, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Botón redondo con un icono (atrás, favorito, campana). Fondo blanco con sombra suave. */
@Composable
fun BotonCircular(
    icono: ImageVector,
    descripcion: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tamano: Dp = 40.dp,
) {
    Box(
        modifier = modifier
            .size(tamano)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icono, contentDescription = descripcion, tint = MaterialTheme.colorScheme.onSurface)
    }
}

/** Botón "+" rojo pequeño de las tarjetas de producto. */
@Composable
fun BotonMas(
    onClick: () -> Unit,
    descripcion: String,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    tamano: Dp = 36.dp,
) {
    Box(
        modifier = modifier
            .size(tamano)
            .clip(CircleShape)
            .background(if (habilitado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
            .clickable(enabled = habilitado, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = descripcion,
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

/**
 * Selector de cantidad de Figma: [ − ] 1 [ + ] dentro de una pastilla con borde.
 */
@Composable
fun SelectorCantidad(
    cantidad: Int,
    onMenos: () -> Unit,
    onMas: () -> Unit,
    modifier: Modifier = Modifier,
    minimo: Int = 1,
    compacto: Boolean = false, // versión más pequeña para las tarjetas del carrito
) {
    val colores = MaterialTheme.colorScheme
    val boton = if (compacto) 30.dp else 36.dp
    Row(
        modifier = modifier
            .border(1.dp, colores.outline, RoundedCornerShape(50))
            .padding(if (compacto) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(boton)
                .clip(CircleShape)
                .background(colores.background)
                .clickable(enabled = cantidad > minimo, role = Role.Button, onClick = onMenos),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = "Quitar uno")
        }
        Text(
            cantidad.toString(),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(horizontal = if (compacto) 10.dp else 14.dp),
        )
        BotonMas(onClick = onMas, descripcion = "Añadir uno", tamano = boton)
    }
}
