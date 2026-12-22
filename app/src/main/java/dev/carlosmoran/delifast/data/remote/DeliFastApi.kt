package dev.carlosmoran.delifast.data.remote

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
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints de la API REST de DeliFast que usa la app (zona de cliente).
 *
 * Retrofit lee esta interfaz y genera el código que hace las peticiones HTTP:
 * cada anotación (@GET, @POST...) es el método y la ruta, y el tipo que devuelve
 * la función es el JSON que se espera, ya convertido a objetos Kotlin.
 *
 * Contrato: DeliFast_Backend/docs/api/openapi.yaml, versión 0.15.0.
 * /negocios y /negocios/{id}/carta son públicos; el resto exige sesión de CLIENTE
 * (el token lo añade TokenInterceptor).
 */
interface DeliFastApi {

    @GET("me")
    suspend fun obtenerPerfil(): Perfil

    @GET("localidades")
    suspend fun listarLocalidades(): List<Localidad>

    @GET("negocios")
    suspend fun listarNegocios(@Query("localidadId") localidadId: Long?): List<Negocio>

    @GET("negocios/{id}/carta")
    suspend fun obtenerCarta(@Path("id") negocioId: Long): Carta

    @GET("me/direcciones")
    suspend fun listarDirecciones(): List<Direccion>

    @POST("me/direcciones")
    suspend fun crearDireccion(@Body datos: DatosDireccion): Direccion

    @PUT("me/direcciones/{id}")
    suspend fun editarDireccion(@Path("id") direccionId: Long, @Body datos: DatosDireccion): Direccion

    // Response<Unit>: la respuesta es 204 sin cuerpo; solo nos interesa si fue bien.
    @DELETE("me/direcciones/{id}")
    suspend fun borrarDireccion(@Path("id") direccionId: Long): Response<Unit>

    @POST("pedidos")
    suspend fun crearPedido(@Body pedido: NuevoPedido): Pedido

    @GET("pedidos")
    suspend fun listarMisPedidos(): List<Pedido>

    @GET("pedidos/{id}")
    suspend fun obtenerPedido(@Path("id") pedidoId: Long): Pedido

    @GET("pedidos/{id}/incidencias")
    suspend fun listarIncidencias(@Path("id") pedidoId: Long): List<Incidencia>

    @POST("pedidos/{id}/incidencias")
    suspend fun comunicarIncidencia(@Path("id") pedidoId: Long, @Body incidencia: NuevaIncidencia): Incidencia
}
