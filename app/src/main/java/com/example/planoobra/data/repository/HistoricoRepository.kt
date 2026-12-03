package com.example.planoobra.data.repository

import com.example.planoobra.data.local.dao.EventoHistoricoDao
import com.example.planoobra.data.local.dao.SyncOperationDao
import com.example.planoobra.data.mapper.toDto
import com.example.planoobra.data.mapper.toEntity
import com.example.planoobra.data.mapper.toModel
import com.example.planoobra.data.network.ApiConfig
import com.example.planoobra.data.network.ConstrutoraNetworkDataSource
import com.example.planoobra.data.network.dto.EventoHistoricoDto
import com.example.planoobra.data.sync.ConnectivityMonitor
import com.example.planoobra.data.sync.SyncEntityType
import com.example.planoobra.data.sync.SyncOperationType
import com.example.planoobra.data.sync.SyncQueueHelper
import com.example.planoobra.models.EventoHistorico
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface HistoricoRepository {
    fun observarTodos(): Flow<List<EventoHistorico>>
    fun observarPorObra(obraId: String): Flow<List<EventoHistorico>>
    suspend fun registrar(obraId: String, evento: EventoHistorico): Result<EventoHistorico>
    suspend fun sincronizar(obraId: String? = null): Result<Unit>
}

class OfflineFirstHistoricoRepository(
    private val historicoDao: EventoHistoricoDao,
    private val syncDao: SyncOperationDao,
    private val network: ConstrutoraNetworkDataSource,
    private val connectivityMonitor: ConnectivityMonitor,
    private val apiConfiguredProvider: () -> Boolean = { ApiConfig.isConfigured }
) : HistoricoRepository {

    override fun observarTodos(): Flow<List<EventoHistorico>> =
        historicoDao.observarTodos().map { lista -> lista.map { it.toModel() } }

    override fun observarPorObra(obraId: String): Flow<List<EventoHistorico>> =
        historicoDao.observarPorObra(obraId).map { lista -> lista.map { it.toModel() } }

    override suspend fun registrar(obraId: String, evento: EventoHistorico): Result<EventoHistorico> {
        val id = evento.id.ifBlank { SyncQueueHelper.gerarId("hist") }
        val dataHora = evento.dataHora.takeIf { it > 0L } ?: System.currentTimeMillis()
        val normalizado = evento.copy(id = id, dataHora = dataHora)
        val entidade = normalizado.toEntity(obraId = obraId)

        historicoDao.salvar(entidade)
        SyncQueueHelper.enfileirarUpsert(
            syncDao = syncDao,
            entidade = SyncEntityType.HISTORICO_EVENTO,
            registroId = id,
            obraId = obraId,
            payload = entidade.toDto()
        )

        if (connectivityMonitor.isCurrentlyOnline() && apiConfiguredProvider()) {
            enviarPendenciasLocais()
        }
        return Result.success(normalizado)
    }

    override suspend fun sincronizar(obraId: String?): Result<Unit> {
        if (!connectivityMonitor.isCurrentlyOnline() || !apiConfiguredProvider()) {
            return Result.success(Unit)
        }
        val pushResult = enviarPendenciasLocais()
        if (pushResult.isFailure || obraId.isNullOrBlank()) return pushResult

        return runCatching {
            val remotos = network.buscarHistoricoPorObra(obraId).map { it.toEntity() }
            val pendentes = syncDao.listarRegistroIdsPendentes(SyncEntityType.HISTORICO_EVENTO.wireName).toSet()
            SyncQueueHelper.mesclarLww(
                remotos = remotos,
                idsPendentes = pendentes,
                obterId = { it.id },
                obterAtualizadoEm = { it.dataHora },
                buscarAtualizadoEmLocal = { id -> historicoDao.buscarPorId(id)?.dataHora },
                salvarTodos = { historicoDao.salvarTodas(it) }
            )
        }
    }

    private suspend fun enviarPendenciasLocais(): Result<Unit> =
        SyncQueueHelper.enviarPendencias(syncDao, SyncEntityType.HISTORICO_EVENTO) { op ->
            if (op.operacao == SyncOperationType.UPSERT.wireName) {
                val dto = SyncQueueHelper.gson.fromJson(op.payloadJson, EventoHistoricoDto::class.java)
                network.enviarEventoHistorico(dto)
            }
        }
}
