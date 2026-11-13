package dev.carlosmoran.delifast.ui.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.auth.AuthRepository
import dev.carlosmoran.delifast.data.auth.EstadoSesion
import dev.carlosmoran.delifast.ui.components.LogoDeliFast
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme
import dev.carlosmoran.delifast.ui.theme.MarcaNaranja
import dev.carlosmoran.delifast.ui.theme.MarcaRojo
import dev.carlosmoran.delifast.ui.theme.Poppins
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val auth: AuthRepository,
) : ViewModel() {
    /** Espera a que se sepa si hay sesión guardada y devuelve true si la hay. */
    suspend fun haySesion(): Boolean =
        auth.estado.first { it !is EstadoSesion.Cargando } is EstadoSesion.ConSesion
}

/**
 * 01 Splash: degradado de marca con el logo. Tras 1,5 s (Figma) va a Inicio si ya
 * había sesión, o al Login si no.
 */
@Composable
fun SplashScreen(
    onTerminar: (conSesion: Boolean) -> Unit,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    // rememberUpdatedState: usa siempre la última versión de onTerminar dentro del efecto.
    val terminar by rememberUpdatedState(onTerminar)
    // LaunchedEffect(Unit) se ejecuta una sola vez, al aparecer la pantalla.
    LaunchedEffect(Unit) {
        delay(1_500)
        terminar(viewModel.haySesion())
    }
    ContenidoSplash()
}

@Composable
private fun ContenidoSplash() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(MarcaRojo, MarcaNaranja))),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoDeliFast(alto = 44.dp, blanco = true)
        Spacer(Modifier.height(16.dp))
        Text(
            "Tu comida, más rápido.",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = Poppins),
        )
    }
}

@Preview
@Composable
private fun SplashPreview() {
    DeliFastTheme { ContenidoSplash() }
}
