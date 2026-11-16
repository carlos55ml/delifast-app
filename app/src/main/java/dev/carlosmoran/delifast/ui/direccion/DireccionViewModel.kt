package dev.carlosmoran.delifast.ui.direccion

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.carlosmoran.delifast.data.remote.mensajeParaUsuario
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.DatosDireccion
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.Localidad
import dev.carlosmoran.delifast.ui.navigation.RutaDireccion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Errores de cada campo del formulario (null = el campo está bien). */
data class ErroresDireccion(
    val alias: String? = null,
    val calle: String? = null,
    val codigoPostal: String? = null,
    val localidad: String? = null,
    val indicaciones: String? = null,
) {
    val hayErrores: Boolean get() = listOf(alias, calle, codigoPostal, localidad, indicaciones).any { it != null }
}

data class DireccionUiState(
    val esNueva: Boolean = true,
    val cargando: Boolean = true,
    val error: String? = null,           // error al cargar o al guardar (lo dice el backend)
    val localidades: List<Localidad> = emptyList(),
    // Campos del formulario (DatosDireccion del contrato)
    val alias: String = "",
    val calle: String = "",
    val codigoPostal: String = "",
    val localidadId: Long? = null,
    val indicaciones: String = "",
    val predeterminada: Boolean = false,
    /** Si ya era la predeterminada no se puede desmarcar: hay que marcar otra (Figma: "Se elegirá sola"). */
    val eraPredeterminada: Boolean = false,
    val errores: ErroresDireccion = ErroresDireccion(),
    val guardando: Boolean = false,
    val confirmarBorrado: Boolean = false,
    /** Cuando no es null, la pantalla vuelve al perfil y enseña este aviso. */
    val terminado: String? = null,
) {
    val localidad: Localidad? get() = localidades.find { it.id == localidadId }
}

@HiltViewModel
class DireccionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val perfilRepository: PerfilRepository,
) : ViewModel() {

    /** null si es una dirección nueva. */
    private val direccionId: Long? = savedStateHandle.toRoute<RutaDireccion>().direccionId

    private val _estado = MutableStateFlow(DireccionUiState(esNueva = direccionId == null))
    val estado: StateFlow<DireccionUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val localidades = perfilRepository.listarLocalidades()
                // No hay GET de una sola dirección: la buscamos en la lista del cliente.
                val direccion: Direccion? = direccionId?.let { id ->
                    perfilRepository.listarDirecciones().find { it.id == id }
                        ?: throw IllegalStateException("No se ha encontrado la dirección.")
                }
                _estado.update {
                    if (direccion == null) {
                        // Nueva: proponemos la única localidad si solo hay una.
                        it.copy(cargando = false, localidades = localidades, localidadId = localidades.singleOrNull()?.id)
                    } else {
                        it.copy(
                            cargando = false,
                            localidades = localidades,
                            alias = direccion.alias,
                            calle = direccion.calle,
                            codigoPostal = direccion.codigoPostal,
                            localidadId = direccion.localidad.id,
                            indicaciones = direccion.indicaciones.orEmpty(),
                            predeterminada = direccion.predeterminada,
                            eraPredeterminada = direccion.predeterminada,
                        )
                    }
                }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = e.mensajeParaUsuario()) }
            }
        }
    }

    // Cada campo, al cambiar, borra su propio error.
    fun onAlias(v: String) = _estado.update { it.copy(alias = v.take(40), errores = it.errores.copy(alias = null)) }
    fun onCalle(v: String) = _estado.update { it.copy(calle = v.take(200), errores = it.errores.copy(calle = null)) }
    fun onCodigoPostal(v: String) = _estado.update {
        // Solo dígitos y como mucho 5.
        it.copy(codigoPostal = v.filter(Char::isDigit).take(5), errores = it.errores.copy(codigoPostal = null))
    }
    fun onLocalidad(id: Long) = _estado.update { it.copy(localidadId = id, errores = it.errores.copy(localidad = null)) }
    fun onIndicaciones(v: String) = _estado.update { it.copy(indicaciones = v.take(200), errores = it.errores.copy(indicaciones = null)) }
    fun onPredeterminada(v: Boolean) = _estado.update { if (it.eraPredeterminada) it else it.copy(predeterminada = v) }

    /** Las mismas reglas que DatosDireccion en el contrato, para avisar antes de llamar a la API. */
    private fun validar(e: DireccionUiState) = ErroresDireccion(
        alias = if (e.alias.isBlank()) "Ponle un nombre, como Casa o Trabajo" else null,
        calle = if (e.calle.isBlank()) "Escribe la calle y el número" else null,
        codigoPostal = if (!e.codigoPostal.matches(Regex("\\d{5}"))) "Deben ser 5 números" else null,
        localidad = if (e.localidad == null) "Elige una localidad" else null,
    )

    fun guardar() {
        val e = _estado.value
        val errores = validar(e)
        if (errores.hayErrores) {
            _estado.update { it.copy(errores = errores) }
            return
        }
        val datos = DatosDireccion(
            alias = e.alias.trim(),
            calle = e.calle.trim(),
            codigoPostal = e.codigoPostal,
            localidadId = e.localidadId!!, // validar() ya ha comprobado que no es null
            indicaciones = e.indicaciones.trim().ifBlank { null },
            predeterminada = e.predeterminada,
        )
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null) }
            try {
                if (direccionId == null) {
                    perfilRepository.crearDireccion(datos)
                    _estado.update { it.copy(guardando = false, terminado = "Dirección guardada") }
                } else {
                    perfilRepository.editarDireccion(direccionId, datos)
                    _estado.update { it.copy(guardando = false, terminado = "Cambios guardados") }
                }
            } catch (ex: Exception) {
                _estado.update { it.copy(guardando = false, error = ex.mensajeParaUsuario()) }
            }
        }
    }

    // ----- Eliminar (Figma 10 → 11 → 08b) -----

    fun pedirBorrado() = _estado.update { it.copy(confirmarBorrado = true) }
    fun cancelarBorrado() = _estado.update { it.copy(confirmarBorrado = false) }

    fun borrar() {
        val id = direccionId ?: return
        viewModelScope.launch {
            _estado.update { it.copy(confirmarBorrado = false, guardando = true, error = null) }
            try {
                perfilRepository.borrarDireccion(id)
                _estado.update { it.copy(guardando = false, terminado = "Dirección eliminada") }
            } catch (ex: Exception) {
                _estado.update { it.copy(guardando = false, error = ex.mensajeParaUsuario()) }
            }
        }
    }
}
