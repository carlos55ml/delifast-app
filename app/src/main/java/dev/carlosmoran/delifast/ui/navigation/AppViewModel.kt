package dev.carlosmoran.delifast.ui.navigation

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.auth.AuthRepository
import dev.carlosmoran.delifast.data.repository.CarritoRepository
import javax.inject.Inject

/**
 * ViewModel de la app entera (no de una pantalla): da a la navegación el estado
 * de la sesión y el carrito, que hacen falta para la barra inferior y para
 * volver al login al cerrar sesión.
 */
@HiltViewModel
class AppViewModel @Inject constructor(
    auth: AuthRepository,
    carrito: CarritoRepository,
) : ViewModel() {
    val sesion = auth.estado
    val carrito = carrito.carrito
}
