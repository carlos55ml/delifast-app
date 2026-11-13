package dev.carlosmoran.delifast.data.remote

import dev.carlosmoran.delifast.data.auth.AuthRepository
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Se ejecuta antes de CADA petición HTTP y le añade la cabecera
 * `Authorization: Bearer <token de Supabase>`, que es lo que pide el backend.
 */
class TokenInterceptor(
    private val auth: AuthRepository,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = auth.tokenActual()
        val peticion = chain.request().newBuilder().apply {
            if (token != null) header("Authorization", "Bearer $token")
        }.build()
        return chain.proceed(peticion)
    }
}
