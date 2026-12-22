package dev.carlosmoran.delifast.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.carlosmoran.delifast.data.auth.EstadoSesion
import dev.carlosmoran.delifast.ui.auth.LoginScreen
import dev.carlosmoran.delifast.ui.auth.RecuperarScreen
import dev.carlosmoran.delifast.ui.auth.RegistroScreen
import dev.carlosmoran.delifast.ui.carrito.CarritoScreen
import dev.carlosmoran.delifast.ui.direccion.DireccionScreen
import dev.carlosmoran.delifast.ui.incidencia.IncidenciaScreen
import dev.carlosmoran.delifast.ui.inicio.InicioScreen
import dev.carlosmoran.delifast.ui.negocio.NegocioScreen
import dev.carlosmoran.delifast.ui.pedidos.PedidosScreen
import dev.carlosmoran.delifast.ui.perfil.PerfilScreen
import dev.carlosmoran.delifast.ui.producto.ProductoScreen
import dev.carlosmoran.delifast.ui.seguimiento.SeguimientoScreen
import dev.carlosmoran.delifast.ui.splash.SplashScreen

/**
 * Raíz de la interfaz: la barra inferior y el NavHost, que es el "hueco" donde se
 * pinta la pantalla actual. Aquí se decide qué pantalla lleva a cuál (el flujo de
 * navegación de Figma).
 *
 * Las pantallas NO reciben el navController: reciben funciones como
 * `onNegocio = { id -> ... }`. Así cada pantalla no sabe nada de navegación
 * y se puede previsualizar o probar sola.
 */
