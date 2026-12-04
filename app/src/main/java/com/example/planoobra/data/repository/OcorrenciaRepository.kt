package com.example.planoobra.data.repository

import com.example.planoobra.data.local.dao.OcorrenciaDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.mapper.toDto
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.dto.OcorrenciaDto
import com.example.planoobra.data.sync.ConnectivityMonitor
import com.example.planoobra.data.sync.SyncEntityType
import com.example.planoobra.data.sync.SyncOperationType
import com.example.planoobra.data.sync.SyncQueueHelper
import com.example.planoobra.models.Ocorrencia
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

interface OcorrenciaRepository {
    fun observarTodas(): Flow<List<Ocorrencia>>
    fun observarPorObra(obraId: String): Flow<List<Ocorrencia>>
    suspend fun salvar(ocorrencia: Ocorrencia): Result<Ocorrencia>
    suspend fun excluir(ocorrenciaId: String): Result<Unit>
    suspend fun sincronizar(obraId: String? = null): Result<Unit>
}

class OfflineFirstOcorrenciaRepository(
    private val ocorrenciaDao: OcorrenciaDao,
    private val syncDao: SyncOperationDao,
    private val network: ConstrutoraNetworkDataSource,
    private val connectivityMonitor: ConnectivityMonitor,
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured }
) : OcorrenciaRepository {

    override fun observarTodas(): Flow<List<Ocorrencia>> =
        ocorrenciaDao.observarTodas().map { lista -> lista.map { it.toModel() } }

    override fun observarPorObra(obraId: String): Flow<List<Ocorrencia>> =
        ocorrenciaDao.observarPorObra(obraId).map { lista -> lista.map { it.toModel() } }

    override suspend fun salvar(ocorrencia: Ocorrencia): Result<Ocorrencia> {
        val id = ocorrencia.id.ifBlank { "oc_${UUID.randomUUID()}" }
        val normalizada = ocorrencia.copy(id = id)
        val entidade = normalizada.toEntity(atualizadoEm = System.currentTimeMillis())

        ocorrenciaDao.salvar(entidade)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.OCORRENCIA,
            registroId = id,
            obraId = entidade.obraId,
            payload = entidade.toDto()
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasLocais()
        }
        return Result.success(normalizada)
    }

    override suspend fun excluir(ocorrenciaId: String): Result<Unit> {
        val obraId = ocorrenciaDao.buscarPorId(ocorrenciaId)?.obraId
        ocorrenciaDao.excluirPorId(ocorrenciaId)
        SyncQueueHelper.enfileirarDelete(
            syncDao = syncDao,
            entidade = SyncEntityType.OCORRENCIA,
            registroId = ocorrenciaId,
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
            val remotos = network.buscarOcorrenciasPorObra(obraId).map { it.toEntity() }
            val pendentes = syncDao.listarRegistroIdsPendentes(SyncEntityType.OCORRENCIA.wireName).toSet()
            SyncQueueHelper.mesclarLww(
                remotos = remotos,
                idsPendentes = pendentes,
                obterId = { it.id },
                obterAtualizadoEm = { it.atualizadoEm },
                buscarAtualizadoEmLocal = { id -> ocorrenciaDao.buscarPorId(id)?.atualizadoEm },
                salvarTodos = { ocorrenciaDao.salvarTodas(it) }
            )
        }
    }

    private suspend fun enviarPendenciasLocais(): Result<Unit> =
        SyncQueueHelper.enviarPendencias(syncDao, SyncEntityType.OCORRENCIA) { op ->
            when (op.operacao) {
                SyncOperationType.UPSERT.wireName -> {
                    val dto = SyncQueueHelper.gson.fromJson(op.payloadJson, OcorrenciaDto::class.java)
                    network.enviarOcorrencia(dto)
                }
                SyncOperationType.DELETE.wireName -> {
                    network.removerOcorrencia(op.registroId)
                }
            }
        }
}
