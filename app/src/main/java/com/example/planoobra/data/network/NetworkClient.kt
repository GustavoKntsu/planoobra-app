package com.example.planoobra.data.network

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Provedor Singleton do cliente HTTP (OkHttp3) e do Retrofit2.
 *
 * Inclui:
 * 1. [SupabaseAuthInterceptor] para envio automático de `apikey` e `Authorization: Bearer`.
 * 2. [HttpLoggingInterceptor] para inspecionar URLs, status HTTP e JSON no Logcat do Android Studio.
 * 3. Timeouts configurados para ambientes de obra com conexão móvel instável (3G/4G).
 */
object NetworkClient {

    @Volatile
    private var sessaoJwtToken: String? = null

    /**
     * Permite atualizar em tempo de execução o token JWT do usuário logado.
     */
    fun atualizarTokenSessao(novoToken: String?) {
        sessaoJwtToken = novoToken
    }

    private val gson: Gson by lazy {
        GsonBuilder()
            .serializeNulls()
            .create()
    }

    private val loggingInterceptor: HttpLoggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    private val authInterceptor: SupabaseAuthInterceptor by lazy {
        SupabaseAuthInterceptor(
            apiKeyProvider = { ApiConfig.SUPABASE_ANON_KEY },
            bearerTokenProvider = { sessaoJwtToken }
        )
    }

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(ApiConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(ApiConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(ApiConfig.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    val apiService: ConstrutoraApiService by lazy {
        retrofit.create(ConstrutoraApiService::class.java)
    }
}