@Composable
fun DeliFastNavHost(
    navController: NavHostController = rememberNavController(),
    appViewModel: AppViewModel = hiltViewModel(),
) {
    val sesion by appViewModel.sesion.collectAsStateWithLifecycle()
    val carrito by appViewModel.carrito.collectAsStateWithLifecycle()
    val entradaActual by navController.currentBackStackEntryAsState()
    val destino = entradaActual?.destination

    // Si la sesión se cierra (o caduca) estando dentro de la app, volvemos al login.
    LaunchedEffect(sesion) {
        val enZonaPublica = destino == null || destino.esUnaDe(RutaSplash, RutaLogin, RutaRegistro, RutaRecuperar)
        if (sesion is EstadoSesion.SinSesion && !enZonaPublica) {
            navController.navigate(RutaLogin) { popUpTo(0) }
        }
    }

    Scaffold(
        // Cada pantalla decide sus márgenes con la barra de estado (algunas tienen la foto detrás).
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // La barra inferior solo sale en las pantallas que la llevan en Figma.
            if (destino != null && destino.esUnaDe(
                    RutaInicio, RutaPedidos, RutaCarrito, RutaPerfil, RutaNegocio::class, RutaSeguimiento::class,
                    RutaDireccion::class, RutaIncidencia::class,
                )
            ) {
                BarraInferior(
                    seleccionada = Pestana.entries.firstOrNull { destino.esUnaDe(it.ruta) }
                        ?: when {
                            destino.esUnaDe(RutaSeguimiento::class, RutaIncidencia::class) -> Pestana.PEDIDOS
                            destino.esUnaDe(RutaDireccion::class) -> Pestana.PERFIL
                            else -> Pestana.INICIO
                        },
                    productosEnCarrito = carrito.numeroProductos,
                    onPestana = { navController.irAPestana(it) },
                )
            }
        },
    ) { margen ->
        NavHost(
            navController = navController,
            startDestination = RutaSplash,
            modifier = Modifier.padding(margen),
        ) {
            composable<RutaSplash> {
                SplashScreen(
                    onTerminar = { conSesion ->
                        navController.navigate(if (conSesion) RutaInicio else RutaLogin) {
                            popUpTo(RutaSplash) { inclusive = true } // el splash no vuelve con "atrás"
                        }
                    },
                )
            }
            composable<RutaLogin> {
                LoginScreen(
                    onEntrar = { navController.navigate(RutaInicio) { popUpTo(0) } },
                    onRegistro = { navController.navigate(RutaRegistro) },
                    onRecuperar = { navController.navigate(RutaRecuperar) },
                )
            }
            composable<RutaRegistro> {
                RegistroScreen(
                    onRegistrado = { navController.navigate(RutaInicio) { popUpTo(0) } },
                    onAtras = { navController.popBackStack() },
                )
            }
            composable<RutaRecuperar> {
                RecuperarScreen(onAtras = { navController.popBackStack() })
            }
            composable<RutaInicio> {
                InicioScreen(onNegocio = { id -> navController.navigate(RutaNegocio(id)) })
            }
            composable<RutaNegocio> {
                NegocioScreen(
                    onAtras = { navController.popBackStack() },
                    onProducto = { negocioId, productoId -> navController.navigate(RutaProducto(negocioId, productoId)) },
                )
            }
            composable<RutaProducto> {
                ProductoScreen(onAtras = { navController.popBackStack() })
            }
            composable<RutaCarrito> {
                CarritoScreen(
                    onAtras = { navController.popBackStack() },
                    onNuevaDireccion = { navController.navigate(RutaDireccion()) },
                    onEditarLinea = { negocioId, linea ->
                        navController.navigate(RutaProducto(negocioId, linea.producto.id, linea.clave))
                    },
                    onPedidoRealizado = { pedidoId ->
                        navController.navigate(RutaSeguimiento(pedidoId)) {
                            popUpTo(RutaInicio) // "atrás" desde el seguimiento vuelve a Inicio
                        }
                    },
                )
            }
            composable<RutaSeguimiento> { entrada ->
                // La pantalla de incidencia deja aquí su aviso al volver.
                val aviso by entrada.savedStateHandle.getStateFlow<String?>(CLAVE_AVISO, null)
                    .collectAsStateWithLifecycle()
                SeguimientoScreen(
                    onAtras = { navController.popBackStack() },
                    onComunicarIncidencia = { id -> navController.navigate(RutaIncidencia(id)) },
                    aviso = aviso,
                    onAvisoMostrado = { entrada.savedStateHandle[CLAVE_AVISO] = null },
                )
            }
            composable<RutaIncidencia> {
                IncidenciaScreen(
                    onAtras = { navController.popBackStack() },
                    onTerminar = { aviso ->
                        navController.previousBackStackEntry?.savedStateHandle?.set(CLAVE_AVISO, aviso)
                        navController.popBackStack()
                    },
                )
            }
            composable<RutaPedidos> {
                PedidosScreen(onPedido = { id -> navController.navigate(RutaSeguimiento(id)) })
            }
            composable<RutaPerfil> { entrada ->
                // El formulario de dirección deja aquí su aviso al volver (Figma 08b).
                val aviso by entrada.savedStateHandle.getStateFlow<String?>(CLAVE_AVISO, null)
                    .collectAsStateWithLifecycle()
                PerfilScreen(
                    onNuevaDireccion = { navController.navigate(RutaDireccion()) },
                    onEditarDireccion = { id -> navController.navigate(RutaDireccion(id)) },
                    aviso = aviso,
                    onAvisoMostrado = { entrada.savedStateHandle[CLAVE_AVISO] = null },
                )
            }
            composable<RutaDireccion> {
                DireccionScreen(
                    onAtras = { navController.popBackStack() },
                    onTerminar = { aviso ->
                        // Pasamos el aviso a la pantalla anterior (Perfil o Carrito) y volvemos.
                        navController.previousBackStackEntry?.savedStateHandle?.set(CLAVE_AVISO, aviso)
                        navController.popBackStack()
                    },
                )
            }
        }
    }
}

/** Clave para pasar un aviso de una pantalla a la anterior al volver. */
private const val CLAVE_AVISO = "aviso"

/**
 * Navegación de la barra inferior, con el patrón recomendado por Android:
 * no apila la misma pestaña dos veces y guarda/restaura el estado de cada una.
 */
private fun NavHostController.irAPestana(pestana: Pestana) {
    navigate(pestana.ruta) {
        // Inicio es la base de la pila tras el login: el resto de pestañas se apilan sobre ella.
        popUpTo(RutaInicio) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** ¿El destino actual es alguna de estas rutas? Acepta objetos (RutaInicio) o clases (RutaNegocio::class). */
private fun NavDestination.esUnaDe(vararg rutas: Any): Boolean = rutas.any { ruta ->
    val clase = if (ruta is kotlin.reflect.KClass<*>) ruta else ruta::class
    hierarchy.any { it.hasRoute(clase) }
}
