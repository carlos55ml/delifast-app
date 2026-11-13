package dev.carlosmoran.delifast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme
import dev.carlosmoran.delifast.ui.theme.MarcaNaranja
import dev.carlosmoran.delifast.ui.theme.MarcaRojo
import dev.carlosmoran.delifast.ui.theme.Poppins

/**
 * Logo de DeliFast: tres "líneas de velocidad" + "Deli" en rojo y "Fast" en naranja cursiva.
 * Hecho con Compose en vez de con una imagen, así se ve nítido a cualquier tamaño.
 *
 * @param alto altura de la letra; todo lo demás se escala a partir de ella.
 * @param blanco true para el splash (todo en blanco sobre el degradado).
 */
@Composable
fun LogoDeliFast(
    modifier: Modifier = Modifier,
    alto: Dp = 40.dp,
    blanco: Boolean = false,
) {
    val colorDeli = if (blanco) Color.White else MarcaRojo
    val colorFast = if (blanco) Color.White else MarcaNaranja
    val grosor = alto * 0.12f

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        // Líneas de velocidad: la de en medio más larga.
        Column(verticalArrangement = Arrangement.spacedBy(grosor * 0.9f), horizontalAlignment = Alignment.End) {
            listOf(0.55f, 0.75f, 0.45f).forEach { ancho ->
                Row(
                    Modifier
                        .width(alto * ancho)
                        .height(grosor)
                        .background(colorDeli, RoundedCornerShape(50))
                ) {}
            }
        }
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colorDeli)) { append(" Deli") }
                withStyle(SpanStyle(color = colorFast, fontStyle = FontStyle.Italic)) { append("Fast") }
            },
            style = TextStyle(
                fontFamily = Poppins,
                fontWeight = FontWeight.Bold,
                fontSize = (alto.value).sp,
                lineHeight = (alto.value * 1.2f).sp,
            ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LogoPreview() {
    DeliFastTheme { LogoDeliFast() }
}
