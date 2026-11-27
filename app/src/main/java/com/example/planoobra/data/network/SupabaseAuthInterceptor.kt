package com.example.planoobra.data.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Interceptor do OkHttp3 responsável por injetar automaticamente os cabeçalhos obrigatórios
 * em todas as requisições HTTP enviadas para a API REST relacional (PostgREST / Supabase):
 *
 * - `apikey`: chave pública do projeto no Supabase.
 * - `Authorization: Bearer <token>`: token JWT do usuário autenticado (ou a própria `anonKey`
 *   quando utilizando políticas públicas / iniciais).
 * - `Accept: application/json`: garante resposta sempre em JSON.
 */
class SupabaseAuthInterceptor(
    private val apiKeyProvider: () -> String = { ApiConfig.SUPABASE_ANON_KEY },
    private val bearerTokenProvider: () -> String? = { null }
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val apiKey = apiKeyProvider()
        val bearerToken = bearerTokenProvider()?.takeIf { it.isNotBlank() } ?: apiKey

        val authenticatedRequest = originalRequest.newBuilder()
            .header("apikey", apiKey)
            .header("Authorization", "Bearer $bearerToken")
            .header("Accept", "application/json")
            .apply {
                // Em mutações (POST / PATCH), garante Content-Type JSON caso não tenha sido definido
                if (originalRequest.body != null && originalRequest.header("Content-Type") == null) {
                    header("Content-Type", "application/json")
                }
            }
            .build()

        return chain.proceed(authenticatedRequest)
    }
}
