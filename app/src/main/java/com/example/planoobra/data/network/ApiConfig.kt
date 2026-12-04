package com.example.planoobra.data.network

/**
 * Configurações centrais da API REST Relacional (padrão PostgREST / Supabase com PostgreSQL).
 *
 * Para conectar ao banco real na nuvem:
 * 1. Atualizar [BASE_URL] pela URL REST do seu projeto (ex: "https://xyzcompany.supabase.co/rest/v1/").
 *    IMPORTANTE: toda baseUrl no Retrofit2 DEVE terminar com barra "/".
 * 2. Atualizar [SUPABASE_ANON_KEY] pela chave pública (`anon` / `public`) do projeto.
 */
object ApiConfig {
    private const val PLACEHOLDER_HOST = "seu-projeto.supabase.co"
    private const val PLACEHOLDER_KEY = "SUA_SUPABASE_ANON_KEY_AQUI"

    var BASE_URL: String = "https://bduhyajuczdlimeaomon.supabase.co/rest/v1/"
    var SUPABASE_ANON_KEY: String = "sb_publishable_I2XCSneyoxxGSgJ-viVGKA_T3HS81sY"

    const val CONNECT_TIMEOUT_SECONDS: Long = 15L
    const val READ_TIMEOUT_SECONDS: Long = 20L
    const val WRITE_TIMEOUT_SECONDS: Long = 20L

    /**
     * Indica se as credenciais reais da nuvem já foram preenchidas pela equipe.
     * Enquanto for `false`, os repositórios Offline-First operam apenas localmente
     * sem disparar chamadas desnecessárias para a URL de exemplo.
     */
    val isConfigured: Boolean
        get() = !BASE_URL.contains(PLACEHOLDER_HOST) &&
            SUPABASE_ANON_KEY.isNotBlank() &&
            SUPABASE_ANON_KEY != PLACEHOLDER_KEY
}
