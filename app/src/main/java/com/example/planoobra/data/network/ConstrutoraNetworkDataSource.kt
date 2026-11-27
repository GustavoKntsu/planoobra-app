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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Interface da fonte de dados remota seguindo o padrão oficial `android/architecture-samples`.
 * Facilita o consumo pelos Repositórios Offline-First e permite criar Fakes em testes unitários.
 */
interface ConstrutoraNetworkDataSource {
    // Obras
    suspend fun buscarObras(): List<ObraDto>
    suspend fun enviarObra(obra: ObraDto): ObraDto
    suspend fun atualizarStatusObra(obraId: String, novoStatus: String): ObraDto?
    suspend fun removerObra(obraId: String)

    // Funcionários
    suspend fun buscarFuncionarios(obraId: String? = null): List<FuncionarioDto>
    suspend fun enviarFuncionario(funcionario: FuncionarioDto): FuncionarioDto
    suspend fun atualizarPresencaOuAlocacao(
        funcionarioId: String,
        obraId: String?,
        statusPresenca: String
    ): FuncionarioDto?
    suspend fun removerFuncionario(funcionarioId: String)

    // Materiais e Movimentações
    suspend fun buscarMateriais(obraId: String? = null): List<MaterialDto>
    suspend fun enviarMaterial(material: MaterialDto): MaterialDto
    suspend fun atualizarSaldoMaterial(
        materialId: String,
        novaQuantidade: Double,
        novoStatus: String
    ): MaterialDto?
    suspend fun removerMaterial(materialId: String)
    suspend fun buscarMovimentacoesPorObra(obraId: String): List<MovimentacaoEstoqueDto>
    suspend fun enviarMovimentacaoEstoque(movimentacao: MovimentacaoEstoqueDto): MovimentacaoEstoqueDto

    // Tarefas, Ocorrências e Histórico
    suspend fun buscarTarefasPorObra(obraId: String): List<TarefaDto>
    suspend fun enviarTarefa(tarefa: TarefaDto): TarefaDto
    suspend fun atualizarStatusTarefa(
        tarefaId: String,
        novoStatus: String,
        atualizadoPor: String
    ): TarefaDto?
    suspend fun removerTarefa(tarefaId: String)

    suspend fun buscarOcorrenciasPorObra(obraId: String): List<OcorrenciaDto>
    suspend fun enviarOcorrencia(ocorrencia: OcorrenciaDto): OcorrenciaDto
    suspend fun removerOcorrencia(ocorrenciaId: String)

    suspend fun buscarHistoricoPorObra(obraId: String): List<EventoHistoricoDto>
    suspend fun enviarEventoHistorico(evento: EventoHistoricoDto): EventoHistoricoDto
}

/**
 * Implementação concreta usando [ConstrutoraApiService] (Retrofit2).
 * Encapsula a sintaxe `eq.<id>` do PostgREST e executa sempre em [Dispatchers.IO].
 */
