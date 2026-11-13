package dev.carlosmoran.delifast

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import dev.carlosmoran.delifast.ui.navigation.DeliFastNavHost
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme

/**
 * Única Activity de la app. Todo lo demás son pantallas de Compose que cambian
 * dentro de ella (ver ui/navigation/DeliFastNavHost.kt).
 *
 * @AndroidEntryPoint permite a Hilt inyectar dependencias aquí y en los ViewModel
 * de las pantallas.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // la app se dibuja también detrás de la barra de estado
        setContent {
            DeliFastTheme {
                DeliFastNavHost()
            }
        }
    }
}
