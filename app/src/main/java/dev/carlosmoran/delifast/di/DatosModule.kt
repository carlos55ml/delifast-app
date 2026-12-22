package dev.carlosmoran.delifast.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.carlosmoran.delifast.BuildConfig
import dev.carlosmoran.delifast.data.auth.AuthRepository
import dev.carlosmoran.delifast.data.auth.AuthSimuladoRepository
import dev.carlosmoran.delifast.data.auth.SupabaseAuthRepository
import dev.carlosmoran.delifast.data.mock.NegociosSimuladoRepository
import dev.carlosmoran.delifast.data.mock.PedidosSimuladoRepository
import dev.carlosmoran.delifast.data.mock.PerfilSimuladoRepository
import dev.carlosmoran.delifast.data.remote.ApiNegociosRepository
import dev.carlosmoran.delifast.data.remote.ApiPedidosRepository
import dev.carlosmoran.delifast.data.remote.ApiPerfilRepository
import dev.carlosmoran.delifast.data.remote.DeliFastApi
import dev.carlosmoran.delifast.data.remote.TokenInterceptor
import dev.carlosmoran.delifast.data.repository.NegociosRepository
import dev.carlosmoran.delifast.data.repository.PedidosRepository
import dev.carlosmoran.delifast.data.repository.PerfilRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Módulo de Hilt: le explica CÓMO crear cada dependencia.
 *
 * Cuando un ViewModel pide en su constructor un `NegociosRepository`, Hilt busca
 * aquí la función @Provides que devuelve ese tipo y la llama. @Singleton hace que
 * se cree una sola vez y se reutilice en toda la app.
 *
 * Aquí es donde se elige entre datos reales y simulados según BuildConfig
 * (API_MOCK y AUTH_MOCK, que vienen de secrets.properties).
 */
@Module
@InstallIn(SingletonComponent::class)
object DatosModule {

    // ---------- Sesión ----------

    @Provides
    @Singleton
    fun proporcionarAuth(): AuthRepository =
        if (BuildConfig.AUTH_MOCK) {
            AuthSimuladoRepository()
        } else {
            val supabase = createSupabaseClient(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
            ) {
                install(Auth)
            }
            SupabaseAuthRepository(supabase)
        }

    // ---------- Red (Retrofit) ----------

    @Provides
    @Singleton
    fun proporcionarApi(auth: AuthRepository): DeliFastApi {
        val json = Json {
            ignoreUnknownKeys = true   // si el backend añade campos nuevos, no rompe la app
            explicitNulls = false
            coerceInputValues = true   // un tipo de enum nuevo (p. ej. de modificación) toma el valor por defecto
        }
        val cliente = OkHttpClient.Builder()
            .addInterceptor(TokenInterceptor(auth))
            .apply {
                // En depuración, escribe en Logcat cada petición y respuesta.
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY))
                }
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_URL.trimEnd('/') + "/")
            .client(cliente)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DeliFastApi::class.java)
    }

    // ---------- Repositorios: reales o simulados ----------
    // Provider<DeliFastApi> = "dame la API solo si de verdad la uso". Así, en modo
    // simulado ni siquiera se crea Retrofit.

    @Provides
    @Singleton
    fun proporcionarNegocios(api: Provider<DeliFastApi>): NegociosRepository =
        if (BuildConfig.API_MOCK) NegociosSimuladoRepository() else ApiNegociosRepository(api.get())

    @Provides
    @Singleton
    fun proporcionarPerfil(api: Provider<DeliFastApi>): PerfilRepository =
        if (BuildConfig.API_MOCK) PerfilSimuladoRepository() else ApiPerfilRepository(api.get())

    @Provides
    @Singleton
    fun proporcionarPedidos(api: Provider<DeliFastApi>): PedidosRepository =
        if (BuildConfig.API_MOCK) PedidosSimuladoRepository() else ApiPedidosRepository(api.get())
}
