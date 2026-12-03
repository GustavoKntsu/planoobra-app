package com.example.planoobra.data.repository

import com.example.planoobra.data.local.dao.ObraDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.mapper.toDto
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.dto.ObraDto
import com.example.planoobra.data.sync.ConnectivityMonitor
import com.example.planoobra.data.sync.SyncEntityType
import com.example.planoobra.data.sync.SyncOperationType
import com.example.planoobra.data.sync.SyncQueueHelper
import com.example.planoobra.models.Obra
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ObraRepository {
    fun observarTodas(): Flow<List<Obra>>
    suspend fun buscarPorId(id: String): Obra?
    suspend fun salvar(obra: Obra): Result<Obra>
    suspend fun excluir(obraId: String): Result<Unit>
    suspend fun sincronizar(): Result<Unit>
}

/**
 * Repositório Offline-First de Obras:
 * - Leituras reativas vêm exclusivamente do Room (Single Source of Truth).
 * - Escritas gravam no Room imediatamente e enfileiram a operação na Outbox.
 * - A sincronização envia pendências locais e mescla dados remotos via Last-Write-Wins.
 */
class OfflineFirstObraRepository(
    private val obraDao: ObraDao,
    private val syncDao: SyncOperationDao,
    private val network: ConstrutoraNetworkDataSource,
    private val connectivityMonitor: ConnectivityMonitor,
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured }
) : ObraRepository {

    override fun observarTodas(): Flow<List<Obra>> =
        obraDao.observarTodas().map { lista -> lista.map { it.toModel() } }

    override suspend fun buscarPorId(id: String): Obra? =
        obraDao.buscarPorId(id)?.toModel()

    override suspend fun salvar(obra: Obra): Result<Obra> {
        val id = obra.id.ifBlank { SyncQueueHelper.gerarId("obra") }
        val obraNormalizada = obra.copy(id = id)
        val entidade = obraNormalizada.toEntity(atualizadoEm = System.currentTimeMillis())

        obraDao.salvar(entidade)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.OBRA,
            registroId = id,
            obraId = id,
            payload = entidade.toDto()
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasLocais()
        }
        return Result.success(obraNormalizada)
    }

    override suspend fun excluir(obraId: String): Result<Unit> {
        obraDao.excluirPorId(obraId)
        SyncQueueHelper.enfileirarDelete(
            syncDao = syncDao,
            entidade = SyncEntityType.OBRA,
            registroId = obraId,
            obraId = obraId
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasLocais()
        }
        return Result.success(Unit)
    }

    override suspend fun sincronizar(): Result<Unit> {
        if (!connectivityMonitor.isCurrentlyOnline() || !apiConfiguredProvider()) {
            return Result.success(Unit)
        }
        val pushResult = enviarPendenciasLocais()
        if (pushResult.isFailure) return pushResult

        return runCatching {
            val remotos = network.buscarObras().map { it.toEntity() }
            val pendentes = syncDao.listarRegistroIdsPendentes(SyncEntityType.OBRA.wireName).toSet()
            SyncQueueHelper.mesclarLww(
                remotos = remotos,
                idsPendentes = pendentes,
                obterId = { it.id },
                obterAtualizadoEm = { it.atualizadoEm },
                buscarAtualizadoEmLocal = { id -> obraDao.buscarPorId(id)?.atualizadoEm },
                salvarTodos = { obraDao.salvarTodas(it) }
            )
        }
    }

    private suspend fun enviarPendenciasLocais(): Result<Unit> =
        SyncQueueHelper.enviarPendencias(syncDao, SyncEntityType.OBRA) { op ->
            when (op.operacao) {
                SyncOperationType.UPSERT.wireName -> {
                    val dto = SyncQueueHelper.gson.fromJson(op.payloadJson, ObraDto::class.java)
                    network.enviarObra(dto)
                }
                SyncOperationType.DELETE.wireName -> {
                    network.removerObra(op.registroId)
                }
            }
        }
}
