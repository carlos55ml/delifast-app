package dev.carlosmoran.delifast.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.carlosmoran.delifast.R

// Figma usa dos familias: Poppins para títulos ("Display/...") e Inter para textos ("Cuerpo/...").
// Los .ttf están en res/font (licencia OFL, de Google Fonts).

val Poppins = FontFamily(
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
    Font(R.font.poppins_bold, FontWeight.Bold),
    Font(R.font.poppins_bolditalic, FontWeight.Bold, FontStyle.Italic),
)

// Inter es una fuente "variable": un solo fichero con todos los grosores.
// Con FontVariation le decimos qué grosor dibujar en cada caso.
@OptIn(ExperimentalTextApi::class)
private fun inter(peso: FontWeight) = Font(
    R.font.inter,
    weight = peso,
    variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)),
)

val Inter = FontFamily(
    inter(FontWeight.Normal),
    inter(FontWeight.Medium),
    inter(FontWeight.SemiBold),
    inter(FontWeight.Bold),
)

// Estilos de texto de Figma, asignados a los huecos de Material 3.
// Así los componentes de Material (botones, campos...) ya salen con la tipografía correcta.
val Typography = Typography(
    // Display/Título XL: Poppins Bold 28/36 (títulos grandes: "Bienvenido de nuevo", hora de llegada)
    headlineLarge = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    // Display/Título L: Poppins Bold 22/28 ("¿Qué te apetece hoy?", nombre del restaurante)
    headlineSmall = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    // Display/Subtítulo: Poppins SemiBold 17/24 (títulos de sección, nombres en tarjetas)
    titleMedium = TextStyle(fontFamily = Poppins, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    // Cuerpo/Destacado: Inter SemiBold 15/22 (nombres de producto, botones)
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
    // Cuerpo/Normal: Inter Regular 15/22
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    // Cuerpo/Pequeño: Inter Regular 13/18 (descripciones, metadatos)
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    // Cuerpo/Etiqueta: Inter Medium 12/16 (etiquetas de campos, barra inferior, estados)
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)