class RetrofitConstrutoraNetworkDataSource(
    private val apiService: ConstrutoraApiService = NetworkClient.apiService,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ConstrutoraNetworkDataSource {

    private fun eq(valor: String): String = "eq.$valor"

    private fun garantirConfigurado() {
        if (!ApiConfig.isConfigured) {
            throw IOException(
                "API remota ainda não configurada em ApiConfig. Operando em modo local (Offline-First)."
            )
        }
    }

    // --- Obras ---

    override suspend fun buscarObras(): List<ObraDto> = withContext(ioDispatcher) {
        garantirConfigurado()
        apiService.listarObras()
    }

    override suspend fun enviarObra(obra: ObraDto): ObraDto = withContext(ioDispatcher) {
        garantirConfigurado()
        apiService.salvarObra(obra).firstOrNull() ?: obra
    }

    override suspend fun atualizarStatusObra(obraId: String, novoStatus: String): ObraDto? =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.atualizarObraParcial(
                filtroId = eq(obraId),
                campos = ObraPatchDto(status = novoStatus)
            ).firstOrNull()
        }

    override suspend fun removerObra(obraId: String) = withContext(ioDispatcher) {
        garantirConfigurado()
        val response = apiService.deletarObra(eq(obraId))
        if (!response.isSuccessful) {
            throw IOException("Falha ao remover obra $obraId na nuvem: HTTP ${response.code()}")
        }
    }

    // --- Funcionários ---

    override suspend fun buscarFuncionarios(obraId: String?): List<FuncionarioDto> =
        withContext(ioDispatcher) {
            garantirConfigurado()
            if (obraId.isNullOrBlank()) {
                apiService.listarFuncionarios()
            } else {
                apiService.listarFuncionariosPorObra(eq(obraId))
            }
        }

    override suspend fun enviarFuncionario(funcionario: FuncionarioDto): FuncionarioDto =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.salvarFuncionario(funcionario).firstOrNull() ?: funcionario
        }

    override suspend fun atualizarPresencaOuAlocacao(
        funcionarioId: String,
        obraId: String?,
        statusPresenca: String
    ): FuncionarioDto? = withContext(ioDispatcher) {
        garantirConfigurado()
        apiService.atualizarFuncionarioParcial(
            filtroId = eq(funcionarioId),
            campos = FuncionarioPatchDto(
                obraId = obraId,
                statusPresenca = statusPresenca
            )
        ).firstOrNull()
    }

    override suspend fun removerFuncionario(funcionarioId: String) = withContext(ioDispatcher) {
        garantirConfigurado()
        val response = apiService.deletarFuncionario(eq(funcionarioId))
        if (!response.isSuccessful) {
            throw IOException("Falha ao remover funcionário $funcionarioId: HTTP ${response.code()}")
        }
    }

    // --- Materiais e Movimentações ---

    override suspend fun buscarMateriais(obraId: String?): List<MaterialDto> =
        withContext(ioDispatcher) {
            garantirConfigurado()
            if (obraId.isNullOrBlank()) {
                apiService.listarMateriais()
            } else {
                apiService.listarMateriaisPorObra(eq(obraId))
            }
        }

    override suspend fun enviarMaterial(material: MaterialDto): MaterialDto =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.salvarMaterial(material).firstOrNull() ?: material
        }

    override suspend fun atualizarSaldoMaterial(
        materialId: String,
        novaQuantidade: Double,
        novoStatus: String
    ): MaterialDto? = withContext(ioDispatcher) {
        garantirConfigurado()
        apiService.atualizarMaterialParcial(
            filtroId = eq(materialId),
            campos = MaterialPatchDto(
                quantidade = novaQuantidade,
                status = novoStatus
            )
        ).firstOrNull()
    }

    override suspend fun removerMaterial(materialId: String) = withContext(ioDispatcher) {
        garantirConfigurado()
        val response = apiService.deletarMaterial(eq(materialId))
        if (!response.isSuccessful) {
            throw IOException("Falha ao remover material $materialId: HTTP ${response.code()}")
        }
    }

    override suspend fun buscarMovimentacoesPorObra(obraId: String): List<MovimentacaoEstoqueDto> =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.listarMovimentacoesPorObra(eq(obraId))
        }

    override suspend fun enviarMovimentacaoEstoque(
        movimentacao: MovimentacaoEstoqueDto
    ): MovimentacaoEstoqueDto = withContext(ioDispatcher) {
        garantirConfigurado()
        apiService.registrarMovimentacaoEstoque(movimentacao).firstOrNull() ?: movimentacao
    }

    // --- Tarefas, Ocorrências e Histórico ---

    override suspend fun buscarTarefasPorObra(obraId: String): List<TarefaDto> =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.listarTarefasPorObra(eq(obraId))
        }

    override suspend fun enviarTarefa(tarefa: TarefaDto): TarefaDto = withContext(ioDispatcher) {
        garantirConfigurado()
        apiService.salvarTarefa(tarefa).firstOrNull() ?: tarefa
    }

    override suspend fun atualizarStatusTarefa(
        tarefaId: String,
        novoStatus: String,
        atualizadoPor: String
    ): TarefaDto? = withContext(ioDispatcher) {
        garantirConfigurado()
        apiService.atualizarTarefaParcial(
            filtroId = eq(tarefaId),
            campos = TarefaPatchDto(
                status = novoStatus,
                atualizadoPor = atualizadoPor
            )
        ).firstOrNull()
    }

    override suspend fun removerTarefa(tarefaId: String) = withContext(ioDispatcher) {
        garantirConfigurado()
        val response = apiService.deletarTarefa(eq(tarefaId))
        if (!response.isSuccessful) {
            throw IOException("Falha ao remover tarefa $tarefaId: HTTP ${response.code()}")
        }
    }

    override suspend fun buscarOcorrenciasPorObra(obraId: String): List<OcorrenciaDto> =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.listarOcorrenciasPorObra(eq(obraId))
        }

    override suspend fun enviarOcorrencia(ocorrencia: OcorrenciaDto): OcorrenciaDto =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.salvarOcorrencia(ocorrencia).firstOrNull() ?: ocorrencia
        }

    override suspend fun removerOcorrencia(ocorrenciaId: String) = withContext(ioDispatcher) {
        garantirConfigurado()
        val response = apiService.deletarOcorrencia(eq(ocorrenciaId))
        if (!response.isSuccessful) {
            throw IOException("Falha ao remover ocorrência $ocorrenciaId: HTTP ${response.code()}")
        }
    }

    override suspend fun buscarHistoricoPorObra(obraId: String): List<EventoHistoricoDto> =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.listarHistoricoPorObra(eq(obraId))
        }

    override suspend fun enviarEventoHistorico(evento: EventoHistoricoDto): EventoHistoricoDto =
        withContext(ioDispatcher) {
            garantirConfigurado()
            apiService.registrarEventoHistorico(evento).firstOrNull() ?: evento
        }
}
