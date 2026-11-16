package dev.carlosmoran.delifast.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.auth.AuthRepository
import dev.carlosmoran.delifast.data.auth.EstadoSesion
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.NegociosRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.Negocio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InicioUiState(
    val nombre: String? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val negocios: List<Negocio> = emptyList(),
    val busqueda: String = "",
    val categoriaSeleccionada: String? = null,
) {
    /** Tipos de cocina distintos de los negocios cargados: son los chips de "Categorías". */
    val categorias: List<String>
        get() = negocios.mapNotNull { it.tipoCocina }.distinct()

    /** Negocios que se ven tras aplicar el chip y el buscador. Los abiertos, primero. */
    val negociosFiltrados: List<Negocio>
        get() = negocios
            .filter { categoriaSeleccionada == null || it.tipoCocina == categoriaSeleccionada }
            .filter {
                busqueda.isBlank() ||
                    it.nombre.contains(busqueda, ignoreCase = true) ||
                    it.tipoCocina?.contains(busqueda, ignoreCase = true) == true
            }
            .sortedByDescending { it.abierto }
}

@HiltViewModel
class InicioViewModel @Inject constructor(
    private val negociosRepository: NegociosRepository,
    private val perfilRepository: PerfilRepository,
    auth: AuthRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(
        InicioUiState(nombre = (auth.estado.value as? EstadoSesion.ConSesion)?.nombre)
    )
    val estado: StateFlow<InicioUiState> = _estado.asStateFlow()

    // init se ejecuta al crear el ViewModel: cargamos los negocios nada más entrar.
    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                // RF-05: solo los negocios de la localidad del cliente, que sacamos de su
                // dirección predeterminada. Si aún no tiene direcciones, se ven todos.
                val localidadId = runCatching { perfilRepository.listarDirecciones() }
                    .getOrNull()
                    ?.let { direcciones -> (direcciones.find { it.predeterminada } ?: direcciones.firstOrNull())?.localidad?.id }
                val negocios = negociosRepository.listarNegocios(localidadId)
                _estado.update { it.copy(cargando = false, negocios = negocios) }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    fun verTodos() = _estado.update { it.copy(busqueda = "", categoriaSeleccionada = null) }

    fun onBusqueda(texto: String) = _estado.update { it.copy(busqueda = texto) }

    /** Pulsar un chip lo selecciona; pulsarlo otra vez lo quita. */
    fun onCategoria(categoria: String) = _estado.update {
        it.copy(categoriaSeleccionada = if (it.categoriaSeleccionada == categoria) null else categoria)
    }
}
