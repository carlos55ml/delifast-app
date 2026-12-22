package dev.carlosmoran.delifast.data.repository

import dev.carlosmoran.delifast.domain.model.Carta
import dev.carlosmoran.delifast.domain.model.DatosDireccion
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.Incidencia
import dev.carlosmoran.delifast.domain.model.Localidad
import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.NuevaIncidencia
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import dev.carlosmoran.delifast.domain.model.Pedido
import dev.carlosmoran.delifast.domain.model.Perfil
import kotlinx.coroutines.flow.Flow

// Los REPOSITORIOS son la puerta de entrada a los datos para los ViewModel.
// Aquí solo se declaran las interfaces (QUÉ se puede pedir). Cada una tiene dos
// implementaciones:
//   - Api...      → llama al backend con Retrofit (data/remote)
//   - Simulado... → devuelve datos de ejemplo en memoria (data/mock)
// Cuál se usa lo decide di/DatosModule.kt según API_MOCK. Los ViewModel no lo saben.
//
// "suspend" = la función puede tardar (red) y se llama desde una corrutina sin bloquear la pantalla.

interface NegociosRepository {
    /** Negocios activos de la localidad del cliente (RF-05). */
    suspend fun listarNegocios(localidadId: Long?): List<Negocio>

    /** Carta del negocio por categorías (RF-06). */
    suspend fun obtenerCarta(negocioId: Long): Carta
}

interface PerfilRepository {
    suspend fun obtenerPerfil(): Perfil

    /** Localidades donde opera DeliFast, para el desplegable del formulario de dirección. */
    suspend fun listarLocalidades(): List<Localidad>
    suspend fun listarDirecciones(): List<Direccion>
    suspend fun crearDireccion(datos: DatosDireccion): Direccion
    suspend fun editarDireccion(id: Long, datos: DatosDireccion): Direccion
    suspend fun borrarDireccion(id: Long)
}

interface PedidosRepository {
    suspend fun crearPedido(pedido: NuevoPedido): Pedido
    suspend fun listarMisPedidos(): List<Pedido>

    /**
     * Pedido que se va actualizando solo (RF-09). Es un Flow: un "grifo" que emite
     * una versión nueva del pedido cada vez que cambia. La pantalla lo escucha.
     */
    fun seguirPedido(pedidoId: Long): Flow<Pedido>

    /** Incidencias que el cliente ha comunicado sobre el pedido, con la respuesta del negocio (RF-12). */
    suspend fun listarIncidencias(pedidoId: Long): List<Incidencia>

    /** Comunica una incidencia (falta un producto, retraso...). El negocio la ve al momento. */
    suspend fun comunicarIncidencia(pedidoId: Long, incidencia: NuevaIncidencia): Incidencia
}
