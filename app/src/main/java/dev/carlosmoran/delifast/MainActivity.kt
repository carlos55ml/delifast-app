package dev.carlosmoran.delifast

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeliFastTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Bienvenida(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun Bienvenida(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "DeliFast", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
        Text(text = "Tu pedido, en camino", style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
fun BienvenidaPreview() {
    DeliFastTheme {
        Bienvenida()
    }
}
