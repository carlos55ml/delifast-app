package dev.carlosmoran.delifast.data.remote

import dev.carlosmoran.delifast.data.repository.NegociosRepository
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import dev.carlosmoran.delifast.domain.model.DatosDireccion
import dev.carlosmoran.delifast.domain.model.EstadoPedido
import dev.carlosmoran.delifast.domain.model.NuevaIncidencia
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import dev.carlosmoran.delifast.domain.model.Pedido
import kotlinx.coroutines.delay
import retrofit2.HttpException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

// Implementaciones "reales" de los repositorios: simplemente llaman a la API.

class ApiNegociosRepository(private val api: DeliFastApi) : NegociosRepository {
    override suspend fun listarNegocios(localidadId: Long?) = api.listarNegocios(localidadId)
    override suspend fun obtenerCarta(negocioId: Long) = api.obtenerCarta(negocioId)
}

class ApiPerfilRepository(private val api: DeliFastApi) : PerfilRepository {
    override suspend fun obtenerPerfil() = api.obtenerPerfil()
    override suspend fun listarLocalidades() = api.listarLocalidades()
    override suspend fun listarDirecciones() = api.listarDirecciones()
    override suspend fun crearDireccion(datos: DatosDireccion) = api.crearDireccion(datos)
    override suspend fun editarDireccion(id: Long, datos: DatosDireccion) = api.editarDireccion(id, datos)

    override suspend fun borrarDireccion(id: Long) {
        val respuesta = api.borrarDireccion(id)
        // Con Response<Unit> Retrofit no lanza error solo: lo lanzamos nosotros si no fue 2xx.
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }
}

class ApiPedidosRepository(private val api: DeliFastApi) : PedidosRepository {
    override suspend fun crearPedido(pedido: NuevoPedido) = api.crearPedido(pedido)
    override suspend fun listarMisPedidos() = api.listarMisPedidos()

    /**
     * De momento pregunta a la API cada 10 segundos (polling).
     * Cuando esté Supabase Realtime (issue de seguimiento) se cambiará por una
     * suscripción, sin tocar la pantalla: ella solo ve un Flow<Pedido>.
     */
    override fun seguirPedido(pedidoId: Long): Flow<Pedido> = flow {
        while (true) {
            val pedido = api.obtenerPedido(pedidoId)
            emit(pedido)
            if (pedido.estado in ESTADOS_FINALES) break
            delay(10_000)
        }
    }

    override suspend fun listarIncidencias(pedidoId: Long) = api.listarIncidencias(pedidoId)
    override suspend fun comunicarIncidencia(pedidoId: Long, incidencia: NuevaIncidencia) =
        api.comunicarIncidencia(pedidoId, incidencia)
}

/** Estados en los que el pedido ya no va a cambiar más. */
val ESTADOS_FINALES = setOf(EstadoPedido.ENTREGADO, EstadoPedido.RECHAZADO, EstadoPedido.CANCELADO)
