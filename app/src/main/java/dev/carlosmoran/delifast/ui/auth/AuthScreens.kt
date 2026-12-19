package dev.carlosmoran.delifast.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.carlosmoran.delifast.ui.components.BarraSuperior
import dev.carlosmoran.delifast.ui.components.BotonPrincipal
import dev.carlosmoran.delifast.ui.components.CampoTexto
import dev.carlosmoran.delifast.ui.components.LogoDeliFast
import dev.carlosmoran.delifast.ui.theme.DeliFastTheme
import dev.carlosmoran.delifast.ui.theme.Poppins

// Cada pantalla tiene dos partes:
//  - XxxScreen: conecta con el ViewModel (lee el estado y le pasa los eventos).
//  - ContenidoXxx: solo dibuja a partir de datos. Es la que se ve en las @Preview.

// ======================= 02 Login =======================

@Composable
fun LoginScreen(
    onEntrar: () -> Unit,
    onRegistro: () -> Unit,
    onRecuperar: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    // collectAsStateWithLifecycle: convierte el StateFlow en estado de Compose.
    // Cada vez que el ViewModel cambia el estado, la pantalla se vuelve a dibujar.
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Cuando el login ha ido bien, navegamos (una sola vez).
    LaunchedEffect(estado.entrado) { if (estado.entrado) onEntrar() }

    ContenidoLogin(
        estado = estado,
        onEmail = viewModel::onEmail,
        onContrasena = viewModel::onContrasena,
        onEntrar = viewModel::entrar,
        onRegistro = onRegistro,
        onRecuperar = onRecuperar,
    )
}

@Composable
private fun ContenidoLogin(
    estado: LoginUiState,
    onEmail: (String) -> Unit,
    onContrasena: (String) -> Unit,
    onEntrar: () -> Unit,
    onRegistro: () -> Unit,
    onRecuperar: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding() // deja sitio al teclado
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(60.dp))
        LogoDeliFast(alto = 36.dp)
        Spacer(Modifier.height(20.dp))
        Text("Bienvenido de nuevo", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Inicia sesión para pedir en tus locales favoritos",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        CampoTexto(
            etiqueta = "Email",
            valor = estado.email,
            onValorCambia = onEmail,
            marcador = "tu@email.com",
            teclado = KeyboardType.Email,
        )
        Spacer(Modifier.height(16.dp))
        CampoTexto(
            etiqueta = "Contraseña",
            valor = estado.contrasena,
            onValorCambia = onContrasena,
            esContrasena = true,
            error = estado.error,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "¿Has olvidado tu contraseña?",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onRecuperar).padding(vertical = 4.dp),
        )
        Spacer(Modifier.height(20.dp))
        BotonPrincipal(
            texto = "Iniciar sesión",
            onClick = onEntrar,
            habilitado = estado.puedeEnviar,
            cargando = estado.cargando,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "¿No tienes cuenta? ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Regístrate",
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = Poppins),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onRegistro),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ======================= Registro =======================
// No está dibujada en Figma: sigue el mismo estilo que el Login.

@Composable
fun RegistroScreen(
    onRegistrado: () -> Unit,
    onAtras: () -> Unit,
    viewModel: RegistroViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.registrado) { if (estado.registrado) onRegistrado() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        BarraSuperior(titulo = "Crear cuenta", onAtras = onAtras)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            if (estado.pendienteConfirmar) {
                Text("Confirma tu email", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Te hemos enviado un enlace a ${estado.email.trim()}. Púlsalo para activar la cuenta y después inicia sesión.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BotonPrincipal("Ir a iniciar sesión", onAtras, Modifier.fillMaxWidth())
                return@Column
            }
            Text(
                "Regístrate para pedir en los locales de tu pueblo.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CampoTexto("Nombre", estado.nombre, viewModel::onNombre, marcador = "Tu nombre")
            CampoTexto("Email", estado.email, viewModel::onEmail, marcador = "tu@email.com", teclado = KeyboardType.Email)
            CampoTexto("Teléfono", estado.telefono, viewModel::onTelefono, marcador = "600 000 000", teclado = KeyboardType.Phone)
            CampoTexto(
                "Contraseña", estado.contrasena, viewModel::onContrasena,
                marcador = "Mínimo 6 caracteres", esContrasena = true, error = estado.error,
            )
            BotonPrincipal(
                texto = "Crear cuenta",
                onClick = viewModel::registrarse,
                cargando = estado.cargando,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ======================= Recuperar contraseña =======================

@Composable
fun RecuperarScreen(
    onAtras: () -> Unit,
    viewModel: RecuperarViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        BarraSuperior(titulo = "Recuperar contraseña", onAtras = onAtras)
        Column(
            modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            if (estado.enviado) {
                Text("Revisa tu correo", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Si ${estado.email.trim()} tiene cuenta en DeliFast, te hemos enviado un enlace para crear una contraseña nueva.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BotonPrincipal("Volver al inicio de sesión", onAtras, Modifier.fillMaxWidth())
            } else {
                Text(
                    "Escribe tu email y te enviaremos un enlace para cambiar la contraseña.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CampoTexto(
                    "Email", estado.email, viewModel::onEmail,
                    marcador = "tu@email.com", teclado = KeyboardType.Email, error = estado.error,
                )
                BotonPrincipal(
                    texto = "Enviar enlace",
                    onClick = viewModel::enviar,
                    cargando = estado.cargando,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    DeliFastTheme {
        ContenidoLogin(
            estado = LoginUiState(email = "carlos@delifast.es", contrasena = "12345678"),
            onEmail = {}, onContrasena = {}, onEntrar = {}, onRegistro = {}, onRecuperar = {},
        )
    }
}
