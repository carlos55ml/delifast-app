package dev.carlosmoran.delifast.data.remote

import dev.carlosmoran.delifast.domain.model.Carta
import dev.carlosmoran.delifast.domain.model.Direccion
import dev.carlosmoran.delifast.domain.model.Localidad
import dev.carlosmoran.delifast.domain.model.Negocio
import dev.carlosmoran.delifast.domain.model.NuevoPedido
import dev.carlosmoran.delifast.domain.model.Pedido
import dev.carlosmoran.delifast.domain.model.Perfil
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de la API REST de DeliFast que usa la app.
 *
 * Retrofit lee esta interfaz y genera el código que hace las peticiones HTTP:
 * cada anotación (@GET, @POST...) es el método y la ruta, y el tipo que devuelve
 * la función es el JSON que se espera, ya convertido a objetos Kotlin.
 *
 * Contrato: DeliFast_Web/docs/api/openapi.yaml. Solo /me y /localidades existen
 * ya ahí; el resto es la PROPUESTA de la app (ver docs/api-cliente.md).
 */
interface DeliFastApi {

    // --- Ya en el contrato ---

    @GET("me")
    suspend fun obtenerPerfil(): Perfil

    @GET("localidades")
    suspend fun listarLocalidades(): List<Localidad>

    // --- Propuesta para la zona de cliente ---

    @GET("negocios")
    suspend fun listarNegocios(@Query("localidadId") localidadId: Long?): List<Negocio>

    @GET("negocios/{id}/carta")
    suspend fun obtenerCarta(@Path("id") negocioId: Long): Carta

    @GET("me/direcciones")
    suspend fun listarDirecciones(): List<Direccion>

    @POST("pedidos")
    suspend fun crearPedido(@Body pedido: NuevoPedido): Pedido

    @GET("pedidos")
    suspend fun listarMisPedidos(): List<Pedido>

    @GET("pedidos/{id}")
    suspend fun obtenerPedido(@Path("id") pedidoId: Long): Pedido
}
