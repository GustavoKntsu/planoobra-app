package com.example.planoobra.data.repository

import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.local.dao.TarefaDao
import com.example.planoobra.data.mapper.toDto
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.dto.TarefaDto
import com.example.planoobra.data.sync.ConnectivityMonitor
import com.example.planoobra.data.sync.SyncEntityType
import com.example.planoobra.data.sync.SyncOperationType
import com.example.planoobra.data.sync.SyncQueueHelper
import com.example.planoobra.models.Tarefa
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface TarefaRepository {
    fun observarTodas(): Flow<List<Tarefa>>
    fun observarPorObra(obraId: String): Flow<List<Tarefa>>
    suspend fun salvar(tarefa: Tarefa): Result<Tarefa>
    suspend fun atualizarStatus(
        tarefaId: String,
        novoStatus: String,
        atualizadoPor: String
    ): Result<Unit>
    suspend fun excluir(tarefaId: String): Result<Unit>
    suspend fun sincronizar(obraId: String? = null): Result<Unit>
}

class OfflineFirstTarefaRepository(
    private val tarefaDao: TarefaDao,
    private val syncDao: SyncOperationDao,
    private val network: ConstrutoraNetworkDataSource,
    private val connectivityMonitor: ConnectivityMonitor,
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured }
) : TarefaRepository {

    override fun observarTodas(): Flow<List<Tarefa>> =
        tarefaDao.observarTodas().map { lista -> lista.map { it.toModel() } }

    override fun observarPorObra(obraId: String): Flow<List<Tarefa>> =
        tarefaDao.observarPorObra(obraId).map { lista -> lista.map { it.toModel() } }

    override suspend fun salvar(tarefa: Tarefa): Result<Tarefa> {
        val id = tarefa.id.ifBlank { SyncQueueHelper.gerarId("tar") }
        val agora = System.currentTimeMillis()
        val normalizada = tarefa.copy(id = id, atualizadoEm = agora)
        val entidade = normalizada.toEntity(atualizadoEm = agora)

        tarefaDao.salvar(entidade)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.TAREFA,
            registroId = id,
            obraId = entidade.obraId,
            payload = entidade.toDto()
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasLocais()
        }
        return Result.success(normalizada)
    }

    override suspend fun atualizarStatus(
        tarefaId: String,
        novoStatus: String,
        atualizadoPor: String
    ): Result<Unit> {
        val atual = tarefaDao.buscarPorId(tarefaId)
            ?: return Result.failure(NoSuchElementException("Tarefa $tarefaId não encontrada localmente."))
        val atualizado = atual.copy(
            status = novoStatus,
            atualizadoPor = atualizadoPor,
            atualizadoEm = System.currentTimeMillis()
        )
        salvar(atualizado.toModel())
        return Result.success(Unit)
    }

    override suspend fun excluir(tarefaId: String): Result<Unit> {
        val obraId = tarefaDao.buscarPorId(tarefaId)?.obraId
        tarefaDao.excluirPorId(tarefaId)
        SyncQueueHelper.enfileirarDelete(
            syncDao = syncDao,
            entidade = SyncEntityType.TAREFA,
            registroId = tarefaId,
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
        if (pushResult.isFailure || obraId.isNullOrBlank()) return pushResult

        return runCatching {
            val remotos = network.buscarTarefasPorObra(obraId).map { it.toEntity() }
            val pendentes = syncDao.listarRegistroIdsPendentes(SyncEntityType.TAREFA.wireName).toSet()
            SyncQueueHelper.mesclarLww(
                remotos = remotos,
                idsPendentes = pendentes,
                obterId = { it.id },
                obterAtualizadoEm = { it.atualizadoEm },
                buscarAtualizadoEmLocal = { id -> tarefaDao.buscarPorId(id)?.atualizadoEm },
                salvarTodos = { tarefaDao.salvarTodas(it) }
            )
        }
    }

    private suspend fun enviarPendenciasLocais(): Result<Unit> =
        SyncQueueHelper.enviarPendencias(syncDao, SyncEntityType.TAREFA) { op ->
            when (op.operacao) {
                SyncOperationType.UPSERT.wireName -> {
                    val dto = SyncQueueHelper.gson.fromJson(op.payloadJson, TarefaDto::class.java)
                    network.enviarTarefa(dto)
                }
                SyncOperationType.DELETE.wireName -> {
                    network.removerTarefa(op.registroId)
                }
            }
        }
}
