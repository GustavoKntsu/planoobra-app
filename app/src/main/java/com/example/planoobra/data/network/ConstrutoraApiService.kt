package com.example.planoobra.data.network

import com.example.planoobra.data.network.dto.EventoHistoricoDto
import com.example.planoobra.data.network.dto.FuncionarioDto
import com.example.planoobra.data.network.dto.FuncionarioPatchDto
import com.example.planoobra.data.network.dto.MaterialDto
import com.example.planoobra.data.network.dto.MaterialPatchDto
import com.example.planoobra.data.network.dto.MovimentacaoEstoqueDto
import com.example.planoobra.data.network.dto.ObraDto
import com.example.planoobra.data.network.dto.ObraPatchDto
import com.example.planoobra.data.network.dto.OcorrenciaDto
import com.example.planoobra.data.network.dto.TarefaDto
import com.example.planoobra.data.network.dto.TarefaPatchDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Contrato Retrofit2 para comunicação com o banco relacional na nuvem via API REST
 * (compatível com PostgREST / Supabase PostgreSQL).
 *
 * Convenções PostgREST utilizadas:
 * - Filtro por chave primária/estrangeira via Query: `?id=eq.<uuid>` ou `?obra_id=eq.<uuid>`
 * - Upsert em `POST`: cabeçalho `Prefer: resolution=merge-duplicates,return=representation`
 * - Atualização parcial em `PATCH`: cabeçalho `Prefer: return=representation`
 */
interface ConstrutoraApiService {

    // =========================================================================
    // 1. OBRAS / CANTEIROS
    // =========================================================================

    @GET("obras")
    suspend fun listarObras(
        @Query("select") select: String = "*",
        @Query("order") order: String = "atualizado_em.desc"
    ): List<ObraDto>

    @POST("obras")
    suspend fun salvarObra(
        @Body obra: ObraDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<ObraDto>

    @PATCH("obras")
    suspend fun atualizarObraParcial(
        @Query("id") filtroId: String, // ex: "eq.<uuid>"
        @Body campos: ObraPatchDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<ObraDto>

    @DELETE("obras")
    suspend fun deletarObra(
        @Query("id") filtroId: String // ex: "eq.<uuid>"
    ): Response<Unit>

    // =========================================================================
    // 2. FUNCIONÁRIOS / EQUIPE
    // =========================================================================

    @GET("funcionarios")
    suspend fun listarFuncionarios(
        @Query("select") select: String = "*",
        @Query("order") order: String = "nome.asc"
    ): List<FuncionarioDto>

    @GET("funcionarios")
    suspend fun listarFuncionariosPorObra(
        @Query("obra_id") filtroObraId: String, // ex: "eq.<uuid>"
        @Query("select") select: String = "*",
        @Query("order") order: String = "nome.asc"
    ): List<FuncionarioDto>

    @POST("funcionarios")
    suspend fun salvarFuncionario(
        @Body funcionario: FuncionarioDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<FuncionarioDto>

    @PATCH("funcionarios")
    suspend fun atualizarFuncionarioParcial(
        @Query("id") filtroId: String, // ex: "eq.<uuid>"
        @Body campos: FuncionarioPatchDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<FuncionarioDto>

    @DELETE("funcionarios")
    suspend fun deletarFuncionario(
        @Query("id") filtroId: String
    ): Response<Unit>

    // =========================================================================
    // 3. MATERIAIS / INSUMOS E MOVIMENTAÇÕES DE ESTOQUE
    // =========================================================================

    @GET("materiais")
    suspend fun listarMateriais(
        @Query("select") select: String = "*",
        @Query("order") order: String = "atualizado_em.desc"
    ): List<MaterialDto>

    @GET("materiais")
    suspend fun listarMateriaisPorObra(
        @Query("obra_id") filtroObraId: String, // ex: "eq.<uuid>"
        @Query("select") select: String = "*",
        @Query("order") order: String = "item.asc"
    ): List<MaterialDto>

    @POST("materiais")
    suspend fun salvarMaterial(
        @Body material: MaterialDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<MaterialDto>

    @PATCH("materiais")
    suspend fun atualizarMaterialParcial(
        @Query("id") filtroId: String, // ex: "eq.<uuid>"
        @Body campos: MaterialPatchDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<MaterialDto>

    @DELETE("materiais")
    suspend fun deletarMaterial(
        @Query("id") filtroId: String
    ): Response<Unit>

    @GET("movimentacoes_estoque")
    suspend fun listarMovimentacoesPorObra(
        @Query("obra_id") filtroObraId: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "data_hora.desc"
    ): List<MovimentacaoEstoqueDto>

    @POST("movimentacoes_estoque")
    suspend fun registrarMovimentacaoEstoque(
        @Body movimentacao: MovimentacaoEstoqueDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<MovimentacaoEstoqueDto>

    // =========================================================================
    // 4. TAREFAS, OCORRÊNCIAS E HISTÓRICO DA OBRA
    // =========================================================================

    @GET("tarefas")
    suspend fun listarTarefasPorObra(
        @Query("obra_id") filtroObraId: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "atualizado_em.desc"
    ): List<TarefaDto>

    @POST("tarefas")
    suspend fun salvarTarefa(
        @Body tarefa: TarefaDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<TarefaDto>

    @PATCH("tarefas")
    suspend fun atualizarTarefaParcial(
        @Query("id") filtroId: String,
        @Body campos: TarefaPatchDto,
        @Header("Prefer") prefer: String = PREFER_RETURN_REPRESENTATION
    ): List<TarefaDto>

    @DELETE("tarefas")
    suspend fun deletarTarefa(
        @Query("id") filtroId: String
    ): Response<Unit>

    @GET("ocorrencias")
    suspend fun listarOcorrenciasPorObra(
        @Query("obra_id") filtroObraId: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "atualizado_em.desc"
    ): List<OcorrenciaDto>

    @POST("ocorrencias")
    suspend fun salvarOcorrencia(
        @Body ocorrencia: OcorrenciaDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<OcorrenciaDto>

    @DELETE("ocorrencias")
    suspend fun deletarOcorrencia(
        @Query("id") filtroId: String
    ): Response<Unit>

    @GET("historico_eventos")
    suspend fun listarHistoricoPorObra(
        @Query("obra_id") filtroObraId: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "data_hora.desc"
    ): List<EventoHistoricoDto>

    @POST("historico_eventos")
    suspend fun registrarEventoHistorico(
        @Body evento: EventoHistoricoDto,
        @Header("Prefer") prefer: String = PREFER_UPSERT_REPRESENTATION
    ): List<EventoHistoricoDto>

    companion object {
        const val PREFER_UPSERT_REPRESENTATION = "resolution=merge-duplicates,return=representation"
        const val PREFER_RETURN_REPRESENTATION = "return=representation"
    }
}
