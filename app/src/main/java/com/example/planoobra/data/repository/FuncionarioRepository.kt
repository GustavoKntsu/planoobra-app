package com.example.planoobra.data.repository

import com.example.planoobra.data.local.dao.FuncionarioDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.local.entity.FuncionarioEntity
import com.example.planoobra.data.mapper.toDto
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.dto.FuncionarioDto
import com.example.planoobra.data.sync.ConnectivityMonitor
import com.example.planoobra.data.sync.SyncEntityType
import com.example.planoobra.data.sync.SyncOperationType
import com.example.planoobra.data.sync.SyncQueueHelper
import com.example.planoobra.models.Participante
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface FuncionarioRepository {
    fun observarTodos(): Flow<List<FuncionarioEntity>>
    fun observarParticipantes(): Flow<List<Participante>>
    fun observarPorObra(obraId: String): Flow<List<FuncionarioEntity>>
    suspend fun salvar(funcionario: FuncionarioEntity): Result<FuncionarioEntity>
    suspend fun salvarParticipante(participante: Participante, obraId: String? = null): Result<Participante>
    suspend fun atualizarPresencaOuAlocacao(
        funcionarioId: String,
        obraId: String?,
        statusPresenca: String
    ): Result<Unit>
    suspend fun excluir(funcionarioId: String): Result<Unit>
    suspend fun sincronizar(obraId: String? = null): Result<Unit>
}

class OfflineFirstFuncionarioRepository(
    private val funcionarioDao: FuncionarioDao,
    private val syncDao: SyncOperationDao,
    private val network: ConstrutoraNetworkDataSource,
    private val connectivityMonitor: ConnectivityMonitor,
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured }
) : FuncionarioRepository {

    override fun observarTodos(): Flow<List<FuncionarioEntity>> =
        funcionarioDao.observarTodos()

    override fun observarParticipantes(): Flow<List<Participante>> =
        funcionarioDao.observarTodos().map { lista -> lista.map { it.toModel() } }

    override fun observarPorObra(obraId: String): Flow<List<FuncionarioEntity>> =
        funcionarioDao.observarPorObra(obraId)

    override suspend fun salvar(funcionario: FuncionarioEntity): Result<FuncionarioEntity> {
        val id = funcionario.id.ifBlank { SyncQueueHelper.gerarId("func") }
        val entidade = funcionario.copy(
            id = id,
            atualizadoEm = System.currentTimeMillis()
        )

        funcionarioDao.salvar(entidade)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.FUNCIONARIO,
            registroId = id,
            obraId = entidade.obraId,
            payload = entidade.toDto()
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasLocais()
        }
        return Result.success(entidade)
    }

    override suspend fun salvarParticipante(
        participante: Participante,
        obraId: String?
    ): Result<Participante> {
        val id = participante.id.ifBlank { SyncQueueHelper.gerarId("func") }
        val normalizado = participante.copy(id = id)
        val existente = funcionarioDao.buscarPorId(id)
        val entidade = normalizado.toEntity(
            obraId = obraId ?: existente?.obraId,
            statusPresenca = existente?.statusPresenca ?: "Presente",
            fotoUrl = existente?.fotoUrl ?: "",
            atualizadoEm = System.currentTimeMillis()
        )
        salvar(entidade)
        return Result.success(normalizado)
    }

    override suspend fun atualizarPresencaOuAlocacao(
        funcionarioId: String,
        obraId: String?,
        statusPresenca: String
    ): Result<Unit> {
        val atual = funcionarioDao.buscarPorId(funcionarioId)
            ?: return Result.failure(NoSuchElementException("Funcionário $funcionarioId não encontrado localmente."))
        val atualizado = atual.copy(
            obraId = obraId,
            statusPresenca = statusPresenca,
            atualizadoEm = System.currentTimeMillis()
        )
        salvar(atualizado)
        return Result.success(Unit)
    }

    override suspend fun excluir(funcionarioId: String): Result<Unit> {
        val obraId = funcionarioDao.buscarPorId(funcionarioId)?.obraId
        funcionarioDao.excluirPorId(funcionarioId)
        SyncQueueHelper.enfileirarDelete(
            syncDao = syncDao,
            entidade = SyncEntityType.FUNCIONARIO,
            registroId = funcionarioId,
            obraId = obraId
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasLocais()
        }
        return Result.success(Unit)
    }

    override suspend fun sincronizar(obraId: String?): Result<Unit> {
        if (!connectivityMonitor.isCurrentlyOnline() || !apiConfiguredProvider()) {
            return Result.success(Unit)
        }
        val pushResult = enviarPendenciasLocais()
        if (pushResult.isFailure) return pushResult

        return runCatching {
            val remotos = network.buscarFuncionarios(obraId).map { it.toEntity() }
            val pendentes = syncDao.listarRegistroIdsPendentes(SyncEntityType.FUNCIONARIO.wireName).toSet()
            SyncQueueHelper.mesclarLww(
                remotos = remotos,
                idsPendentes = pendentes,
                obterId = { it.id },
                obterAtualizadoEm = { it.atualizadoEm },
                buscarAtualizadoEmLocal = { id -> funcionarioDao.buscarPorId(id)?.atualizadoEm },
                salvarTodos = { funcionarioDao.salvarTodos(it) }
            )
        }
    }

    private suspend fun enviarPendenciasLocais(): Result<Unit> =
        SyncQueueHelper.enviarPendencias(syncDao, SyncEntityType.FUNCIONARIO) { op ->
            when (op.operacao) {
                SyncOperationType.UPSERT.wireName -> {
                    val dto = SyncQueueHelper.gson.fromJson(op.payloadJson, FuncionarioDto::class.java)
                    network.enviarFuncionario(dto)
                }
                SyncOperationType.DELETE.wireName -> {
                    network.removerFuncionario(op.registroId)
                }
            }
        }
}
